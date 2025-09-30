package com.example.demo.document_and_entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "bookmarks")
public class Bookmark {
    @Id
    private String id;

    @Getter
    @Setter
    private String userId; // 누가 찜했는지
    @Getter
    @Setter
    private String caseId; // 어떤 사례를 찜했는지
    @Getter
    @Setter
    private LocalDateTime createdAt = LocalDateTime.now();
}