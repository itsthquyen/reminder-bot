package vn.botnhacviec.personalfile.rest;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.config.AuthInterceptor;
import vn.botnhacviec.personalfile.constants.PersonalFileApiMessages;
import vn.botnhacviec.personalfile.dto.MediaReading;
import vn.botnhacviec.personalfile.service.PersonalFileService;
import vn.botnhacviec.personalitem.dto.PersonalItemView;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/app/organizer/files")
public class PersonalFileController {
    private final PersonalFileService files;
    public PersonalFileController(PersonalFileService files) {this.files=files;}

    @PostMapping
    public PersonalItemView upload(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestParam MultipartFile file) throws IOException {
        return files.store(uid,file.getOriginalFilename(),file.getBytes());
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> download(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id) {
        var result=files.download(uid,id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(result.name(),StandardCharsets.UTF_8).build().toString())
                .body(result.data());
    }

    @PostMapping("/read")
    public MediaReading read(@RequestParam MultipartFile file,@RequestParam String mode) throws IOException {
        if(!mode.equals("voice") && !mode.equals("receipt")) throw ApiException.badRequest(PersonalFileApiMessages.CHON_LOAI_NHAN_DANG);
        return files.recognize(mode.equals("voice"),file.getBytes());
    }
}
