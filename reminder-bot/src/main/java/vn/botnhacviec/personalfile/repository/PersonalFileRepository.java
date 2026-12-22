package vn.botnhacviec.personalfile.repository;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.stream.*;

/** Truy vấn cơ sở dữ liệu của PersonalFileService. */
public interface PersonalFileRepository {

    int insertPersonalDocument(long itemId, String dataEnc, int fileSize);

    List<String> findDataEncOfPersonalDocumentByItemId(long id);
}
