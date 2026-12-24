package com.example.demo.service;

import com.example.demo.document_and_entity.Bookmark;
import com.example.demo.document_and_entity.BookmarkRepository;
import com.example.demo.document_and_entity.Case;
import com.example.demo.document_and_entity.CaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class BookmarkService {

    private final CaseRepository caseRepository;
    private final BookmarkRepository bookmarkRepository;

    public BookmarkService(BookmarkRepository bookmarkRepository, CaseRepository caseRepository) {
        this.bookmarkRepository = bookmarkRepository;
        this.caseRepository = caseRepository;
    }

    // 북마크(찜하기 기능) 추가
    public void addBookmark(String userId, String caseId) {
        // 중복 방지
        // ✅ [수정] 기존: 사용자의 북마크 전체를 불러와 b.getCaseId().equals(caseId) 로 비교
        //    → caseId 가 null 인 문서가 하나라도 있으면 NullPointerException, 북마크가 많을수록 느림.
        //    BookmarkRepository 에 이미 있는 existsByUserIdAndCaseId 로 DB 에서 바로 확인하도록 변경.
        if (!bookmarkRepository.existsByUserIdAndCaseId(userId, caseId)) {
            Bookmark bookmark = new Bookmark();
            bookmark.setUserId(userId);
            bookmark.setCaseId(caseId);
            bookmarkRepository.save(bookmark);
        }
    }

    @Transactional // 삭제 작업이므로 트랜잭션 처리
    public void removeBookmark(String userId, String caseId) {
        long deletedCount = bookmarkRepository.deleteByUserIdAndCaseId(userId, caseId);
        if (deletedCount == 0) {
            // 삭제할 북마크가 없었던 경우 (선택적 로깅 또는 예외 처리)
            System.out.println("삭제할 북마크를 찾지 못했습니다. User ID: " + userId + ", Case ID: " + caseId);
            // throw new BookmarkNotFoundException("삭제할 북마크 없음"); // 필요시 예외 발생
        } else {
            System.out.println("북마크 삭제 완료. User ID: " + userId + ", Case ID: " + caseId);
        }
    }

    // 북마크 조회
    public List<Bookmark> getBookmarks(String userId) {
        return bookmarkRepository.findByUserId(userId);
    }

    // 북마크 조회할 때 list -> set 전환
    public Set<String> changeSetBookmarks(List<Bookmark> bookmarks) {
        // ✅ [수정] caseId 가 null 인 북마크는 제외 (null 이 Set 에 섞이지 않도록)
        return bookmarks.stream().map(Bookmark::getCaseId).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    // 북마크된 사례만 조회할 수 있게
    public List<Case> viewCases(Set<String> caseIds) {
        return caseRepository.findAllById(caseIds);
    }
}
