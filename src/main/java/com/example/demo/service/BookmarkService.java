package com.example.demo.service;

import com.example.demo.document_and_entity.Bookmark;
import com.example.demo.document_and_entity.BookmarkRepository;
import com.example.demo.document_and_entity.Case;
import com.example.demo.document_and_entity.CaseRepository;
import org.springframework.stereotype.Service;

import java.util.List;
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
        if (bookmarkRepository.findByUserId(userId).stream()
                .noneMatch(b -> b.getCaseId().equals(caseId))) {
            Bookmark bookmark = new Bookmark();
            bookmark.setUserId(userId);
            bookmark.setCaseId(caseId);
            bookmarkRepository.save(bookmark);
        }
    }

    // 북마크 조회
    public List<Bookmark> getBookmarks(String userId) {
        return bookmarkRepository.findByUserId(userId);
    }

    // 북마크 조회할 때 list -> set 전환
    public Set<String> changeSetBookmarks(List<Bookmark> bookmarks) {
        return bookmarks.stream().map(Bookmark::getCaseId).collect(Collectors.toSet());
    }

    // 북마크된 사례만 조회할 수 있게
    public List<Case> viewCases(Set<String> caseIds) {
        return caseRepository.findAllById(caseIds);
    }
}
