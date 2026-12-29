package com.example.demo.document_and_entity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public interface CaseRepository extends MongoRepository<Case, String> {
    Optional<Case> findByDoi(String doi); // 이미 존재하는지 확인

    // pmid 필드만 담는 프로젝션
    interface PmidOnly {
        String getPmid();
    }

    // List<String> 으로 받으면 pmid 값이 제대로 안 나와서 중복 체크가 안 됐음. 프로젝션으로 pmid 만 꺼냄
    @Query(value = "{ 'pmid' : { $ne : null } }", fields = "{ 'pmid' : 1, '_id' : 0 }")
    List<PmidOnly> findAllPmidProjections();

    default List<String> findAllPmids() {
        return findAllPmidProjections().stream()
                .map(PmidOnly::getPmid)
                .filter(Objects::nonNull)
                .toList();
    }

    List<Case> findByTitle(String title);

    Page<Case> findAll(Pageable pageable);
//    Optional<Case> findByPmid(String pmid);
}
