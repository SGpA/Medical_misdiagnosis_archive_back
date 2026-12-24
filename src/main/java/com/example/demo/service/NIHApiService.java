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
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.example.demo.service.PubMedParser.*;
@Service
public class NIHApiService {

    private static final int MAX_CASES_LIMIT = 3000;

    @Value("${external.api.key}")
    private String apiKey;

    private static final String BASE_SEARCH_URL = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esearch.fcgi";
    private static final String BASE_FETCH_URL = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/efetch.fcgi";

    private final RestTemplate restTemplate;
    private final CaseRepository caseRepository;

    public NIHApiService(RestTemplate restTemplate, CaseRepository caseRepository) {
        this.caseRepository = caseRepository;
        this.restTemplate = restTemplate;
    }

    private Document parseXml(String xml) throws Exception {
        if (xml == null || xml.isEmpty()) return null;
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        InputStream is = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
        return builder.parse(is);
    }

    private String getElementTextSafe(Element parent, String tag) {
        if (parent == null || tag == null) return null;
        NodeList nodes = parent.getElementsByTagName(tag);
        if (nodes.getLength() == 0) return null;
        return nodes.item(0).getTextContent();
    }

    // 가져오기 작업 실행 중 여부 / 중지 요청 여부
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean cancelRequested = new AtomicBoolean(false);

    public boolean isRunning() {
        return running.get();
    }

    // 실행 중인 가져오기 작업에 중지 요청
    public boolean requestCancel() {
        if (!running.get()) return false;
        cancelRequested.set(true);
        return true;
    }

    public List<Case> fetchMisdiagnosisCases() {
        // 이미 실행 중이면 중복 실행 방지 (버튼 연타/새로고침 후 재요청 등)
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("이미 데이터 가져오기가 진행 중입니다.");
        }
        cancelRequested.set(false);
        try {
            return doFetchMisdiagnosisCases();
        } finally {
            running.set(false);
            cancelRequested.set(false);
        }
    }

    private List<Case> doFetchMisdiagnosisCases() {
        final int RETMAX = 50;
        final int SLEEP_MS = 1200;
        List<Case> newCases = new ArrayList<>();

        // [제미나이 AI] 도움 받음. 도저히 해결이 안돼서
        try {
            // 검색 키워드
            String term = "misdiagnosis OR \"diagnostic error\" OR \"wrong diagnosis\"";
            String encodedTerm = URLEncoder.encode(term, StandardCharsets.UTF_8);

            // 총 개수 확인
            String countUrl = BASE_SEARCH_URL + "?db=pubmed&term=" + encodedTerm + "&retmax=0&apikey=" + apiKey;
            String countXml = restTemplate.getForObject(countUrl, String.class);
            if (countXml == null) {
                System.out.println("❌ countXml이 null입니다.");
                return Collections.emptyList();
            }

            Document countDoc = parseXml(countXml);
            String countStr = getElementTextSafe(countDoc.getDocumentElement(), "Count");
            int totalCount = (countStr != null) ? Integer.parseInt(countStr) : 0;
            if (totalCount == 0) {
                System.out.println("🔹 검색 결과가 없습니다.");
                return Collections.emptyList();
            }

            int fetchLimit = Math.min(totalCount, MAX_CASES_LIMIT);
            System.out.println("✅ 총 " + totalCount + "건 중 " + fetchLimit + "건을 수집합니다.");

            // 이미 저장된 PMID
            Set<String> existingPmids = new HashSet<>(caseRepository.findAllPmids());

            // 페이지 단위로 순회
            // ✅ [수정] 기존: retstart < totalCount 조건 + continue 시 break 체크를 건너뜀
            //    → 수십만 건 전체를 끝없이 순회. fetchLimit 기준으로 반복하도록 수정.
            for (int retstart = 0; retstart < fetchLimit; retstart += RETMAX) {
                if (cancelRequested.get() || Thread.currentThread().isInterrupted()) {
                    System.out.println("⏹️ 데이터 가져오기가 중지되었습니다. (" + newCases.size() + "건 저장됨)");
                    break;
                }

                String searchUrl = BASE_SEARCH_URL
                        + "?db=pubmed&term=" + encodedTerm
                        + "&retstart=" + retstart
                        + "&retmax=" + RETMAX
                        + "&apikey=" + apiKey;

                String searchXml = restTemplate.getForObject(searchUrl, String.class);
                if (searchXml == null) continue;

                Document searchDoc = parseXml(searchXml);
                NodeList idNodes = (searchDoc != null) ? searchDoc.getElementsByTagName("Id") : null;
                if (idNodes == null || idNodes.getLength() == 0) continue;

                List<String> newIds = new ArrayList<>();
                for (int i = 0; i < idNodes.getLength(); i++) {
                    String id = idNodes.item(i).getTextContent();
                    if (id != null && !existingPmids.contains(id)) newIds.add(id);
                }
                if (newIds.isEmpty()) continue;

                // 상세 정보 조회
                String idsParam = String.join(",", newIds);
                String fetchUrl = BASE_FETCH_URL + "?db=pubmed&id=" + idsParam + "&retmode=xml&apikey=" + apiKey;
                Thread.sleep(SLEEP_MS + new Random().nextInt(300));

                String fetchXml = restTemplate.getForObject(fetchUrl, String.class);
                if (fetchXml == null) continue;

                Document fetchDoc = parseXml(fetchXml);
                NodeList articles = (fetchDoc != null) ? fetchDoc.getElementsByTagName("PubmedArticle") : null;
                if (articles == null || articles.getLength() == 0) continue;

                List<Case> batch = new ArrayList<>();
                for (int i = 0; i < articles.getLength(); i++) {
                    try {
                        Element article = (Element) articles.item(i);
                        String pmid = getElementTextSafe(article, "PMID");
                        if (pmid == null || existingPmids.contains(pmid)) continue;

                        String title = getElementTextSafe(article, "ArticleTitle");
                        String abstractText = getElementTextSafe(article, "AbstractText");

                        // 키워드 포함 여부 확인 (대소문자 구분 없음)
                        boolean containsKeyword = false;
                        if (title != null && title.toLowerCase().matches(".*(misdiagnosis|diagnostic error|wrong diagnosis).*")) {
                            containsKeyword = true;
                        }
                        if (!containsKeyword && abstractText != null && abstractText.toLowerCase().matches(".*(misdiagnosis|diagnostic error|wrong diagnosis).*")) {
                            containsKeyword = true;
                        }
                        if (!containsKeyword) continue;

                        Case c = parseArticleToCase(article);
                        c.setPmid(pmid);

                        batch.add(c);
                        existingPmids.add(pmid);

                    } catch (Exception innerEx) {
                        System.out.println("❗ 특정 논문 파싱 실패: " + innerEx.getMessage());
                    }
                }

                if (!batch.isEmpty()) {
                    caseRepository.saveAll(batch);
                    newCases.addAll(batch);
                }
            }

        } catch (Exception e) {
            System.out.println("❌ PubMed 데이터 수집 중 오류 발생: " + e.getMessage());
        }

        return newCases;
    }
}
