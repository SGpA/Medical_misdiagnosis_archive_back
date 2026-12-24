package com.example.demo.dto;

import com.example.demo.document_and_entity.Case;
import com.example.demo.document_and_entity.Post;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

// 게시글 응답 (목록·상세 공용)
@Getter
@Setter
public class PostDto {
    private String id;
    private String title;
    private String content;      // 목록에서는 앞부분만 잘라서 전달
    private String authorId;
    private String authorName;
    private int commentCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<CaseSummary> cases; // 첨부 사례 요약 (삭제된 사례는 제외)

    // 첨부 사례 요약 (팝업·카드 표시용)
    @Getter
    @Setter
    public static class CaseSummary {
        private String id;
        private String title;
        private String description; // 초록 앞부분
        private String authors;
        private String pubDate;
        private String initialDiagnosis;
        private String correctDiagnosis;

        public static CaseSummary from(Case c, int descriptionLimit) {
            CaseSummary s = new CaseSummary();
            s.setId(c.getId());
            s.setTitle(c.getTitle());
            s.setDescription(truncate(c.getDescription(), descriptionLimit));
            s.setAuthors(c.getAuthors());
            s.setPubDate(c.getPubDate());
            s.setInitialDiagnosis(c.getInitialDiagnosis());
            s.setCorrectDiagnosis(c.getCorrectDiagnosis());
            return s;
        }
    }

    public static PostDto from(Post post, List<CaseSummary> cases, Integer contentLimit) {
        PostDto dto = new PostDto();
        dto.setId(post.getId());
        dto.setTitle(post.getTitle());
        dto.setContent(contentLimit == null ? post.getContent() : truncate(post.getContent(), contentLimit));
        dto.setAuthorId(post.getAuthorId());
        dto.setAuthorName(post.getAuthorName());
        dto.setCommentCount(post.getCommentCount());
        dto.setCreatedAt(post.getCreatedAt());
        dto.setUpdatedAt(post.getUpdatedAt());
        dto.setCases(cases);
        return dto;
    }

    static String truncate(String text, int limit) {
        if (text == null || text.length() <= limit) return text;
        return text.substring(0, limit) + "…";
    }
}
