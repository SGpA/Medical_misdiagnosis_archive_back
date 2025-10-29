package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Getter
public class ResetPasswordRequestDto {

    @NotBlank(message = "토큰은 필수입니다.")
    private String token;

    @NotBlank(message = "새 비밀번호는 필수입니다.")
    // @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다.") 등 추가 가능
    private String newPassword;
}