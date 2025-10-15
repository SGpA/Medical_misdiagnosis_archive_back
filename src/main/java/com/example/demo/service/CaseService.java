package com.example.demo.service;

import com.example.demo.document_and_entity.Case;
import com.example.demo.document_and_entity.CaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CaseService {

    private final CaseRepository caseRepository;
    private final NIHApiService nihApiService;

    public CaseService(CaseRepository caseRepository, NIHApiService nihApiService) {
        this.caseRepository = caseRepository;
        this.nihApiService = nihApiService;
    }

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


}
