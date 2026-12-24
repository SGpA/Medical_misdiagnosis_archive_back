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

    // ⚠️ 기존 코드(List<String> + fields 프로젝션)는 문서 전체를 String으로 변환하려 해서
    //    실제 PMID 값이 아닌 값이 들어가거나 변환에 실패했음 → 중복 체크가 동작하지 않음.
    //    프로젝션 인터페이스로 받아서 pmid 문자열만 추출하도록 수정.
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
