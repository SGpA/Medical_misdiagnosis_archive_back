package com.example.demo.dto; // ⬅️ 본인 dto 패키지 경로

import com.example.demo.document_and_entity.Case; // ⬅️ Case 엔티티 경로
import lombok.Getter;
import lombok.Setter;
// ⭐️ Case 엔티티 필드 타입에 따라 필요한 import 추가 (예: LocalDateTime)
import java.time.LocalDateTime;

@Getter
@Setter
public class CaseDto {

    // --- Case 엔티티 필드 (API 응답 기반) ---
    private String id;
    private String pmid;
    private String title;
    private String summary; // (API 응답엔 null이었지만 포함)
    private String doi;     // (API 응답엔 null이었지만 포함)
    private String publicationDate; // (API 응답엔 null이었지만 포함)
    private String category;  // (API 응답엔 null이었지만 포함)
    private String description;
    private String authors;
    private String pubDate;
    private String link;

    // --- 추가 필드 (Case 엔티티에 있다고 가정) ---
    // ⚠️ 만약 Case 엔티티에 없다면 이 필드들과 아래 fromEntity()의 관련 코드 제거!
    private String specialty;
    private String severity;
    private String ageGroup;
    private String gender;
    // private LocalDateTime createdAt; // 예시: 날짜 타입 필드

    // --- ⭐️ 북마크 여부 필드 ---
    private boolean bookmarked;

    /**
     * Case 엔티티 객체와 북마크 여부를 받아서 CaseDto 객체로 변환하는 정적 메서드
     * @param entity 원본 Case 엔티티
     * @param isBookmarked 현재 사용자의 북마크 여부
     * @return 변환된 CaseDto 객체
     */
    public static CaseDto fromEntity(Case entity, boolean isBookmarked) {
        CaseDto dto = new CaseDto();

        // 엔티티 필드 값 복사
        dto.setId(entity.getId());
        dto.setPmid(entity.getPmid());
        dto.setTitle(entity.getTitle());
        dto.setSummary(entity.getSummary());
        dto.setDoi(entity.getDoi());
//        dto.setPublicationDate(entity.getPublicationDate());
        dto.setCategory(entity.getCategory());
        dto.setDescription(entity.getDescription());
        dto.setAuthors(entity.getAuthors());
        dto.setPubDate(entity.getPubDate());
        dto.setLink(entity.getLink());

        // ⚠️ Case 엔티티에 해당 getter가 없다면 오류 발생! 제거하거나 수정 필요
//        dto.setSpecialty(entity.getSpecialty());
//        dto.setSeverity(entity.getSeverity());
//        dto.setAgeGroup(entity.getAgeGroup());
//        dto.setGender(entity.getGender());
        // dto.setCreatedAt(entity.getCreatedAt()); // 예시

        // 북마크 여부 설정
        dto.setBookmarked(isBookmarked);

        return dto;
    }
}