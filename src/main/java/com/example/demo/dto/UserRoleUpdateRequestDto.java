package com.example.demo.dto;

public class UserRoleUpdateRequestDto {
    private String role;

    // 기본 생성자
    public UserRoleUpdateRequestDto() {
    }

    // 모든 필드를 포함하는 생성자
    public UserRoleUpdateRequestDto(String role) {
        this.role = role;
    }

    public String getRole() {
        return role;
    }

    
    public void setRole(String role) {
        this.role = role;
    }
}
