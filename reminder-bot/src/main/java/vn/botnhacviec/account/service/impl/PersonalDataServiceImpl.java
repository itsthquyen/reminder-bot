package vn.botnhacviec.account.service.impl;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.account.constants.PersonalDataMessages;
import vn.botnhacviec.account.constants.PersonalDataPatterns;
import vn.botnhacviec.account.constants.PersonalTables;
import vn.botnhacviec.account.repository.PersonalDataRepository;
import vn.botnhacviec.account.service.PersonalDataService;
import vn.botnhacviec.account.service.PersonalTableService;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.user.dto.ContextForgotten;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.sql.DataSource;

@Service
public class PersonalDataServiceImpl implements PersonalDataService {
    private final PersonalDataRepository repository;
    private final AccountGuardService guard;
    private final CryptoService crypto;
    private final NoteService notes;
    private final ApplicationEventPublisher events;
    private final ObjectMapper json;
    private final PersonalTableService personalTables;

    public PersonalDataServiceImpl(DataSource source, PersonalDataRepository repository, AccountGuardService guard, CryptoService crypto, NoteService notes,
                        ApplicationEventPublisher events, ObjectMapper json, PersonalTableService personalTables) {
        this.personalTables = personalTables;
        this.repository = repository;
        this.guard = guard;
        this.crypto = crypto;
        this.notes = notes;
        this.events = events;
        this.json = json;
    }

    /** Giải mã các cột _enc và bỏ hậu tố trong tên cột. */
    private List<Map<String,Object>> readable(List<Map<String,Object>> rows) {
        for(var row: rows) {
            for(String key:List.copyOf(row.keySet())) {
                Object value = row.get(key);
                if(key.endsWith("_enc")) {
                    row.remove(key);
                    row.put(key.substring(0,key.length()-4),value==null?null:crypto.decryptText((String)value));
                } else if (value != null && !(value instanceof String || value instanceof Number || value instanceof Boolean))
                    row.put(key,value.toString());
            }
        }
        return rows;
    }

    @Override
    @Transactional
    public void export(long uid, OutputStream output) throws IOException {
        guard.lockRow(uid);
        Map<String,Object> data = new LinkedHashMap<>();
        repository.exportRows(uid).forEach((section, rows) -> data.put(section, readable(rows)));
        personalTables.export(uid).forEach((section, rows) -> data.put(section, readable(rows)));
        var entries = new ArrayList<Map<String,Object>>();
        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            for(var doc:repository.findPersonalDocumentByUserId(uid)) {
                String name=PersonalDataPatterns.UNSAFE_FILE_NAME.matcher(crypto.decryptText((String)doc.get("title_enc"))).replaceAll("_");
                zip.putNextEntry(new ZipEntry("documents/"+doc.get("item_id")+"-"+name));
                zip.write(crypto.decrypt(Base64.getDecoder().decode((String)doc.get("data_enc"))));
                zip.closeEntry();
            }
            for(var n:notes.all(uid)) {
                Map<String,Object> item = new LinkedHashMap<>();
                item.put("id",n.id());
                item.put("createdAt",n.createdAt().toString());
                item.put("text",n.content());
                item.put("aiText",n.aiText());
                if(n.isPhoto()) {
                    String ext = switch (Objects.toString(n.mediaType(),"")) {
                        case "image/png" -> ".png";
                        case "image/webp" -> ".webp";
                        case "image/gif" -> ".gif";
                        default -> ".jpg";
                    };
                    String name = "photos/"+n.id()+ext;
                    var bytes = notes.readBackup(n);
                    if(bytes.isPresent()) {
                        item.put("photo",name);
                        zip.putNextEntry(new ZipEntry(name));
                        zip.write(bytes.get());
                        zip.closeEntry();
                    } else item.put("photoUnavailable",true);
                }
                entries.add(item);
            }
            data.put("notes",entries);
            zip.putNextEntry(new ZipEntry("account.json"));
            zip.write(json.writeValueAsBytes(data));
            zip.closeEntry();
        }
    }

    @Override
    @Transactional
    public void erase(long uid) {
        guard.lockRow(uid);
        for(String path:repository.findMediaPathOfNoteByUserIdAndMediaPath(uid))
            guard.queueDeletion(path);
        personalTables.erase(uid, repository.findDisplayName(uid), PersonalDataMessages.DELETED_USER_NAME);
        repository.deleteDeliveryLogByUserId(uid);
        repository.deletePendingChoiceByUserId(uid);
        repository.deleteShareLinkByCreatedBy(uid);
        for(String table:PersonalTables.CORE)
            repository.deleteWhereByUserId(table, uid);
        repository.updateTaskAssigneeIdByAssigneeId(uid);
        // Không xóa dữ liệu của thành viên khác, không gán tác giả cũ cho người mới.
        for(long ws:repository.findWorkspaceByOwnerId(uid)) {
            var others = repository.findUserIdOfWorkspaceMemberByWorkspaceId(ws);
            if (!others.isEmpty()) {
                long owner = others.getFirst();
                repository.updateWorkspaceOwnerIdById(owner, ws);
                repository.updateWorkspaceMemberRoleByWorkspaceIdAndUserId(ws, owner);
            } else {
                repository.deleteShareLinkByWorkspaceId(ws);
                repository.deleteWorkspaceChatByWorkspaceId(ws);
                repository.deleteTaskByWorkspaceId(ws);
                repository.deleteWorkspaceById(ws);
            }
        }
        if(personalTables.stillShared(uid) || repository.countTaskByCreatedBy(uid)>0)
            repository.anonymizeUser(uid, PersonalDataMessages.DELETED_USER_NAME);
        else repository.deleteAppUserById(uid);
        events.publishEvent(new ContextForgotten(uid, List.of()));
    }
}
