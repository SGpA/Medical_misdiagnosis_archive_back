package com.example.demo.controller;

import com.example.demo.document_and_entity.*;
import com.example.demo.dto.CaseDto;
import com.example.demo.dto.CaseSearchRequestDto;
import com.example.demo.service.CaseService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:3000",
        allowCredentials = "true")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    // 사례 업데이트
    @PostMapping("/admin/cases/import")
    public ResponseEntity<?> updateCases() {
        caseService.updateCasesFromApi();
        return ResponseEntity.ok(Map.of("message", "사례 업데이트 완료"));
    }

    // 사례 가져오기
    @GetMapping
    public List<Case> getAllCases() {
        return caseService.getAllCases();
    }

    // 사례 관리 (DB -> 프론트)
    @GetMapping("/admin/cases/getCases")
    public ResponseEntity<Map<String, Object>> getAdminCases(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "limit", defaultValue = "20") int size) {

        Page<Case> casePage = caseService.getCasesByAdmin(page - 1, size);

        // 2. 새로운 HashMap을 생성
        Map<String, Object> response = new HashMap<>();

        // 3. 프론트엔드가 원하는 Key 이름으로 데이터와 페이지 정보를 직접 넣어줌
        response.put("cases", casePage.getContent());
        response.put("totalPages", casePage.getTotalPages());

        // 4. 완성된 Map을 반환
        return ResponseEntity.ok(response);
    }

    // 검색창 사례 관리 (DB -> 프론트)
//    @GetMapping("/cases/search")
//    public Page<Case> searchCases(@RequestParam(required = false) String query,
//                                  @RequestParam(defaultValue = "0") int page,
//                                  @RequestParam(defaultValue = "20") int size) {
//
//
//        System.out.println("=== 사례 검색 호출===");
//        System.out.println("=== " + query + " " + page + " " + size);
//        System.out.println("=== 사례 검색 종료===");
//
//        // 데이터 전부 가져오기 X , 일정 페이지만 가져오게 함
//        Pageable pageable = PageRequest.of(page, size);
//        return caseService.searchCases(query, pageable);
//    }


    // 전체 사례 검색
    @GetMapping("/search")
    public Page<CaseDto> getAllSearchCases(@ModelAttribute CaseSearchRequestDto request) {
        return caseService.findAllCases(request);
    }

    // 메인 화면 사례 가져오기
    @GetMapping("/search/latest")
    public ResponseEntity<List<Case>> getLatestCases() {
        List<Case> latestCases = caseService.getLatestCases();
        return ResponseEntity.ok(latestCases);
    }
}
