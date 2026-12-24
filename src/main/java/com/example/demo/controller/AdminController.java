package com.example.demo.controller;

import com.example.demo.document_and_entity.User;
import com.example.demo.dto.UserRoleUpdateRequestDto;
import com.example.demo.service.AdminService;
import com.example.demo.service.UserService;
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
public class AdminController {

   // private final UserService userService;
    private final AdminService adminService;

    public AdminController(AdminService adminService, UserService userService) {
       // this.userService = userService;
        this.adminService = adminService;
    }


    // 유저 목록 조회
    @GetMapping("/admin/users")
    public List<User> getUsers(
            // ✅ [수정] @RequestParam 이름 명시 ('-parameters' 플래그 없이 컴파일돼도 동작하도록)
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "page", required = false) Integer page
    ) {
        if(role != null){
            // role에 따른 필터링
            return adminService.findByRole(role);
        }
        // 기본: 전체 유저 반환
        return adminService.getAllUsers();
    }

    // 관리자가 가입자 삭제할 수 있는 기능
    @DeleteMapping("/admin/users/{userId}")
    // ✅ [수정] @PathVariable 이름 명시
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable("userId") String userId) {
        // 서비스 호출해서 userId에 해당하는 사용자 삭제
        adminService.deleteUser(userId);
        Map<String, String> response = new HashMap<>();
        response.put("message", "사용자가 삭제되었습니다.");
        return ResponseEntity.ok(response); // 200 OK + JSON 응답
    }

    // 회원 권한 업데이트 기능
    @PatchMapping("/admin/users/{userId}/role")
    public ResponseEntity<?> updateUserRole(
            @PathVariable("userId") String userId, // ✅ [수정] 이름 명시
            @RequestBody UserRoleUpdateRequestDto request, // ⬅️ DTO로 요청 본문 수신
            Authentication authentication // ⬅️ Spring Security가 제공하는 관리자 정보
    ) {
        // 1. 현재 로그인한 관리자 이메일 추출
        // Authentication.getName()은 UserDetailsService에서 반환하는 principal, 일반적으로 이메일입니다.
        String adminEmail = authentication.getName();

        // 2. 새 역할 값 추출
        String newRole = request.getRole();

        // 3. 서비스 호출
        try {
            adminService.updateUserRole(userId, newRole, adminEmail);

            return ResponseEntity.ok(Map.of("message", "사용자 " + userId + "의 권한이 " + newRole + "로 변경되었습니다."));

        } catch (IllegalArgumentException e) {
            // 역할 값이 유효하지 않을 때 (400 Bad Request)
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (RuntimeException e) {
            // 사용자를 찾지 못했을 때 (404 Not Found)
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            // 기타 서버 오류
            System.err.println("권한 변경 중 서버 오류: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "서버 오류로 권한 변경 실패"));
        }
    }
}
