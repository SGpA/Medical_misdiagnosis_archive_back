package com.example.demo.document_and_entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.List;

@Document(collection = "cases")
public class Case {
    // getter / setter
    @Getter
    @Setter
    @Id
    private String id;

    @Getter
    @Setter
    private String pmid;
    @Getter
    @Setter
    private String title;
    @Getter
    @Setter
    private String summary;
    @Getter
    @Setter
    private String doi;
    @Getter
    @Setter
    private LocalDate publicationDate;
    @Getter
    @Setter
    private String category;
    @Getter
    @Setter
    private String description;
    @Getter
    @Setter
    private String authors;
    @Getter
    @Setter
    private String pubDate;
    @Getter
    @Setter
    private String link;
    @Getter
    @Setter
    private List<String> tags;
    @Getter
    @Setter
    private String initialDiagnosis;
    @Getter
    @Setter
    private String correctDiagnosis;

}
