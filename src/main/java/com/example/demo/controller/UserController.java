package com.example.demo.controller;

import com.example.demo.document_and_entity.*;
import com.example.demo.service.BookmarkService;
import com.example.demo.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:3000",
        allowCredentials = "true")
public class UserController {

    private final UserService userService;
    private final BookmarkService bookmarkService;
    private final UserRepository userRepository;

    public UserController(BookmarkService bookmarkService, UserService userService, UserRepository userRepository) {
        this.bookmarkService = bookmarkService;
        this.userService = userService;
        this.userRepository = userRepository;
    }

    // 회원가입
    @PostMapping("/auth/register")
    public ResponseEntity<?> registerUser(@RequestBody User userData) {
        System.out.print(userData);
        // userData를 받아서 DB에 저장하는 로직
        userService.userRegister(userData);

        Map<String, String> res = new HashMap<>();
        res.put("message", "회원가입 성공!");
        return ResponseEntity.ok(res);
    }

    // 로그인
    @PostMapping("/auth/login")
    public ResponseEntity<?> loginUser(@RequestBody User userData, HttpSession session) {
        User loginUser = userService.checkUser(userData.getEmail(), userData.getPassword());

        if (loginUser != null) {
            session.setAttribute("loginUser", loginUser);
            Map<String, String> res = new HashMap<>();
            res.put("message", "로그인 성공!");
            return ResponseEntity.ok().body(res);
        } else {
            Map<String, String> res = new HashMap<>();
            res.put("message", "로그인 실패! 다시 시도하세요!");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(res);
        }
    }

    // 유저 로그아웃
    @PostMapping("/auth/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate(); // 세션 종료
        Map<String, String> res = new HashMap<>();
        res.put("message", "로그아웃 성공");
        return ResponseEntity.ok(res);
    }

    // 유저 정보 가져오기
    @GetMapping("/users/profile")
    public ResponseEntity<?> getUserProfile(HttpSession session) {
        User loginUser = (User) session.getAttribute("loginUser");
        if (loginUser != null) {
            System.out.println("정보 불러오기 실행됨");
            return ResponseEntity.ok(loginUser); // 로그인 상태면 User 객체 반환
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인 필요");
        }
    }

    // 유저 정보 업데이트
    @PutMapping("/users/profile")
    public ResponseEntity<?> updateUserProfile(@RequestBody User userData,
                                               HttpSession session) {
        User loginUser = (User) session.getAttribute("loginUser");

        if (loginUser != null) {
            userService.updateUserProfile(userData, loginUser);
            session.setAttribute("loginUser", loginUser);
            return ResponseEntity.ok(loginUser); // 로그인 상태면 User 객체 반환
        } else {
            System.out.println("업데이트 실행 안됨");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인 필요");
        }
    }

    // 유저 계정 삭제
    @DeleteMapping("/users/profile")
    public ResponseEntity<?> deleteUserProfile(HttpSession session) {
        User exitUser = (User) session.getAttribute("loginUser");

        if (exitUser != null) {
            userService.deleteUser(exitUser);
            session.invalidate();
            return ResponseEntity.ok(Map.of("message", "계정 삭제 완료"));
        } else
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "로그인 필요"));
    }

    // 유저 비밀번호 변경
    @PostMapping("/users/{userId}/password")
    public ResponseEntity<?> updateUserPassword(
            @PathVariable String userId,
            @RequestBody String newPassword,
            HttpSession session) {

        System.out.println(newPassword);

        userService.updateUserPassword(userId, newPassword);
        session.invalidate();
        return ResponseEntity.ok(Map.of("message", "비밀번호가 변경되었습니다. 다시 로그인해주세요"));
    }

    // 북마크에 사례 추가
    //@PostMapping("/users/bookmarks")
    //public ResponseEntity<?> updateUserPassword() {


    //}


    // 북마크 사례 가져오기

    // 북마크한 사례 제거
    // @DeleteMapping("/users/bookmarks/{caseId}")
    // public ResponseEntity<?> removeBookmark() {

    //}
    // 검색 기록 가져오기
}