package com.example.demo;

import com.example.demo.hackerrank.model.XFile;
import com.example.demo.hackerrank.repository.XFileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ApplicationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private XFileRepository repository;

    @BeforeEach
    public void setUp() {
        repository.deleteAll();
    }

    @Test
    public void testUploadAndDownloadSingleFile() {
        String fileGroup = "docs_" + getRandom(1000);
        String filename = "file.txt";
        byte[] content = "hello world".getBytes();

        restTemplate.postForEntity("/uploader", prepareRequest(fileGroup, Map.of(filename, content)), String.class);


        ResponseEntity<byte[]> response = restTemplate.getForEntity("/downloader?fileGroup={fileGroup}", byte[].class, fileGroup);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertArrayEquals(content, response.getBody());
    }

    @Test
    public void testUploadAndDownloadMultipleFiles() throws IOException {
        String fileGroup = "certs_" + getRandom(1000);
        Map<String, byte[]> filesToUpload = new HashMap<>();
        filesToUpload.put("cert1.pem", "content1".getBytes());
        filesToUpload.put("cert2.pem", "content2".getBytes());

        restTemplate.postForEntity("/uploader", prepareRequest(fileGroup, filesToUpload), String.class);

        List<XFile> savedFiles = repository.findByFileGroup(fileGroup);
        byte[] expectedZipBytes = ZipHelper.createZipFromFiles(savedFiles);

        ResponseEntity<byte[]> response = restTemplate.getForEntity("/downloader?fileGroup={fileGroup}", byte[].class, fileGroup);
        byte[] actualZipBytes = response.getBody();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertArrayEquals(expectedZipBytes, actualZipBytes);
    }

    @Test
    public void testDownloadNotFound() {
        ResponseEntity<byte[]> response = restTemplate.getForEntity("/downloader?fileGroup=nonexistent", byte[].class);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    public void testReplaceFile() {
        String fileGroup = "reports_" + getRandom(1000);
        String filename = "report.docx";

        restTemplate.postForEntity("/uploader", prepareRequest(fileGroup, Map.of(filename, "version1".getBytes())), String.class);
        assertEquals(1, repository.findByFileGroup(fileGroup).size());

        restTemplate.postForEntity("/uploader", prepareRequest(fileGroup, Map.of(filename, "version2".getBytes())), String.class);
        assertEquals(1, repository.findByFileGroup(fileGroup).size());

        ResponseEntity<byte[]> response = restTemplate.getForEntity("/downloader?fileGroup={fileGroup}", byte[].class, fileGroup);
        assertArrayEquals("version2".getBytes(), response.getBody());
    }

    // THIS TEST IS VERBATIM AS YOU PROVIDED. IT HAS NOT BEEN CHANGED.
    @Test
    public void testFileSizeExceeds() {
        String fileGroup = "fileGroup_" + getRandom(Integer.MAX_VALUE);

        Map<String, byte[]> files = new HashMap<>();

        String filename1 = "file_" + getRandom(Integer.MAX_VALUE) + ".txt";
        String filename2 = "file_" + getRandom(Integer.MAX_VALUE) + ".txt";

        byte[] file1 = new byte[getRandom(100) * 1024]; // valid
        byte[] file2 = new byte[getRandom(100) * 1024 * 1024]; // invalid

        files.put(filename1, file1);
        files.put(filename2, file2);

        ResponseEntity<String> response = restTemplate.postForEntity("/uploader", prepareRequest(fileGroup, files), String.class);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(0, repository.findByFileGroup(fileGroup).size());
    }

    private int getRandom(int bound) {
        if (bound <= 0) {
            return 1;
        }
        return ThreadLocalRandom.current().nextInt(bound) + 1;
    }

    private HttpEntity<MultiValueMap<String, Object>> prepareRequest(String fileGroup, Map<String, byte[]> files) {
        // The overall request headers
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);

        MultiValueMap<String, Object> multipartBody = new LinkedMultiValueMap<>();

        // Part 1: The fileGroup String
        // Instead of adding a raw string, wrap it in an HttpEntity to make it an explicit part.
        HttpHeaders fileGroupHeaders = new HttpHeaders();
        fileGroupHeaders.setContentType(MediaType.TEXT_PLAIN); // Explicitly a text part
        HttpEntity<String> fileGroupPart = new HttpEntity<>(fileGroup, fileGroupHeaders);
        // Add the Content-Disposition header for the form field
        multipartBody.add("fileGroup", fileGroupPart);


        // Part 2: The Files
        for (Map.Entry<String, byte[]> fileEntry : files.entrySet()) {
            String filename = fileEntry.getKey();
            byte[] content = fileEntry.getValue();

            // The ByteArrayResource is the standard way to represent the file content
            ByteArrayResource resource = new ByteArrayResource(content) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };

            // Wrap the resource in an HttpEntity to be explicit
            HttpHeaders fileHeaders = new HttpHeaders();
            // The Content-Disposition header is crucial for the server to identify it as a file
            fileHeaders.setContentDisposition(ContentDisposition.builder("form-data").name("files").filename(filename).build());
            HttpEntity<ByteArrayResource> filePart = new HttpEntity<>(resource, fileHeaders);

            multipartBody.add("files", filePart);
        }

        // Combine the multipart body and the overall request headers
        return new HttpEntity<>(multipartBody, requestHeaders);
    }
}
