package com.example.demo.service;

import com.example.demo.document_and_entity.*;
import com.example.demo.dto.CaseDto;
import com.example.demo.dto.CaseSearchRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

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
    public Page<Case> getCasesByAdmin(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return caseRepository.findAll(pageable); // 페이지 정보를 그대로 반환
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

    // 모든 Case 문서를 찾는 서비스 메소드
//    public Page<CaseDto> findAllCases(CaseSearchRequestDto request) {
//
//        Query mongoQuery = new Query(); // 1. 몽고DB 쿼리 객체 생성
//        List<Criteria> criteriaList = new ArrayList<>(); // 2. 모든 조건을 담을 리스트
//
//        // 3. Pageable 객체 생성 (⭐️ 정렬(Sort) 로직 포함!)
//        Sort sort;
//        if ("severity".equals(request.getSort())) {
//            // 예: 심각도(severity) 필드로 내림차순 정렬 (DB 필드명 확인!)
//            sort = Sort.by(Sort.Direction.DESC, "severity");
//        } else if ("age".equals(request.getSort())) {
//            // 예: 나이(age) 필드로 오름차순 정렬 (DB 필드명 확인!)
//            sort = Sort.by(Sort.Direction.ASC, "age");
//        } else {
//            // 기본값: 게시일(pubDate) 필드로 내림차순 (최신순) - 필드명 'pubDate'로 가정
//            sort = Sort.by(Sort.Direction.DESC, "pubDate");
//        }
//        Pageable pageable = PageRequest.of(request.getPage(), request.getSize(), sort);
//
//        // 4. 검색어(query) 조건 추가
//        if (StringUtils.hasText(request.getQuery())) {
//            Pattern pattern = Pattern.compile(request.getQuery(), Pattern.CASE_INSENSITIVE);
//            // 'title', 'initialDiagnosis', 'finalDiagnosis' 중 하나라도 일치하면
//            // (⚠️ Case 엔티티/DB에 initialDiagnosis, finalDiagnosis 필드가 없다면 제거!)
//            criteriaList.add(new Criteria().orOperator(
//                    Criteria.where("title").regex(pattern),
//                    Criteria.where("initialDiagnosis").regex(pattern), // ⚠️ 필드 확인
//                    Criteria.where("finalDiagnosis").regex(pattern)  // ⚠️ 필드 확인
//            ));
//        }
//
//        // 5. ⭐️ 고급 필터(Filters) 조건 추가 (모두 AND 조건으로)
//        // (⚠️ Case 엔티티/DB에 해당 필드가 없다면 제거!)
//        if (StringUtils.hasText(request.getSpecialty())) {
//            criteriaList.add(Criteria.where("specialty").is(request.getSpecialty())); // ⚠️ 필드 확인
//        }
//        if (StringUtils.hasText(request.getSeverity())) {
//            criteriaList.add(Criteria.where("severity").is(request.getSeverity()));   // ⚠️ 필드 확인
//        }
//        if (StringUtils.hasText(request.getAgeGroup())) {
//            criteriaList.add(Criteria.where("ageGroup").is(request.getAgeGroup()));   // ⚠️ 필드 확인
//        }
//        if (StringUtils.hasText(request.getGender())) {
//            criteriaList.add(Criteria.where("gender").is(request.getGender()));     // ⚠️ 필드 확인
//        }
//        if (StringUtils.hasText(request.getDateRange())) {
//            // (날짜 범위 로직 추가 필요 - 예: 필드명 'pubDate', 값 "2024-01-01~2024-12-31")
//            // String[] dates = request.getDateRange().split("~");
//            // if (dates.length == 2) {
//            //    LocalDate startDate = LocalDate.parse(dates[0]);
//            //    LocalDate endDate = LocalDate.parse(dates[1]);
//            //    criteriaList.add(Criteria.where("pubDate").gte(startDate).lte(endDate)); // 타입 주의
//            // }
//        }
//
//        // 6. ⭐️ 모든 조건을 'AND'로 묶어서 쿼리에 적용
//        if (!criteriaList.isEmpty()) {
//            mongoQuery.addCriteria(new Criteria().andOperator(criteriaList.toArray(new Criteria[0])));
//        }
//
//        // 7. 쿼리 실행 (1: 카운트)
//        long total = mongoTemplate.count(mongoQuery, Case.class);
//
//        // 8. 쿼리 실행 (2: 실제 데이터)
//        mongoQuery.with(pageable); // 정렬 및 페이징 적용
//        List<Case> results = mongoTemplate.find(mongoQuery, Case.class);
//
//        // --- ⬇️ 북마크 정보 가져와서 DTO로 변환 ⬇️ ---
//
//        // 9. 현재 로그인 사용자 ID 가져오기
//        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
//        String currentUserId = null;
//        // ⭐️ 인증 상태가 유효할 때만 진행
//        if (authentication != null && authentication.isAuthenticated() && !"anonymousUser".equals(authentication.getName())) {
//
//            // 1. Authentication 객체에서 'Username' (사용자 이메일) 가져오기
//            String userEmail = authentication.getName(); // ⬅️ 가장 확실한 방법 (이메일)
//            System.out.println("### User Email (getName()): " + userEmail);
//
//            // 2. 이메일로 DB에서 User 엔티티를 다시 조회하여 ID를 가져옵니다.
//            User user = userRepository.findByEmail(userEmail).orElse(null); // ⭐️ 주입받은 UserRepository 사용
//
//            if (user != null) {
//                currentUserId = user.getId(); // ⭐️ DB ID 사용
//                System.out.println("### Current User ID (DB Lookup): " + currentUserId);
//            } else {
//                System.out.println("### ERROR: Could not find User in DB with email: " + userEmail);
//            }
//        } else {
//            // ⭐️ 로그인 안 된 경우 처리
//            System.out.println("### User is not authenticated or anonymous. Skipping bookmark lookup.");
//        }
//
//        // 10. 로그인 사용자의 북마크된 Case ID 목록(Set) 가져오기
//        Set<String> bookmarkedCaseIds = Collections.emptySet(); // 기본값: 비어있음
//        if (currentUserId != null) {
//            List<Bookmark> userBookmarks = bookmarkService.getBookmarks(currentUserId);
//            System.out.println("### User Bookmarks count for ID " + currentUserId + ": " + userBookmarks.size());
//            bookmarkedCaseIds = bookmarkService.changeSetBookmarks(userBookmarks); // Set<String> 반환
//            System.out.println("User " + currentUserId + " has " + bookmarkedCaseIds.size() + " bookmarks.");
//            System.out.println("### Bookmarked Case IDs Set: " + bookmarkedCaseIds);
//        } else {
//            System.out.println("### Skipping bookmark lookup because currentUserId is null.");
//        }
//
//        // 11. ⭐️ List<Case> -> List<CaseDto> 변환 (북마크 여부 설정)
//        Set<String> finalBookmarkedCaseIds = bookmarkedCaseIds; // effectively final
//        List<CaseDto> resultsDto = results.stream()
//                .map(caseEntity -> CaseDto.fromEntity(
//                        caseEntity,
//                        // 현재 사례의 ID가 북마크 목록 Set에 있는지 확인
//                        finalBookmarkedCaseIds.contains(caseEntity.getId())
//                ))
//                .collect(Collectors.toList());
//
//        // --- ⬆️ DTO 변환 완료 ⬆️ ---
//
//        System.out.println("검색 결과 DTO " + resultsDto.size() + "건 (Total: " + total + ")");
//
//        // 12. ✅ Page<CaseDto> 객체로 최종 반환
//        return new PageImpl<>(resultsDto, pageable, total);
//    }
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
        if (StringUtils.hasText(request.getSpecialty())) {
            criteriaList.add(Criteria.where("specialty").is(request.getSpecialty()));
        }
        if (StringUtils.hasText(request.getSeverity())) {
            criteriaList.add(Criteria.where("severity").is(request.getSeverity()));
        }
        if (StringUtils.hasText(request.getAgeGroup())) {
            criteriaList.add(Criteria.where("ageGroup").is(request.getAgeGroup()));
        }
        if (StringUtils.hasText(request.getGender())) {
            criteriaList.add(Criteria.where("gender").is(request.getGender()));
        }
        if (StringUtils.hasText(request.getDateRange())) {
            // 날짜 범위 로직 필요 시 구현
        }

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
            System.out.println("### User not authenticated or anonymous. Skipping bookmark lookup. (caseService)");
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
        Pageable pageable = PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "createdAt"));
        return caseRepository.findAll(pageable).getContent();
    }
}
