package com.example.demo.hackerrank.controller;

import com.example.demo.hackerrank.model.XFile;
import com.example.demo.hackerrank.repository.XFileRepository;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
public class RequestController {

    @Autowired
    private XFileRepository repo;

    @PostMapping(path = "/uploader", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> uploader(@RequestParam("files") MultipartFile[] files,
                                         @RequestParam("fileGroup") String fileGroup) throws IOException {
        //  When the form is submitted, the browser creates one or more "parts" in the HTTP request. Each part is labeled with its name.
        //  Spring then looks at your controller method. It sees @RequestParam("files") and says, "Okay, I need to find all the parts in the incoming request that are named 'files'."

        // @RequestParam("fileGroup") matches the name="fileGroup" attribute of the <input> tag, not the <label>.
        // The files themselves (report.txt, cert.pem) are just data. They have no meaning on their own. The fileGroup provides the context or metadata that tells your application what to do with them or how to organize them.
        for (MultipartFile file : files) {
            String filename = file.getOriginalFilename();
            XFile existingFile = repo.findByFileGroupAndFileName(fileGroup, filename);
            if (existingFile != null) {
                existingFile.setFileGroup(fileGroup);
                existingFile.setFile(file.getBytes());
                repo.save(existingFile);
            } else {
                XFile xFile = new XFile();
                xFile.setFileGroup(fileGroup);
                xFile.setFileName(filename);
                xFile.setFile(file.getBytes());
                repo.save(xFile);
            }
        }
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @GetMapping("/downloader")
    public ResponseEntity<byte[]> downloader(@RequestParam("fileGroup") String fileGroup) {
        List<XFile> files = repo.findByFileGroup(fileGroup);
        XFile xFile = files.get(0);
        return ResponseEntity.ok(xFile.getFile());
    }

    @PostMapping(path = "/simple-form", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<String> handleForm(
            @RequestParam("username") String username,
            @RequestParam("password") String password) {

        String message = "Received standard form submission. User: '" + username +
                "', Password Length: " + password.length();

        System.out.println(message);

        return ResponseEntity.ok(message);
    }
}
