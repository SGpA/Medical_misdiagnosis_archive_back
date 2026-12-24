package com.example.demo.document_and_entity;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CommentRepository extends MongoRepository<Comment, String> {

    // 게시글의 댓글 목록 (오래된 순)
    List<Comment> findByPostIdOrderByCreatedAtAsc(String postId);

    // 게시글 삭제 시 댓글도 함께 삭제
    long deleteByPostId(String postId);
}
