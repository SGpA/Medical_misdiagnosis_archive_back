package com.example.demo.dto;

public class UserRoleUpdateRequestDto {
    // ⭐️ 클라이언트가 전송하는 새로운 권한 값을 받습니다.
    private String role;

    // 기본 생성자 (JSON Deserialization을 위해 필요)
    public UserRoleUpdateRequestDto() {
    }

    // 모든 필드를 포함하는 생성자 (테스트 또는 명시적 생성을 위해 유용)
    public UserRoleUpdateRequestDto(String role) {
        this.role = role;
    }

    /**
     * Getter: Spring Boot가 JSON의 "role" 필드를 매핑할 때 사용
     */
    public String getRole() {
        return role;
    }

    /**
     * Setter: Spring Boot가 JSON을 객체로 변환할 때 사용
     */
    public void setRole(String role) {
        this.role = role;
    }
}
