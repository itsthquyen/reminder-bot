package vn.botnhacviec.personalfile.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.personalfile.repository.PersonalFileRepository;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.stream.*;

@Repository
public class PersonalFileRepositoryImpl implements PersonalFileRepository {

    private static final String INSERT_PERSONAL_DOCUMENT =
            "insert into personal_document(item_id,data_enc,file_size,media_type) values(?,?,?,?)";
    private static final String FIND_DATA_ENC_OF_PERSONAL_DOCUMENT_BY_ITEM_ID =
            "select data_enc from personal_document where item_id=?";

    private final JdbcTemplate db;

    public PersonalFileRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public int insertPersonalDocument(long itemId, String dataEnc, int fileSize) {
        return db.update(INSERT_PERSONAL_DOCUMENT, itemId, dataEnc, fileSize, "application/octet-stream");
    }

    @Override
    public List<String> findDataEncOfPersonalDocumentByItemId(long id) {
        return db.queryForList(FIND_DATA_ENC_OF_PERSONAL_DOCUMENT_BY_ITEM_ID, String.class, id);
    }
}
