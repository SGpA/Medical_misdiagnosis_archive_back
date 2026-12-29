package com.example.demo.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

@Service
@RequiredArgsConstructor // 생성자 자동 생성해줌
public class EmailService {

    private final JavaMailSender javaMailSender;

    // 재설정 링크에 들어갈 프론트 주소 (기본 localhost:3000)
    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;


    public void sendPasswordResetEmail(String toEmail, String token) {
        String resetUrl = frontendUrl + "/auth/change-password?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("[의료오진사례 오해] 비밀번호 재설정 링크입니다.");
        message.setText("비밀번호를 재설정하려면 다음 링크를 클릭하세요: \n" + resetUrl +
                "\n\n이 링크는 1시간 동안 유효합니다.");

        javaMailSender.send(message);
    }
}
