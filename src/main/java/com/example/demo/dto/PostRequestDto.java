package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

// 게시글 작성·수정 요청
@Getter
@Setter
public class PostRequestDto {

    @NotBlank(message = "제목을 입력해 주세요.")
    @Size(max = 100, message = "제목은 100자 이하로 입력해 주세요.")
    private String title;

    @NotBlank(message = "내용을 입력해 주세요.")
    @Size(max = 5000, message = "내용은 5000자 이하로 입력해 주세요.")
    private String content;

    @Size(max = 3, message = "사례는 최대 3개까지 첨부할 수 있습니다.")
    private List<String> caseIds = new ArrayList<>();
}
