package com.example.demo.document_and_entity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CaseRepository extends MongoRepository<Case, String> {
    Optional<Case> findByDoi(String doi); // 이미 존재하는지 확인

    @Query(value = "{}", fields = "{ 'pmid' : 1 }")
    List<String> findAllPmids();

    List<Case> findByTitle(String title);

    Page<Case> findAll(Pageable pageable);
//    Optional<Case> findByPmid(String pmid);
}