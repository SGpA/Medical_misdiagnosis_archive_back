package com.example.demo.service;

import com.example.demo.document_and_entity.User;
import com.example.demo.document_and_entity.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class UserService implements UserDetailsService {
    private final BCryptPasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final EmailService emailService;

    @Override // 👈 Override 확인!
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException { // 👈 시그니처 확인!
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("..."));
        return user; // 👈 User가 UserDetails를 구현했으므로 OK
    }


    // 생성자 통해 repository 초기화
    public UserService(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }
    
    // 유저 젇보 가져오기
    public User getLoginUser(HttpSession session) {
        User loginUser = (User) session.getAttribute("loginUser");

        if (loginUser == null) {
            throw new RuntimeException("로그인 필요"); // 필요하면 커스텀 예외로 바꿔도 됨
        }
        return loginUser;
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

    // 비밀번호 찾기 메일
    // 메일을 발송하는 sendNewPasswordByMail 구현
    @Transactional
    public void sendPasswordResetLink(String email) {
        // 1. 이메일로 사용자 찾기
        // 🚨 .orElse(null) 이나 .orElseThrow() 대신 .ifPresent() 사용!
        userRepository.findByEmail(email).ifPresent(user -> {

            // 2. 토큰 생성 및 만료 시간 설정 (예: 1시간)
            String token = UUID.randomUUID().toString();
            LocalDateTime expiryTime = LocalDateTime.now().plusHours(1);

            // 3. User 엔티티에 토큰과 만료 시간 저장
            user.setResetPasswordToken(token);
            user.setResetTokenExpiryTime(expiryTime);
            userRepository.save(user); // (JPA의 경우 @Transactional로 자동 더티 체킹될 수 있음)

            // 4. 이메일 발송
            emailService.sendPasswordResetEmail(user.getEmail(), token);
        });

        // 🚨 사용자가 존재하지 않더라도, 보안을 위해 아무 작업도 하지 않고 조용히 종료합니다.
        // (Controller는 항상 긍정 응답을 보냅니다)
    }

    /**
     * 2. 비밀번호 재설정 (reset-password)
     */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        // 1. 유효한 토큰으로 사용자 찾기
        User user = userRepository.findByResetPasswordToken(token)
                .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 토큰입니다."));

        // 2. 토큰 만료 시간 검증
        if (user.getResetTokenExpiryTime().isBefore(LocalDateTime.now())) {
            // 만료 시 토큰을 무효화하고 예외 발생
            user.setResetPasswordToken(null);
            user.setResetTokenExpiryTime(null);
            userRepository.save(user);
            throw new IllegalArgumentException("토큰이 만료되었습니다. 다시 요청해주세요.");
        }

        // 3. 새 비밀번호 해시 및 업데이트
        user.setPassword(passwordEncoder.encode(newPassword));

        // 4. 토큰 무효화 (필수! 일회용으로 사용)
        user.setResetPasswordToken(null);
        user.setResetTokenExpiryTime(null);

        userRepository.save(user);
    }
}
