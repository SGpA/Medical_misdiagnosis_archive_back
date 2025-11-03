package com.example.demo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate; // ⭐️ RestTemplate 임포트 추가
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.http.*; // ⭐️ HTTP 통신 관련 임포트 추가

@Service
public class ChatService {

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    // ⭐️ RestTemplate 주입을 위한 final 필드 및 생성자 추가 필요
    private final RestTemplate restTemplate;
    private static final String GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=";

    public ChatService(RestTemplate restTemplate) { // ⭐️ RestTemplate 주입
        this.restTemplate = restTemplate;
    }

    // ⭐️ [수정] 실제 Gemini API를 호출하여 답변을 가져오도록 로직 변경
    public String getAnswer(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) return "질문을 입력해 주세요.";

        String fullUrl = GEMINI_URL + geminiApiKey;

        // 1. 요청 헤더 설정
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // 2. 요청 본문 (Gemini API 형식에 맞춤)
        Map<String, Object> requestBody = Map.of(
                "contents", Collections.singletonList(
                        Map.of("parts", Collections.singletonList(
                                Map.of("text", prompt)
                        ))
                )
        );

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        try {
            // 3. API 호출
            ResponseEntity<Map> response = restTemplate.exchange(fullUrl, HttpMethod.POST, entity, Map.class);

            // 4. 응답 파싱 및 텍스트 추출 (로직이 복잡하므로 핵심 부분만 작성)
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                // JSON 응답에서 챗봇의 텍스트 응답을 안전하게 추출하는 로직 구현 필요
                Map<String, Object> body = response.getBody();
                List<Map<String, Object>> candidates = (List<Map<String, Object>>) body.get("candidates");
                if (candidates != null && !candidates.isEmpty()) {
                    Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
                    List<Map<String, String>> parts = (List<Map<String, String>>) content.get("parts");
                    return parts.get(0).get("text");
                }
            }
            return "AI 응답을 파싱하는 데 실패했습니다.";
        } catch (Exception e) {
            System.err.println("Gemini API 호출 실패: " + e.getMessage());
            return "죄송합니다. API 통신 중 오류가 발생했습니다. 키를 확인해 주세요.";
        }
    }
}