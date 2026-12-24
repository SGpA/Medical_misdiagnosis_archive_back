package com.example.demo.controller;

import com.example.demo.document_and_entity.*;
import com.example.demo.dto.ForgotPasswordRequestDto;

import com.example.demo.dto.LoginRequestDto;
import com.example.demo.dto.ResetPasswordRequestDto;
import com.example.demo.service.PasswordResetService;
import com.example.demo.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
// ✅ [삭제] @CrossOrigin(origins = "http://localhost:3000") - 배포 주소에서 막히지 않도록 CORS 는 SecurityConfig(app.cors.allowed-origins) 한 곳에서만 설정
public class UserController {

    private final UserService userService;
    private final PasswordResetService passwordResetService;
    private final AuthenticationManager authenticationManager;

    public UserController(UserService userService, PasswordResetService passwordResetService, AuthenticationManager authenticationManager) {
        this.userService = userService;
        this.passwordResetService = passwordResetService;
        this.authenticationManager = authenticationManager;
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

    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody LoginRequestDto loginRequest, HttpServletRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword())
            );

            // (2-2) 인증 성공: SecurityContext 생성 및 홀더에 저장
            SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
            securityContext.setAuthentication(authentication);
            SecurityContextHolder.setContext(securityContext);

            // (2-3) ⭐️ 세션에 SecurityContext 저장 (이게 핵심!)
            HttpSession session = request.getSession(true); // true: 없으면 생성
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, securityContext);

            // (2-4) 사용자 정보 반환 (프론트 UserContext 업데이트용)
            // (주의: UserDetails 또는 User 엔티티에 맞게 캐스팅)
            User userDetails = (User) authentication.getPrincipal();
            // (DTO로 변환해서 반환하는 것이 더 안전합니다)
            Map<String, Object> userInfo = Map.of(
                    "id", userDetails.getId(),
                    "email", userDetails.getEmail(),
                    "name", userDetails.getName(),
                    "role", userDetails.getRole()
            );

            System.out.println("로그인 성공: " + userDetails.getEmail());
            return ResponseEntity.ok(userInfo); // ⭐️ 사용자 정보와 함께 200 OK

        } catch (Exception e) {
            System.err.println("로그인 실패 원인: " + e.getClass().getName() + " - " + e.getMessage()); // ⭐️ 예외 종류 출력
            e.printStackTrace(); // ⭐️ 전체 스택 트레이스 출력 (더 자세한 정보)
            // (2-5) 로그인 실패: 401 Unauthorized 응답
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "로그인 실패! 다시 시도하세요!"));
        }
    }

    // (3) ⭐️ API 방식 로그아웃 처리
    @PostMapping("/auth/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        try {
            HttpSession session = request.getSession(false); // false: 없으면 null
            if (session != null) {
                session.invalidate(); // (3-1) 세션 무효화
            }
            SecurityContextHolder.clearContext(); // (3-2) SecurityContext 비우기
            System.out.println("로그아웃 성공");
            return ResponseEntity.ok(Map.of("message", "로그아웃 되었습니다."));
        } catch (Exception e) {
            System.err.println("로그아웃 실패: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "로그아웃 중 오류 발생"));
        }
    }

    @GetMapping("/users/profile")
    public ResponseEntity<?> getUserProfile() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "로그인이 필요합니다.")); // 👈 Map 사용 권장
        }

        try {
            User loginUser = (User) authentication.getPrincipal();

            return ResponseEntity.ok(loginUser);

        } catch (ClassCastException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "사용자 정보를 가져오는 중 오류 발생"));
        } catch (Exception e) { // 기타 예외 처리
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "서버 오류 발생"));
        }
    }

    // 유저 정보 업데이트
    @PutMapping("/users/profile")
    public ResponseEntity<?> updateUserProfile(@RequestBody User userData, HttpSession session) {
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
        } else return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "로그인 필요"));
    }

    // 유저 비밀번호 변경
    @PostMapping("/users/password")
    public ResponseEntity<?> updateUserPassword(@RequestBody Map<String, String> payload, HttpServletRequest request) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "로그인이 필요합니다."));
        }

        // ⭐️ 요청 본문(JSON)에서 새 비밀번호 추출 (예: {"newPassword": "..."})
        String newPassword = payload.get("newPassword");
        if (newPassword == null || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "새 비밀번호를 입력해주세요."));
        }

        try {
            User loginUser = (User) authentication.getPrincipal(); // ⭐️ 현재 로그인 유저 정보 가져오기

            // ⭐️ 현재 로그인한 유저의 비밀번호 변경
            userService.updateUserPassword(loginUser.getId(), newPassword);

            // ⭐️ 비밀번호 변경 후 강제 로그아웃 처리
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            SecurityContextHolder.clearContext();

            return ResponseEntity.ok(Map.of("message", "비밀번호가 변경되었습니다. 다시 로그인해주세요."));
        } catch (Exception e) {
            System.err.println("비밀번호 변경 오류: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "비밀번호 변경 중 오류 발생"));
        }
    }

    // 유저 비밀번호 찾기 링크 전송 (메일 발송)
    @PostMapping("/auth/forgot-password")
    public ResponseEntity<String> requestPasswordReset(
            @Valid @RequestBody ForgotPasswordRequestDto requestDto
    ) {
        // 서비스 로직 호출 (이메일 발송)
        passwordResetService.sendPasswordResetLink(requestDto.getEmail());

        // 🚨 보안: 실제 이메일 존재 여부와 상관없이 항상 성공 응답을 보냅니다.
        return ResponseEntity.ok("비밀번호 재설정 요청이 접수되었습니다. 가입된 이메일일 경우, 메일이 발송됩니다.");
    }

    // 유저 비밀번호 업데이트 (메일 발송)
    @PostMapping("/auth/reset-password")
    public ResponseEntity<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequestDto requestDto
    ) {
        try {
            // 서비스 로직 호출 (토큰 검증 및 비밀번호 변경)
            passwordResetService.resetPassword(requestDto.getToken(), requestDto.getNewPassword());
            return ResponseEntity.ok("비밀번호가 성공적으로 재설정되었습니다.");
        } catch (IllegalArgumentException e) {
            // 서비스에서 발생시킨 예외 처리 (예: 유효하지 않은 토큰, 만료된 토큰)
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }


    // 북마크 사례 가져오기

    // 북마크한 사례 제거
    // @DeleteMapping("/users/bookmarks/{caseId}")
    // public ResponseEntity<?> removeBookmark() {

    //}
    // 검색 기록 가져오기
}