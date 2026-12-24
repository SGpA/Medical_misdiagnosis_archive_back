package com.example.demo.controller;

import com.example.demo.document_and_entity.Comment;
import com.example.demo.document_and_entity.User;
import com.example.demo.dto.CommentRequestDto;
import com.example.demo.dto.PostDto;
import com.example.demo.dto.PostRequestDto;
import com.example.demo.service.PostService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

// 커뮤니티 게시판 API
// - 읽기(GET)는 누구나, 쓰기·수정·삭제는 로그인 필요 (SecurityConfig 참고)
// - @PathVariable / @RequestParam 에는 이름을 명시 ('-parameters' 플래그 없이 컴파일돼도 동작하도록)
@RestController
@RequestMapping("/api")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    // 글 목록
    @GetMapping("/posts")
    public Page<PostDto> getPosts(@RequestParam(name = "page", defaultValue = "0") int page,
                                  @RequestParam(name = "size", defaultValue = "20") int size) {
        return postService.getPosts(page, size);
    }

    // 글 상세
    @GetMapping("/posts/{postId}")
    public PostDto getPost(@PathVariable("postId") String postId) {
        return postService.getPost(postId);
    }

    // 글 작성
    @PostMapping("/posts")
    public ResponseEntity<PostDto> createPost(@Valid @RequestBody PostRequestDto request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.createPost(request, loginUser(authentication)));
    }

    // 글 수정
    @PutMapping("/posts/{postId}")
    public PostDto updatePost(@PathVariable("postId") String postId,
                              @Valid @RequestBody PostRequestDto request, Authentication authentication) {
        return postService.updatePost(postId, request, loginUser(authentication));
    }

    // 글 삭제
    @DeleteMapping("/posts/{postId}")
    public Map<String, String> deletePost(@PathVariable("postId") String postId, Authentication authentication) {
        postService.deletePost(postId, loginUser(authentication));
        return Map.of("message", "게시글이 삭제되었습니다.");
    }

    // 댓글 목록
    @GetMapping("/posts/{postId}/comments")
    public List<Comment> getComments(@PathVariable("postId") String postId) {
        return postService.getComments(postId);
    }

    // 댓글 작성
    @PostMapping("/posts/{postId}/comments")
    public ResponseEntity<Comment> addComment(@PathVariable("postId") String postId,
                                              @Valid @RequestBody CommentRequestDto request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.addComment(postId, request, loginUser(authentication)));
    }

    // 댓글 삭제
    @DeleteMapping("/comments/{commentId}")
    public Map<String, String> deleteComment(@PathVariable("commentId") String commentId, Authentication authentication) {
        postService.deleteComment(commentId, loginUser(authentication));
        return Map.of("message", "댓글이 삭제되었습니다.");
    }

    // 로그인 사용자 (로그인 시 세션에 User 엔티티가 principal 로 저장됨)
    private User loginUser(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof User user) {
            return user;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
    }

    // 오류를 프론트에서 그대로 보여줄 수 있게 { "message": "..." } 형태로 응답
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", String.valueOf(e.getReason())));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst().map(f -> f.getDefaultMessage()).orElse("입력값을 확인해 주세요.");
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }
}
