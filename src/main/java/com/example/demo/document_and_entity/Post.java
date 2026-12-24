package com.example.demo.document_and_entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// 커뮤니티 게시글
@Getter
@Setter
@Document(collection = "posts")
public class Post {
    @Id
    private String id;

    private String title;
    private String content;

    // 작성자 (이름은 표시용으로 함께 저장)
    @Indexed
    private String authorId;
    private String authorName;

    // 첨부한 사례 ID 목록 (최대 3개)
    private List<String> caseIds = new ArrayList<>();

    // 목록에서 댓글 수를 보여주기 위해 저장 (댓글 작성·삭제 시 증감)
    private int commentCount = 0;

    @Indexed
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
