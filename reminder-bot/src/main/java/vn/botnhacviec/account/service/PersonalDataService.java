package vn.botnhacviec.account.service;

import java.io.*;
import java.util.*;
import java.util.zip.*;

public interface PersonalDataService {

    void export(long uid, OutputStream output) throws IOException;

    void erase(long uid);
}
