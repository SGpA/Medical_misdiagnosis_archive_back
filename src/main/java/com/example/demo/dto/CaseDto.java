package com.example.demo.dto;

import com.example.demo.document_and_entity.Case;
import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class CaseDto {

    // --- Case 엔티티 필드 (API 응답 기반) ---
    private String id;
    private String pmid;
    private String title;
    private String description;
    private String authors;
    private String pubDate;
    private String link;
    private List<String> tags;
    private boolean bookmarked;
    private String summary;
    private String initialDiagnosis;
    private String correctDiagnosis;

    public static CaseDto fromEntity(Case entity, boolean isBookmarked) {
        CaseDto dto = new CaseDto();

        dto.setId(entity.getId());
        dto.setPmid(entity.getPmid());
        dto.setTitle(entity.getTitle());
        dto.setDescription(entity.getDescription());
        dto.setAuthors(entity.getAuthors());
        dto.setPubDate(entity.getPubDate());
        dto.setTags(entity.getTags());
        dto.setLink(entity.getLink());
        dto.setSummary(entity.getSummary());
        dto.setInitialDiagnosis(entity.getInitialDiagnosis());
        dto.setCorrectDiagnosis(entity.getCorrectDiagnosis());

        dto.setBookmarked(isBookmarked);

        return dto;
    }
}