package com.example.demo.controller;

import com.example.demo.document_and_entity.User;
import com.example.demo.service.AdminService;
import com.example.demo.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:3000",
        allowCredentials = "true")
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
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer page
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
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable String userId) {
        // 서비스 호출해서 userId에 해당하는 사용자 삭제
        adminService.deleteUser(userId);
        Map<String, String> response = new HashMap<>();
        response.put("message", "사용자가 삭제되었습니다.");
        return ResponseEntity.ok(response); // 200 OK + JSON 응답
    }

    // 관리자 로그아웃

    // 사례 목록 조회

    // 회원 권한 업데이트 기능
   // @PutMapping("/admin/users/{userId}/role")
   // public ResponseEntity<Void> updateUserRole(String userId, String role) {
   //     adminService.updateUserRole(userId, role);
    //}
}
