package com.example.demo.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class CaseSearchRequestDto {
    // 프론트엔드가 보내는 모든 파라미터
    private String query = "";
    private int page = 0;      // (기본값 0)
    private int size = 20;     // (기본값 20)
    private String sort = "date"; // (기본값 "date")
    private List<String> tagFilters = new ArrayList<>();

    // 고급 필터 (프론트 filters state와 일치)
    private String specialty;
    private String severity;
    private String ageGroup;
    private String gender;
    private String dateRange;
}