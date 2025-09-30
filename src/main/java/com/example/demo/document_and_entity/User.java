package com.example.demo.document_and_entity;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Setter
@Getter
@Document(collection = "users")
public class User {


    @Id
    private String id;

//    private String username;
    private String name;
    private String password;
    private String email;
    private String specialty;
    private String institution;
    private String role; // admin , user 분리해서 관리하기 위함
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}
