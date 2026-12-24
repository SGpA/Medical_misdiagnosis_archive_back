package com.example.demo.service;

import com.example.demo.document_and_entity.User;
import com.example.demo.document_and_entity.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    /**
     * 1. 비밀번호 재설정 링크 발송 (forgot-password)
     */
    @Transactional
    public void sendPasswordResetLink(String email) {
        // 이메일로 사용자 찾기
        userRepository.findByEmail(email).ifPresent(user -> {

            // 토큰 생성 및 만료 시간 설정
            String token = UUID.randomUUID().toString();
            LocalDateTime expiryTime = LocalDateTime.now().plusHours(1);

            // User 엔티티에 토큰과 만료 시간 저장
            user.setResetPasswordToken(token);
            user.setResetTokenExpiryTime(expiryTime);
            userRepository.save(user); // (JPA의 경우 @Transactional로 자동 더티 체킹될 수 있음)

            // 이메일 발송
            emailService.sendPasswordResetEmail(user.getEmail(), token);
        });
    }

    /**
     * 2. 비밀번호 재설정 (reset-password)
     */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        // 유효한 토큰으로 사용자 찾기
        User user = userRepository.findByResetPasswordToken(token)
                .orElseThrow(() -> new IllegalArgumentException("유효하지 않은 토큰입니다."));

        // 토큰 만료 시간 검증
        if (user.getResetTokenExpiryTime().isBefore(LocalDateTime.now())) {
            // 만료 시 토큰을 무효화하고 예외 발생
            user.setResetPasswordToken(null);
            user.setResetTokenExpiryTime(null);
            userRepository.save(user);
            throw new IllegalArgumentException("토큰이 만료되었습니다. 다시 요청해주세요.");
        }

        // 새 비밀번호 해시 및 업데이트
        user.setPassword(passwordEncoder.encode(newPassword));

        // 토큰 무효화
        user.setResetPasswordToken(null);
        user.setResetTokenExpiryTime(null);

        userRepository.save(user);
    }
}
