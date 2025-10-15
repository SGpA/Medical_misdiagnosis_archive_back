package com.example.demo.service;

import com.example.demo.document_and_entity.User;
import com.example.demo.document_and_entity.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserService {
    private final BCryptPasswordEncoder passwordEncoder;
    private final UserRepository userRepository;

    // 생성자 통해 repository 초기화
    public UserService(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // 유저 회원 가입 기능 (어드민은 가입해놓고, DB에서 직접 수정함)
    public void userRegister(User userData) {
        User newUser = new User();
        newUser.setName(userData.getName());
        newUser.setEmail(userData.getEmail());
        newUser.setSpecialty(userData.getSpecialty());
        newUser.setInstitution(userData.getInstitution());
        newUser.setPassword(passwordEncoder.encode(userData.getPassword()));
        newUser.setRole("USER");
        newUser.setCreatedAt(LocalDateTime.now());
        userRepository.save(newUser); // 4. DB에 저장합니다
    }

    // 가입되어있는 유저인지 확인 (유저 객체 반환)
    public User checkUser(String email, String password) {
        User user = userRepository.findByEmail(email).orElse(null);

        if(user != null && passwordEncoder.matches(password, user.getPassword())) {
            return user;
        }
        else {
            return null;
        }
    }

    // 유저 정보 업데이트
    public void updateUserProfile(User userData, User loginUser) {
        User existUser = userRepository.findById(loginUser.getId()).
                orElseThrow();

        existUser.setName(userData.getName());
        existUser.setEmail(userData.getEmail());
        existUser.setSpecialty(userData.getSpecialty());
        existUser.setInstitution(userData.getInstitution());
        existUser.setRole("USER");
        existUser.setUpdatedAt(LocalDateTime.now());
        userRepository.save(existUser);
    }
    
    // 유저 계정 삭제
    public void deleteUser(User exitUser) {
        userRepository.deleteById(exitUser.getId());
    }

    // 유저 비밀번호 변경
    public void updateUserPassword(String userId, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));

        // 보통 비밀번호는 그대로 저장하지 않고 BCrypt 같은 걸로 암호화해야 합니다.
        String encodedPassword = passwordEncoder.encode(newPassword);
        user.setPassword(encodedPassword);

        userRepository.save(user);
    }

    // 북마크에 사례 추가
   // public void addBookmark()


    // [서비스 패턴] 적용해야할 목록

    // 유저 로그인 기능
    // 유저 로그아웃 기능
}
