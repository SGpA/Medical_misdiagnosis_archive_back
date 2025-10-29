package com.example.demo.document_and_entity;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface BookmarkRepository extends MongoRepository<Bookmark, String> {

    // 특정 사용자가 찜한 모든 사례 조회
    List<Bookmark> findByUserId(String userId);

    // 특정 사용자 & 특정 사례가 이미 찜됐는지 확인
    boolean existsByUserIdAndCaseId(String userId, String caseId);

    // 특정 사용자의 특정 사례 삭제
    long deleteByUserIdAndCaseId(String userId, String caseId);
}