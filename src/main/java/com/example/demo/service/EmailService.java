package com.example.demo.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor // 생성자 자동 생성해줌
public class EmailService {

    private final JavaMailSender javaMailSender;

    // 🚨 실제 서비스에서는 application.yml 이나 별도 Config에서 주입받으세요.
    private final String FRONTEND_RESET_URL = "http://localhost:3000/auth/change-password";


    public void sendPasswordResetEmail(String toEmail, String token) {
        // 🚨 링크는 프론트엔드 URL이어야 합니다.
        String resetUrl = FRONTEND_RESET_URL + "?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("[의료오진사례 오해] 비밀번호 재설정 링크입니다.");
        message.setText("비밀번호를 재설정하려면 다음 링크를 클릭하세요: \n" + resetUrl +
                "\n\n이 링크는 1시간 동안 유효합니다.");

        javaMailSender.send(message);
    }
}
