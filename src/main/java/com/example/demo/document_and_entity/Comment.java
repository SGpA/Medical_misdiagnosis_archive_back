package com.example.demo.document_and_entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

// 커뮤니티 게시글의 댓글 (대댓글 없이 한 단계)
@Getter
@Setter
@Document(collection = "comments")
public class Comment {
    @Id
    private String id;

    @Indexed
    private String postId;

    private String authorId;
    private String authorName;

    private String content;

    private LocalDateTime createdAt;
}
