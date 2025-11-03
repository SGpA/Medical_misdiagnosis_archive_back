// src/main/java/com/example/demo/controller/ChatController.java
package com.example.demo.controller;

import com.example.demo.dto.ChatRequestDto;
import com.example.demo.dto.ChatResponseDto;
import com.example.demo.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/chat")
    public ResponseEntity<ChatResponseDto> getChatResponse(@RequestBody ChatRequestDto request) {
        try {
            String answer = chatService.getAnswer(request.getPrompt());

            ChatResponseDto response = new ChatResponseDto(); // ⭐️ 응답 DTO 이름 수정
            response.setResponse(answer);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("챗봇 처리 오류: " + e.getMessage());
            ChatResponseDto response = new ChatResponseDto(); // ⭐️ 응답 DTO 이름 수정
            response.setResponse("죄송합니다. 챗봇 서비스 연결에 문제가 발생했습니다.");
            return ResponseEntity.internalServerError().body(response);
        }
    }
}