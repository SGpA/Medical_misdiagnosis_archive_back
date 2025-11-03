package com.example.demo.service;

import com.example.demo.document_and_entity.*;
import com.example.demo.dto.CaseDto;
import com.example.demo.dto.CaseSearchRequestDto;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CaseService {

    private final MongoTemplate mongoTemplate;
    private final CaseRepository caseRepository;
    private final UserRepository userRepository;
    private final NIHApiService nihApiService;
    private final BookmarkService bookmarkService;

//    public CaseService(MongoTemplate mongoTemplate, CaseRepository caseRepository, NIHApiService nihApiService, BookmarkService bookmarkService) {
//        this.mongoTemplate = mongoTemplate;
//        this.caseRepository = caseRepository;
//        this.nihApiService = nihApiService;
//        this.bookmarkService = bookmarkService;
//    }

    // API 키 통해서 오진 사례 업데이트하는 기능
    public void updateCasesFromApi() {
        List<Case> apiCases = nihApiService.fetchMisdiagnosisCases();

        for (Case apiCase : apiCases) {
            caseRepository.save(apiCase);
        }
    }

    // 사례 가져오기 (Pubmed -> DB)
    public List<Case> getAllCases() {
        return caseRepository.findAll();
    }

    // 사례 가져오기 (DB -> 프론트)
    public Page<Case> getCasesByAdmin(Pageable pageable) {
        return caseRepository.findAll(pageable);
    }


    // 사례 가져오기 (검색창)
    public Page<Case> searchCases(String query, Pageable pageable) {

        // 검색어 없는 경우
        if (query == null || query.trim().isEmpty()) {
            System.out.println("검색어 없음 - 전체 목록 페이징 반환");
            return caseRepository.findAll(pageable);
        }

        // 2. 검색어가 있는 경우
        System.out.println("검색어 있음: " + query);
        Query mongoQuery = new Query();

        // 혹은 특수문자 이스케이프 없이 사용
        Pattern pattern = Pattern.compile(query, Pattern.CASE_INSENSITIVE);

        mongoQuery.addCriteria(new Criteria().orOperator(
                Criteria.where("title").regex(pattern),
                Criteria.where("initialDiagnosis").regex(pattern),
                Criteria.where("finalDiagnosis").regex(pattern)
        ));

        // 3. Paging을 적용하기 *전*에 전체 카운트부터 계산합니다.
        long total = mongoTemplate.count(mongoQuery, Case.class);

        // 4. 카운트 계산 후, 실제 데이터를 가져오기 위해 Paging 정보를 쿼리에 추가합니다.
        mongoQuery.with(pageable);
        List<Case> results = mongoTemplate.find(mongoQuery, Case.class);

        System.out.println("검색 결과 " + results.size() + "건, 전체 " + total + "건");

        return new PageImpl<>(results, pageable, total);
    }
    
    
    // 전체 사례 검색
    public Page<CaseDto> findAllCases(CaseSearchRequestDto request) {

        Query mongoQuery = new Query();
        List<Criteria> criteriaList = new ArrayList<>();

        // 1. 정렬(Sort) 및 페이징 설정
        Sort sort;
        switch (request.getSort()) {
            case "severity":
                sort = Sort.by(Sort.Direction.DESC, "severity");
                break;
            case "age":
                sort = Sort.by(Sort.Direction.ASC, "age");
                break;
            default:
                sort = Sort.by(Sort.Direction.DESC, "pubDate");
        }
        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), sort);

        // 2. 검색어(query) 조건 추가
        if (StringUtils.hasText(request.getQuery())) {
            Pattern pattern = Pattern.compile(request.getQuery(), Pattern.CASE_INSENSITIVE);
            criteriaList.add(new Criteria().orOperator(
                    Criteria.where("title").regex(pattern),
                    Criteria.where("initialDiagnosis").regex(pattern),
                    Criteria.where("finalDiagnosis").regex(pattern)
            ));
        }

        // 3. 고급 필터 조건 추가
//        if (StringUtils.hasText(request.getSpecialty())) {
//            criteriaList.add(Criteria.where("specialty").is(request.getSpecialty()));
//        }
//        if (StringUtils.hasText(request.getSeverity())) {
//            criteriaList.add(Criteria.where("severity").is(request.getSeverity()));
//        }
//        if (StringUtils.hasText(request.getAgeGroup())) {
//            criteriaList.add(Criteria.where("ageGroup").is(request.getAgeGroup()));
//        }
//        if (StringUtils.hasText(request.getGender())) {
//            criteriaList.add(Criteria.where("gender").is(request.getGender()));
//        }
//        if (StringUtils.hasText(request.getDateRange())) {
//            // 날짜 범위 로직 필요 시 구현
//        }

        // 4. 모든 조건 AND 적용
        if (!criteriaList.isEmpty()) {
            mongoQuery.addCriteria(new Criteria().andOperator(criteriaList.toArray(new Criteria[0])));
        }

        // 5. 카운트 계산
        long total = mongoTemplate.count(mongoQuery, Case.class);

        // 6. 페이징 및 정렬 적용
        mongoQuery.with(pageable);
        List<Case> results = mongoTemplate.find(mongoQuery, Case.class);

        // 7. 로그인 사용자 ID 가져오기
        String currentUserId = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
            String userEmail = auth.getName();
            User user = userRepository.findByEmail(userEmail).orElse(null);
            if (user != null) {
                currentUserId = user.getId();
            } else {
                System.out.println("### ERROR: Cannot find user with email: " + userEmail);
            }
        } else {
            System.out.println("### User not authenticated or anonymous. Skipping bookmark lookup. (caseService - findallcases)");
        }

        // 8. 북마크 조회
        Set<String> bookmarkedCaseIds = Collections.emptySet();
        if (currentUserId != null) {
            List<Bookmark> userBookmarks = bookmarkService.getBookmarks(currentUserId);
            bookmarkedCaseIds = bookmarkService.changeSetBookmarks(userBookmarks);
        }

        // 9. DTO 변환 (북마크 여부 반영)
        Set<String> finalBookmarkedCaseIds = bookmarkedCaseIds;
        List<CaseDto> resultsDto = results.stream()
                .map(caseEntity -> CaseDto.fromEntity(caseEntity,
                        finalBookmarkedCaseIds.contains(caseEntity.getId())))
                .collect(Collectors.toList());

        return new PageImpl<>(resultsDto, pageable, total);
    }


    // 메인 화면 예시 사례
    public List<Case> getLatestCases() {
        Pageable pageable = PageRequest.of(0, 4, Sort.by(Sort.Direction.DESC, "createdAt"));
        return caseRepository.findAll(pageable).getContent();
    }

    // 상세 사례 페이지
    public CaseDto getCaseDetailById(String id) {

        Case caseEntity = caseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("사례를 찾을 수 없습니다: " + id));

        // 3. 북마크 상태 초기화
        boolean isBookmarked = false;

        // 4. 인증 상태 확인 및 북마크 여부 계산 (로그인된 경우에만 수행)
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated() && !"anonymousUser".equals(authentication.getName())) {
            String userEmail = authentication.getName();
            User user = userRepository.findByEmail(userEmail).orElse(null);

            if (user != null) {
                String currentUserId = user.getId();

                Set<String> bookmarkedCaseIds = bookmarkService.changeSetBookmarks(
                        bookmarkService.getBookmarks(currentUserId)
                );
                isBookmarked = bookmarkedCaseIds.contains(caseEntity.getId());
            }
        }
        return CaseDto.fromEntity(caseEntity, isBookmarked);
    }

    @Transactional // ⬅️ 삭제 작업은 트랜잭션으로 보호
    public void deleteCase(String caseId) {
        if (!caseRepository.existsById(caseId)) {
            throw new RuntimeException("삭제하려는 사례 ID " + caseId + "를 찾을 수 없습니다.");
        }
        caseRepository.deleteById(caseId);

        System.out.println("CASE DELETED: " + caseId);
    }
    
    // 사례 수정
    @Transactional
    public Case updateCase(String caseId, Case updatedCase, String adminEmail) {

        Case existingCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new RuntimeException("수정하려는 사례 ID를 찾을 수 없습니다: " + caseId));

        existingCase.setTitle(updatedCase.getTitle());
        existingCase.setDescription(updatedCase.getDescription());
        existingCase.setTags(updatedCase.getTags());
        existingCase.setSummary(updatedCase.getSummary());
        Case savedCase = caseRepository.save(existingCase);

        // 확인용 코드
        System.out.println("CASE MODIFIED: ID " + savedCase.getId() + " by ADMIN: " + adminEmail);

        return savedCase; 
    }
}
