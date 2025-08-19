package com.example.demo.hackerrank.repository;

import com.example.demo.hackerrank.model.XFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface XFileRepository extends JpaRepository<XFile, Long> {

    List<XFile> findByFileGroup(String fileGroup);

    XFile findByFileGroupAndFileName(String fileGroup, String fileName);
}
