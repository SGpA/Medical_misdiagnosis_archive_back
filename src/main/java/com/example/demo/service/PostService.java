package com.example.demo.service;

import com.example.demo.document_and_entity.*;
import com.example.demo.dto.CommentRequestDto;
import com.example.demo.dto.PostDto;
import com.example.demo.dto.PostRequestDto;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

// 커뮤니티 게시판 (게시글 + 댓글)
@Service
public class PostService {

    private static final int MAX_CASES = 3;
    private static final int LIST_CONTENT_LIMIT = 150;      // 목록에 보여줄 본문 길이
    private static final int CASE_DESCRIPTION_LIMIT = 300;  // 첨부 사례 팝업에 보여줄 초록 길이

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final CaseRepository caseRepository;
    private final MongoTemplate mongoTemplate;

    public PostService(PostRepository postRepository, CommentRepository commentRepository,
                       CaseRepository caseRepository, MongoTemplate mongoTemplate) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.caseRepository = caseRepository;
        this.mongoTemplate = mongoTemplate;
    }

    // ===== 게시글 =====

    // 글 목록 (최신순, 페이지네이션)
    public Page<PostDto> getPosts(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Post> posts = postRepository.findAll(pageable);

        // 이 페이지 글들에 첨부된 사례를 한 번에 조회 (글마다 따로 조회하지 않도록)
        Set<String> allCaseIds = posts.getContent().stream()
                .flatMap(p -> p.getCaseIds().stream())
                .collect(Collectors.toSet());
        Map<String, Case> caseMap = findCases(allCaseIds);

        return posts.map(p -> PostDto.from(p, summaries(p.getCaseIds(), caseMap), LIST_CONTENT_LIMIT));
    }

    // 글 상세
    public PostDto getPost(String postId) {
        Post post = findPost(postId);
        return PostDto.from(post, summaries(post.getCaseIds(), findCases(post.getCaseIds())), null);
    }

    // 글 작성
    public PostDto createPost(PostRequestDto request, User user) {
        Post post = new Post();
        post.setTitle(request.getTitle().trim());
        post.setContent(request.getContent().trim());
        post.setCaseIds(validateCaseIds(request.getCaseIds()));
        post.setAuthorId(user.getId());
        post.setAuthorName(user.getName());
        post.setCreatedAt(LocalDateTime.now());
        post.setUpdatedAt(post.getCreatedAt());
        Post saved = postRepository.save(post);
        return getPost(saved.getId());
    }

    // 글 수정 (작성자 본인만)
    public PostDto updatePost(String postId, PostRequestDto request, User user) {
        Post post = findPost(postId);
        if (!post.getAuthorId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 작성한 글만 수정할 수 있습니다.");
        }
        post.setTitle(request.getTitle().trim());
        post.setContent(request.getContent().trim());
        post.setCaseIds(validateCaseIds(request.getCaseIds()));
        post.setUpdatedAt(LocalDateTime.now());
        postRepository.save(post);
        return getPost(postId);
    }

    // 글 삭제 (작성자 본인 또는 관리자) - 댓글도 함께 삭제
    public void deletePost(String postId, User user) {
        Post post = findPost(postId);
        if (!post.getAuthorId().equals(user.getId()) && !isAdmin(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 작성한 글만 삭제할 수 있습니다.");
        }
        commentRepository.deleteByPostId(postId);
        postRepository.deleteById(postId);
    }

    // ===== 댓글 =====

    // 댓글 목록 (오래된 순)
    public List<Comment> getComments(String postId) {
        findPost(postId); // 없는 글이면 404
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId);
    }

    // 댓글 작성
    public Comment addComment(String postId, CommentRequestDto request, User user) {
        findPost(postId);
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setAuthorId(user.getId());
        comment.setAuthorName(user.getName());
        comment.setContent(request.getContent().trim());
        comment.setCreatedAt(LocalDateTime.now());
        Comment saved = commentRepository.save(comment);
        changeCommentCount(postId, 1);
        return saved;
    }

    // 댓글 삭제 (작성자 본인 또는 관리자)
    public void deleteComment(String commentId, User user) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."));
        if (!comment.getAuthorId().equals(user.getId()) && !isAdmin(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 작성한 댓글만 삭제할 수 있습니다.");
        }
        commentRepository.deleteById(commentId);
        changeCommentCount(comment.getPostId(), -1);
    }

    // ===== 내부 도우미 =====

    private Post findPost(String postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다."));
    }

    private boolean isAdmin(User user) {
        return "ADMIN".equals(user.getRole());
    }

    // 첨부 사례 검증: 중복 제거, 최대 3개, 실제로 존재하는 사례인지 확인
    private List<String> validateCaseIds(List<String> caseIds) {
        if (caseIds == null) return new ArrayList<>();
        List<String> distinct = caseIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (distinct.size() > MAX_CASES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "사례는 최대 " + MAX_CASES + "개까지 첨부할 수 있습니다.");
        }
        Map<String, Case> found = findCases(distinct);
        if (found.size() != distinct.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "존재하지 않는 사례가 포함되어 있습니다.");
        }
        return distinct;
    }

    private Map<String, Case> findCases(Collection<String> caseIds) {
        if (caseIds == null || caseIds.isEmpty()) return Map.of();
        return caseRepository.findAllById(caseIds).stream()
                .collect(Collectors.toMap(Case::getId, Function.identity()));
    }

    // 첨부 순서를 유지하면서 요약으로 변환 (그 사이 삭제된 사례는 건너뜀)
    private List<PostDto.CaseSummary> summaries(List<String> caseIds, Map<String, Case> caseMap) {
        return caseIds.stream()
                .map(caseMap::get)
                .filter(Objects::nonNull)
                .map(c -> PostDto.CaseSummary.from(c, CASE_DESCRIPTION_LIMIT))
                .collect(Collectors.toList());
    }

    // 댓글 수 증감 (동시에 여러 명이 댓글을 달아도 값이 꼬이지 않도록 DB 에서 원자적으로 증감)
    private void changeCommentCount(String postId, int delta) {
        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(postId)),
                new Update().inc("commentCount", delta),
                Post.class);
    }
}
