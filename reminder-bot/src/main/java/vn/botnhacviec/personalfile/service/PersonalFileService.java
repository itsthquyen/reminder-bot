package vn.botnhacviec.personalfile.service;

import vn.botnhacviec.personalitem.service.PersonalItemService;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.stream.*;

public interface PersonalFileService {

    record Download(String name,byte[] data) {}

    record Reading(String text,String suggestion) {}

    PersonalItemService.Item store(long uid,String filename,byte[] data);

    Download download(long uid,long id);

    Reading recognize(boolean voice,byte[] data);
}
