package com.example.demo.controller;

import com.example.demo.document_and_entity.User;
import com.example.demo.service.AdminService;
import com.example.demo.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
    public ResponseEntity<Void> deleteUser(@PathVariable String userId) {
        // 서비스 호출해서 userId에 해당하는 사용자 삭제
        adminService.deleteUser(userId);
        return ResponseEntity.noContent().build(); // 204 No Content
    }

    // 관리자 로그아웃

    // 사례 목록 조회




//    // 관리자 '업데이트' 페이지 열기
//    @GetMapping("/update")
//    public String showUpdatePage() {
//        return "update_cases";
//    }
//
//    // 버튼 눌렀을 때 실제 업데이트 실행
//    @PostMapping("/update")
//    public String updateCases() {
//
//        adminService.updateCases();   // 사례 업데이트
//        return "redirect:/cases/cases"; // 업데이트 후 사례 목록 페이지로 이동
//    }
//
//    // 관리자가 가입자 관리할 수 있는 기능
//    @GetMapping("/member")
//    public String manageMember(Model model) {
//
//
//        List<User> users = adminService.getAllUsers();  // 관리자면 DB에서 회원 목록 가져오기
//        model.addAttribute("users", users);
//        return "admin_management";
//
//    }
//

}
