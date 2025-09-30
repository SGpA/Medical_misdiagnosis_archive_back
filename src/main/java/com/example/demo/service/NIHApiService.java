package com.example.demo.service;

import com.example.demo.document_and_entity.Case;
import com.example.demo.document_and_entity.CaseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.example.demo.service.PubMedParser.*;

@Service
public class NIHApiService {

    @Value("${external.api.key}")
    private String apiKey;
    private static final String API_KEY = ""; // API 키 유출 주의!!
    private static final String BASE_SEARCH_URL = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esearch.fcgi";
    private static final String BASE_SUMMARY_URL = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esummary.fcgi";
    private static final String BASE_FETCH_URL = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/efetch.fcgi";


    private final RestTemplate restTemplate;
    private final CaseRepository caseRepository;

    public NIHApiService(RestTemplate restTemplate, CaseRepository caseRepository) {
        this.caseRepository = caseRepository;
        this.restTemplate = restTemplate;
    }

    private Document parseXml(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        InputStream is = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
        return builder.parse(is);
    }


    public List<Case> fetchMisdiagnosisCases() {
        int retmax = 50;
        List<Case> newCases = new ArrayList<>();

        try {
            // 검색 키워드 확장
            String term = "misdiagnosis[Title/Abstract] OR diagnostic error[Title/Abstract] OR wrong diagnosis[Title/Abstract]";
            String encodedTerm = URLEncoder.encode(term, "UTF-8");

            // 1. 최초 API 호출로 총 개수(totalCount)를 확인
            String countUrl = BASE_SEARCH_URL + "?db=pubmed&term=" + encodedTerm + "&retmax=0&apikey=" + API_KEY;
            String countXml = restTemplate.getForObject(countUrl, String.class);
            int totalCount = Integer.parseInt(getElementText(parseXml(countXml).getDocumentElement(), "Count"));

            // 2. DB에 이미 저장된 모든 PMID를 한 번에 가져와 Set으로 변환
            Set<String> existingIdSet = caseRepository.findAllPmids().stream().collect(Collectors.toSet());

            // 3. 페이지네이션을 통해 모든 검색 결과 순회
            for (int retstart = 0; retstart < totalCount; retstart += retmax) {
                String searchUrl = BASE_SEARCH_URL
                        + "?db=pubmed&term=" + encodedTerm + "&retstart=" + retstart
                        + "&retmax=" + retmax + "&apikey=" + API_KEY;

                String searchXml = restTemplate.getForObject(searchUrl, String.class);
                NodeList idNodes = parseXml(searchXml).getElementsByTagName("Id");

                List<String> idsToFetch = new ArrayList<>();

                // DB에 없는 ID만 필터링하여 리스트에 추가
                for (int i = 0; i < idNodes.getLength(); i++) {
                    String id = idNodes.item(i).getTextContent();
                    if (!existingIdSet.contains(id)) {
                        idsToFetch.add(id);
                    }
                }

                // 새로운 ID가 있을 경우에만 상세 정보 fetch
                if (!idsToFetch.isEmpty()) {
                    String idsString = String.join(",", idsToFetch);
                    String fetchUrl = BASE_FETCH_URL + "?db=pubmed&id=" + idsString + "&retmode=xml&apikey=" + API_KEY;

                    // API 호출 속도 제한(rate-limit) 준수
                    Thread.sleep(1500);

                    String fetchXml = restTemplate.getForObject(fetchUrl, String.class);
                    NodeList articles = parseXml(fetchXml).getElementsByTagName("PubmedArticle");

                    for (int i = 0; i < articles.getLength(); i++) {
                        Element article = (Element) articles.item(i);
                        Case c = new Case();
                        // XML 파싱 로직을 Helper 메소드로 분리하는 것을 추천합니다.
                        c.setTitle(getElementText(article, "ArticleTitle"));
                        c.setDescription(getElementText(article, "AbstractText"));
                        c.setAuthors(getAuthors(article));
                        c.setPubDate(getPubDate(article));
                        c.setPmid(getElementText(article, "PMID")); // PMID 필드 추가

                        String doi = getArticleId(article, "doi");
                        if (doi != null && !doi.isEmpty()) c.setLink("https://doi.org/" + doi);
                        else c.setLink("https://pubmed.ncbi.nlm.nih.gov/" + c.getPmid());

                        newCases.add(c);
                        // 1. DB에 새로운 사례 저장
                        caseRepository.save(c);
                        // 2. 현재 실행 내에서 중복 저장을 막기 위해 set에 추가
                        existingIdSet.add(c.getPmid());
                    }
                }
            }
        } catch (Exception e) {
            // 예외 발생 시 로깅
            e.printStackTrace();
        }
        return newCases;
    }
}
