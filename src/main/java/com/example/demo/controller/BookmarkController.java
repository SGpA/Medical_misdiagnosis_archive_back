package com.example.demo.controller;

import com.example.demo.document_and_entity.Bookmark;
import com.example.demo.document_and_entity.Case;
import com.example.demo.document_and_entity.User;
import com.example.demo.dto.CaseDto;
import com.example.demo.service.BookmarkService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
// ✅ [삭제] @CrossOrigin(origins = "http://localhost:3000") - 배포 주소에서 막히지 않도록 CORS 는 SecurityConfig(app.cors.allowed-origins) 한 곳에서만 설정
public class BookmarkController {

    private final BookmarkService bookmarkService;

    public BookmarkController(BookmarkService bookmarkService) {
        this.bookmarkService = bookmarkService;
    }

    // 북마크에 사례 추가
    // ✅ [수정] @PathVariable 에 이름("caseId")을 명시.
    //    이름을 생략하면 Spring 6.1+ 는 컴파일 옵션 '-parameters' 로 남긴 파라미터 이름에 의존하는데,
    //    VS Code(Eclipse 컴파일러)로 실행하면 이 옵션이 빠져서 IllegalArgumentException → 500 Internal Server Error 발생.
    @PostMapping("/users/bookmarks/{caseId}")
    public ResponseEntity<?> addBookmark(@PathVariable("caseId") String caseId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "로그인이 필요합니다."));
        }

        // ⭐️ Principal에서 User ID 가져오기 (DB ID 사용!)
        String userId = null;
        Object principal = authentication.getPrincipal();
        if (principal instanceof User) {
            userId = ((User) principal).getId();
        } else if (principal instanceof String) {
            // (String ID를 직접 사용하는 경우는 드뭅니다)
            // userId = (String) principal;
            // ⭐️ 또는 UserDetails에서 username(email)을 가져와서 DB에서 User ID 다시 조회
            // String userEmail = authentication.getName();
            // User user = userRepository.findByEmail(userEmail).orElse(null);
            // if (user != null) userId = user.getId();
        }

        if (userId == null) {
            System.err.println("사용자 ID를 가져올 수 없습니다.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "사용자 정보를 확인할 수 없습니다."));
        }

        try {
            bookmarkService.addBookmark(userId, caseId); // ⭐️ DB User ID 전달
            return ResponseEntity.ok(Map.of("message", "북마크가 추가되었습니다."));
        } catch (Exception e) {
            System.err.println("북마크 추가 오류: " + e.getMessage());
            // (예: 중복 추가 시 별도 처리 - 409 Conflict)
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "북마크 추가 중 오류 발생"));
        }
    }

    // ⬇️⬇️⬇️ 북마크 삭제 API 추가 ⬇️⬇️⬇️
    @DeleteMapping("/users/bookmarks/{caseId}")
    // ✅ [수정] @PathVariable 이름 명시 (위 addBookmark 주석 참고)
    public ResponseEntity<?> removeBookmark(@PathVariable("caseId") String caseId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "로그인이 필요합니다."));
        }

        // ⭐️ Principal에서 User ID 가져오기
        String userId = null;
        Object principal = authentication.getPrincipal();
        if (principal instanceof User) {
            userId = ((User) principal).getId();
        } // ... (위와 동일한 ID 추출 로직) ...

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "사용자 정보를 확인할 수 없습니다."));
        }

        try {
            // ⭐️ BookmarkService에 삭제 메서드 추가 필요!
            bookmarkService.removeBookmark(userId, caseId); // 예시
            return ResponseEntity.ok(Map.of("message", "북마크가 삭제되었습니다."));
        } catch (Exception e) {
            System.err.println("북마크 삭제 오류: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "북마크 삭제 중 오류 발생"));
        }
    }

    // ⬇️⬇️⬇️ 마이페이지용 북마크 목록 조회 API 추가 ⬇️⬇️⬇️
    @GetMapping("/users/bookmarks")
    public ResponseEntity<?> getMyBookmarks() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "로그인이 필요합니다."));
        }

        // ⭐️ Principal에서 User ID 가져오기
        String userId = null;
        Object principal = authentication.getPrincipal();
        if (principal instanceof User) {
            userId = ((User) principal).getId();
        } // ... (위와 동일한 ID 추출 로직) ...

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "사용자 정보를 확인할 수 없습니다."));
        }

        try {
            // 1. 사용자의 북마크 정보 (Bookmark 객체 리스트) 가져오기
            List<Bookmark> bookmarks = bookmarkService.getBookmarks(userId);

            // 2. 북마크된 Case ID 목록 (Set<String>) 추출
            Set<String> bookmarkedCaseIds = bookmarkService.changeSetBookmarks(bookmarks);

            if (bookmarkedCaseIds.isEmpty()) {
                // 북마크가 없으면 빈 리스트 반환
                return ResponseEntity.ok(Collections.emptyList());
            }

            // 3. Case ID 목록으로 실제 Case 객체 리스트 조회
            List<Case> bookmarkedCases = bookmarkService.viewCases(bookmarkedCaseIds);

            // 4. Case 리스트 -> CaseDto 리스트 변환 (⭐️ 북마크 여부는 항상 true!)
            List<CaseDto> bookmarksDto = bookmarkedCases.stream()
                    // 각 Case를 CaseDto로 변환, bookmarked는 true로 설정
                    .map(caseEntity -> CaseDto.fromEntity(caseEntity, true))
                    .collect(Collectors.toList());

            return ResponseEntity.ok(bookmarksDto); // ✅ DTO 리스트 반환

        } catch (Exception e) {
            System.err.println("북마크 목록 조회 오류: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "북마크 목록 조회 중 오류 발생"));
        }
    }
}
