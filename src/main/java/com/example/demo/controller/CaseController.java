package com.example.demo.controller;

import com.example.demo.document_and_entity.*;
import com.example.demo.dto.CaseDto;
import com.example.demo.dto.CaseSearchRequestDto;
import com.example.demo.service.CaseService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
// ✅ [삭제] @CrossOrigin(origins = "http://localhost:3000") - 배포 주소에서 막히지 않도록 CORS 는 SecurityConfig(app.cors.allowed-origins) 한 곳에서만 설정
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    // 사례 임포트 해오기
    @PostMapping("/admin/cases/import")
    public ResponseEntity<?> updateCases(Authentication authentication) {

        String adminIdentifier = authentication.getName();
        if (authentication.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            // ⛔️ 이 블록은 SecurityConfig의 hasRole("ADMIN") 때문에 실행되면 안 되지만, 방어적 코드로 유지 가능
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "관리자 권한이 필요합니다."));
        }

        try {
            int savedCount = caseService.updateCasesFromApi();

            // 3. ⭐️ 성공 로그에 관리자 정보 포함
            System.out.println("✅ ADMIN ACTION: Data import completed by " + adminIdentifier + " (" + savedCount + "건)");

            return ResponseEntity.ok(Map.of("message", "사례 업데이트 완료", "savedCount", savedCount));

        } catch (IllegalStateException e) {
            // 이미 가져오기가 진행 중인 경우
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            System.err.println("❌ 데이터 임포트 중 오류 발생: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "데이터 업데이트 중 서버 오류가 발생했습니다."));
        }
    }

    // 사례 임포트 중지
    @PostMapping("/admin/cases/import/cancel")
    public ResponseEntity<?> cancelImport() {
        boolean cancelled = caseService.cancelCaseImport();
        return ResponseEntity.ok(Map.of(
                "cancelled", cancelled,
                "message", cancelled ? "중지 요청을 보냈습니다." : "진행 중인 가져오기 작업이 없습니다."
        ));
    }

    @DeleteMapping("/cases/{id}")
    // ✅ [수정] @PathVariable 이름 명시 ('-parameters' 플래그 없이 컴파일돼도 동작하도록)
    public ResponseEntity<?> deleteCase(@PathVariable("id") String id) {
        try {
            // 1. 서비스에 삭제 요청
            caseService.deleteCase(id);

            // 2. 성공 응답 반환
            return ResponseEntity.ok(Map.of("message", "사례 ID " + id + "가 성공적으로 삭제되었습니다."));

        } catch (RuntimeException e) {
            System.err.println("사례 삭제 실패: " + id + ", 에러: " + e.getMessage());
            // 3. 사례를 찾을 수 없거나 DB 오류 시 404/500 반환
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        }
    }

    // 사례 가져오기
    @GetMapping
    public List<Case> getAllCases() {
        return caseService.getAllCases();
    }

    // 사례 관리 (DB -> 프론트)
    @GetMapping("/admin/cases/getCases")
    public ResponseEntity<Map<String, Object>> getAdminCases(
            // ⭐️ @RequestParam으로 page와 size를 받습니다.
            // ✅ [수정] @RequestParam 이름("page") 명시
            @RequestParam(name = "page", defaultValue = "0") int page, // ⬅️ 프론트에서 0-based로 변환했거나, 1-based로 보내서 여기서 0으로 사용할 경우
            @RequestParam(name = "size", defaultValue = "30") int size) {

        // 1. Pageable 객체 생성
        Pageable pageable = PageRequest.of(page, size);

        // 2. 서비스 호출 (adminService에 메서드가 있다고 가정)
        Page<Case> casePage = caseService.getCasesByAdmin(pageable);

        // 3. 응답 Map 생성 및 반환
        Map<String, Object> response = new HashMap<>();
        response.put("cases", casePage.getContent());
        response.put("totalPages", casePage.getTotalPages());
        // ⭐️ 응답 구조 확인: 프론트엔드가 { cases, totalPages }를 기대하는지 확인

        return ResponseEntity.ok(response);
    }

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
    
    // 상세 사례 페이지
    @GetMapping("/cases/{id}")
    // ✅ [수정] @PathVariable 이름("id") 명시.
    //    이름이 없으면 '-parameters' 없이 컴파일된 환경(VS Code 실행)에서 IllegalArgumentException 발생 →
    //    /error 로 포워드 → 프론트에서는 500(로그인 시) / 401(비로그인 시) 를 받아 "사례를 찾을 수 없습니다" 가 표시됐음.
    public ResponseEntity<CaseDto> getCaseById(@PathVariable("id") String id) {
        System.out.println("실행됨");
        try {
            CaseDto caseDto = caseService.getCaseDetailById(id);
            return ResponseEntity.ok(caseDto);
        } catch (RuntimeException e) {
            System.err.println("사례 조회 실패: " + id + ", 에러: " + e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    // 사례 수정 (관리자)
    @PostMapping("/admin/cases/{caseId}/modify")
    // ✅ [수정] @PathVariable 이름("caseId") 명시
    public ResponseEntity<?> updateCaseDetails(@RequestBody Case updatedCase, @PathVariable("caseId") String caseId, Authentication authentication) {

        // 1. 관리자 이메일 추출 (감사 로그용)
        String adminEmail = authentication.getName();

        try {
            // 2. 서비스 호출 (수정된 Case 객체 전체를 전달)
            Case result = caseService.updateCase(caseId, updatedCase, adminEmail);
            return ResponseEntity.ok(result);

        } catch (RuntimeException e) {
            System.err.println("사례 수정 실패: " + e.getMessage());
            // 404 Not Found 또는 잘못된 요청으로 처리
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "사례 수정 실패: " + e.getMessage()));
        }
    }

    @GetMapping("/tags/unique") // ⬅️ 프론트엔드에서 호출할 경로
    public ResponseEntity<List<String>> getUniqueTags() {

        List<String> tags = caseService.findUniqueTags();

        return ResponseEntity.ok(tags);
    }
}
