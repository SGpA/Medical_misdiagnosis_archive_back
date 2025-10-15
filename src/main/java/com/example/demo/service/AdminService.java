package com.example.demo.service;

import com.example.demo.document_and_entity.BookmarkRepository;
import com.example.demo.document_and_entity.User;
import com.example.demo.document_and_entity.UserRepository;
import com.mongodb.lang.NonNull;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.util.List;

// Service Layer 패턴 사용해
// AdminController 에서의 불필요한 코드 재사용 줄이기
// Repository 전담
@Service
public class AdminService {

    private final UserRepository userRepository;
    private final CaseService caseService;
    private final BookmarkRepository bookmarkRepository;

    // 생성자 통해 repository 초기화
    public AdminService(UserRepository userRepository, CaseService caseService, BookmarkRepository bookmarkRepository) {
        this.userRepository = userRepository;
        this.caseService = caseService;
        this.bookmarkRepository = bookmarkRepository;
    }

    // 어드민 권한 체크 기능
    public boolean checkAdmin(HttpSession session) {
        User loginUser = (User) session.getAttribute("loginUser");
        return loginUser != null && loginUser.getRole().equals("ADMIN");
    }

    // 사례 업데이트 기능
    public void updateCases() {
        caseService.updateCasesFromApi();
    }

    // 유저 목록 가져오기 기능
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // 유저 삭제하기 기능
    public void deleteUser(@NonNull String userId) {
        bookmarkRepository.deleteById(userId);
        userRepository.deleteById(userId);
    }

    // 직업별 유저 찾기 기능
    public List<User> findByRole(String role) {
        return userRepository.findByRole(role);
    }

    // 유저 권한 변경
    //public void updateUserRole(String userId, String role) {
    //    userRepository.changeRole(role);
   // }
}
