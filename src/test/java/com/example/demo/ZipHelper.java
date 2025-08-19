package com.example.demo;


import com.example.demo.hackerrank.model.XFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;


public class ZipHelper {
    public static byte[] createZipFromFiles(List<XFile> files) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (XFile file : files) {
                ZipEntry entry = new ZipEntry(file.getFileName());
                zos.putNextEntry(entry);
                zos.write(file.getFile());
                zos.closeEntry();
            }
            zos.finish();
            return baos.toByteArray();
        }
    }
}
