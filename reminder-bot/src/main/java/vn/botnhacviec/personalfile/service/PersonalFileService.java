package vn.botnhacviec.personalfile.service;

import vn.botnhacviec.personalfile.dto.FileDownload;
import vn.botnhacviec.personalfile.dto.MediaReading;
import vn.botnhacviec.personalitem.dto.PersonalItemView;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.stream.*;

public interface PersonalFileService {

    PersonalItemView store(long uid,String filename,byte[] data);

    FileDownload download(long uid,long id);

    /** Máy chủ có cài bộ đọc giọng nói hoặc hóa đơn không. */
    boolean canRead(boolean voice);

    MediaReading recognize(boolean voice,byte[] data);
}
