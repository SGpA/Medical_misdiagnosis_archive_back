package com.example.demo.service;

import com.example.demo.document_and_entity.*;
import com.example.demo.dto.CaseDto;
import com.example.demo.dto.CaseSearchRequestDto;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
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

    // API 키 통해서 오진 사례 업데이트하는 기능
    // (NIHApiService 내부에서 배치 단위로 saveAll 하므로 여기서 다시 저장하지 않음)
    public int updateCasesFromApi() {
        List<Case> apiCases = nihApiService.fetchMisdiagnosisCases();
        return apiCases.size();
    }

    // 진행 중인 가져오기 작업 중지 요청
    public boolean cancelCaseImport() {
        return nihApiService.requestCancel();
    }

    // 사례 가져오기 (Pubmed -> DB)
    public List<Case> getAllCases() {
        return caseRepository.findAll();
    }

    // 사례 가져오기 (DB -> 프론트)
    public Page<Case> getCasesByAdmin(Pageable pageable) {
        return caseRepository.findAll(pageable);
    }


    // ✅ [삭제] searchCases(String, Pageable) - 어디서도 호출되지 않던 옛 검색 메서드 제거 (실제 검색은 findAllCases 사용)

    // 검색 필터 - 태그
    public List<String> findUniqueTags() {

        List<Case> allCases = caseRepository.findAll();

        // 2. ⭐️ Java Stream을 사용하여 tags 배열에서 모든 고유 값만 추출합니다.
        List<String> uniqueTags = allCases.stream()
                // 각 Case의 tags 배열을 Stream으로 해체합니다 (flatMap)
                .flatMap(c -> {
                    // tags 필드가 null인 경우를 대비하여 안전 장치 추가
                    List<String> tags = c.getTags();
                    return (tags != null ? tags.stream() : java.util.stream.Stream.empty());
                })
                // 빈 문자열이거나 null인 값은 제외합니다.
                .filter(StringUtils::hasText)
                // 중복된 값을 제거합니다.
                .distinct()
                .collect(Collectors.toList());

        System.out.println("✅ Java Stream으로 고유 태그 " + uniqueTags.size() + "개 추출 완료.");

        return uniqueTags;
    }

    // 전체 사례 검색
    public Page<CaseDto> findAllCases(CaseSearchRequestDto request) {

        Query mongoQuery = new Query();
        List<Criteria> criteriaList = new ArrayList<>();
        List<String> selectedTags = request.getTagFilters();

        if (!selectedTags.isEmpty()) {
            // ⭐️ $all 연산자 사용: tags 배열 필드가 selectedTags의 모든 값을 포함해야 함
            criteriaList.add(Criteria.where("tags").all(selectedTags));

            // 💡 주석: 만약 OR 검색(하나라도 포함)이 필요하다면 $in을 사용합니다.
            // criteriaList.add(Criteria.where("tags").in(selectedTags));
        }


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
            // ✅ [수정] 검색어를 정규식이 아닌 "글자 그대로" 검색하도록 Pattern.quote 로 감쌈
            //    기존: "(" 나 "c++" 처럼 정규식 특수문자가 들어간 검색어는 PatternSyntaxException → 500 오류
            Pattern pattern = Pattern.compile(Pattern.quote(request.getQuery().trim()), Pattern.CASE_INSENSITIVE);
            criteriaList.add(new Criteria().orOperator(
                    Criteria.where("title").regex(pattern),
                    // ✅ [수정] 초록(description) 검색 추가
                    //    질병명이 제목에는 없고 초록에만 나오는 논문이 많아서 기존에는 관련 사례를 많이 놓쳤음
                    //    (실제 DB 기준 예: stroke 6건 → 14건, tuberculosis 20건 → 31건)
                    Criteria.where("description").regex(pattern),
                    Criteria.where("initialDiagnosis").regex(pattern),
                    Criteria.where("correctDiagnosis").regex(pattern),
                    // ✅ [수정] 중복으로 들어가 있던 title 조건 제거
                    Criteria.where("tags").regex(pattern),
                    Criteria.where("authors").regex(pattern)
            ));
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
        existingCase.setInitialDiagnosis(updatedCase.getInitialDiagnosis());
        existingCase.setCorrectDiagnosis(updatedCase.getCorrectDiagnosis());
        Case savedCase = caseRepository.save(existingCase);

        // 확인용 코드
        System.out.println("CASE MODIFIED: ID " + savedCase.getId() + " by ADMIN: " + adminEmail);

        return savedCase; 
    }
}
