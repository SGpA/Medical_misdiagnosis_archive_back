package com.example.demo.document_and_entity;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends MongoRepository<User, String> {
    Optional<User> findByName(String name);
    Optional<User> findByEmail(String email);
    List<User> findByRole(String role);
    List<User> findAll(); // 회원 전체 조회
    void deleteById(String id); // 탈퇴
    Optional<User> findByResetPasswordToken(String token);
}
