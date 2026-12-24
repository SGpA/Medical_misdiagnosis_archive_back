# 오해 — 의료 오진 사례 아카이브 (Backend)

> 실제 논문에 보고된 **의료 오진 사례**를 모아 검색·학습할 수 있게 만든 웹 서비스입니다.
> 2025 순천향대학교 의료IT공학과 학술제 졸업작품입니다. (2025-11-04 제출)

이 저장소는 **백엔드(Spring Boot)** 입니다. 프론트엔드(Next.js)는 [SGpA/medical-case-archive](https://github.com/SGpA/medical-case-archive)에 있습니다.

---

## 프로젝트 소개

### 목적
오진(misdiagnosis)은 환자 안전과 직결되지만, 실제 사례는 여러 논문에 흩어져 있어서 한곳에서 찾아보기 어렵습니다.
이 프로젝트는 PubMed(미국 국립보건원 NIH의 의학 논문 데이터베이스)에서 오진 관련 논문을 자동으로 수집합니다.
수집한 사례를 **검색하고, 저장하고, 질문할 수 있는** 형태로 제공해서 오진 사례로 학습할 수 있는 환경을 만드는 것이 목표입니다.

### 대상
- **의대생·간호학과 등 보건의료 계열 학생**: 실제 오진 사례로 감별 진단을 학습
- **의료계 종사자**: 비슷한 증례와 오진 패턴을 빠르게 찾아보기
- **관리자**: 사례 데이터 수집·수정과 회원 관리

### 주요 기능

| 기능 | 설명 |
|---|---|
| 사례 수집 | 관리자가 버튼을 누르면 PubMed API에서 오진 관련 논문을 가져와 저장 (중복 제외, 진행 중 중지 가능) |
| 사례 검색 | 키워드 검색(제목·초록·초기 진단·정확한 진단·태그·저자), 태그 다중 필터, 정렬, **페이지네이션(20건씩)** |
| 사례 상세 | 초록, 초기 진단과 정확한 진단 비교(관리자가 입력), 저자·발행일·키워드, 원문 링크 |
| 북마크 | 로그인한 사용자가 사례를 저장하고 마이페이지에서 모아 보기 |
| 커뮤니티 | 회원끼리 사례에 대한 의견을 나누는 게시판. 글에 사례를 최대 3개 첨부하면 읽는 사람이 팝업으로 요약을 바로 확인. 댓글, 사례 상세에서 [이 사례로 글쓰기] |
| AI 챗봇 | Google Gemini 기반 질의응답 |
| 회원 | 회원가입·로그인(세션 방식), 비밀번호 변경, 이메일로 비밀번호 재설정 |
| 관리자 | 회원 목록·권한 변경·삭제, 사례 수정·삭제, 데이터 가져오기 |

### 기술 스택

| 구분 | 사용 기술 |
|---|---|
| Frontend | Next.js 14 (App Router), React 18, Tailwind CSS 4, shadcn/ui (Radix UI), lucide-react |
| Backend | Spring Boot 3.5, Java 17, Spring Security (세션 인증), Spring Data MongoDB, Spring Mail, Lombok |
| Database | MongoDB |
| 외부 API | NCBI E-utilities (PubMed 논문 검색·조회), Google Gemini API (`gemini-2.5-flash`, 챗봇) |
| 빌드·도구 | Gradle, npm, Git / GitHub |

### 시스템 구성

```
[브라우저] ──▶ Next.js (localhost:3000)
                  │  fetch (쿠키 세션, credentials: include)
                  ▼
            Spring Boot (localhost:8080/api) ──▶ MongoDB (misdiagnosisDB)
                  │
                  ├──▶ PubMed E-utilities  (사례 수집)
                  ├──▶ Google Gemini API   (챗봇)
                  └──▶ Gmail SMTP          (비밀번호 재설정 메일)
```

---

## 성능 개선: 페이지네이션

사례가 많아졌을 때를 가정해, 검색 화면을 **20건씩 페이지로 나눠 불러오는 방식**과 **전체를 한 번에 불러오는 방식**의 로딩 시간을 비교했습니다.

**측정 조건**
- DB 사례 30,000건 (실제 수집 791건 + 더미 29,209건, 측정용 별도 DB 사용)
- 로컬 PC, Chrome(헤드리스), 프론트엔드 운영 빌드
- 적용 5회, 미적용 3회의 중앙값

| 항목 | 페이지네이션 적용 (20건) | 미적용 (30,000건 한 번에) |
|---|---:|---:|
| 페이지 진입 → 화면 표시 | **약 0.11초** | **약 43.6초** (회차별 40.8~56.1초) |
| 서버 API 응답 시간 | 약 0.03초 | 약 0.58초 |
| API 응답 크기 | 약 18 KB | 약 46 MB |

백엔드 쪽만 따로 비교한 결과도 있습니다. 같은 30,000건에서 HTTP 응답 시간은 적용 0.019초, 미적용 0.177초였습니다.
기본 정렬 필드인 `pubDate`에 인덱스를 추가하면 적용 쪽이 **0.019초 → 0.0086초**로 더 줄었습니다.
이 인덱스는 측정용 DB에서만 확인했고, 아직 코드에는 반영하지 않았습니다.

---

## 실행 방법

### 사전 준비
- JDK 17
- MongoDB (기본 주소 `mongodb://localhost:27017/misdiagnosisDB`)
- (선택) NCBI API 키, Google Gemini API 키, Gmail 앱 비밀번호

### 1. 비밀 설정 파일 만들기

`src/main/resources/application-secret.properties`를 만듭니다. 이 파일은 `.gitignore`에 포함되어 있어서 커밋되지 않습니다.

```properties
# PubMed(NCBI E-utilities) API 키 - 사례 수집
external.api.key=YOUR_NCBI_API_KEY

# Google Gemini API 키 - 챗봇
gemini.api.key=YOUR_GEMINI_API_KEY

# 비밀번호 재설정 메일 발송용 Gmail 계정 (앱 비밀번호)
spring.mail.username=YOUR_GMAIL_ADDRESS
spring.mail.password=YOUR_GMAIL_APP_PASSWORD
```

### 2. 서버 실행

```bash
./gradlew bootRun          # Windows: gradlew.bat bootRun
# → http://localhost:8080/api
```

jar로 빌드해서 실행할 때:

```bash
./gradlew bootJar
java -jar build/libs/demo-0.0.1-SNAPSHOT.jar
```

### 3. 관리자 계정 만들기
회원가입 후, MongoDB `users` 컬렉션에서 해당 사용자의 `role`을 `"ADMIN"`으로 바꿉니다.

### 실행 옵션

| 설정 | 기본값 | 설명 |
|---|---|---|
| `spring.data.mongodb.uri` | `mongodb://localhost:27017/misdiagnosisDB` | MongoDB 주소 |
| `app.cors.allowed-origins` | `http://localhost:3000` | 프론트엔드 주소 (쉼표로 여러 개 지정 가능) |
| `server.port` | `8080` | 서버 포트 |

예시: `java -jar build/libs/demo-0.0.1-SNAPSHOT.jar --app.cors.allowed-origins=https://example.com`

---

## API 목록

모든 경로 앞에 `/api`가 붙습니다. 인증은 세션 쿠키 방식입니다.

| 권한 | 메서드 | 경로 | 설명 |
|---|---|---|---|
| 공개 | POST | `/auth/register` | 회원가입 |
| 공개 | POST | `/auth/login` | 로그인 (세션 생성) |
| 공개 | POST | `/auth/logout` | 로그아웃 |
| 공개 | POST | `/auth/forgot-password` | 비밀번호 재설정 메일 발송 |
| 공개 | POST | `/auth/reset-password` | 토큰으로 비밀번호 재설정 |
| 공개 | GET | `/search` | 사례 검색 (`query`, `tagFilters`, `sort`, `page`, `size`) |
| 공개 | GET | `/search/latest` | 메인 화면용 최근 사례 4건 |
| 공개 | GET | `/cases/{id}` | 사례 상세 (로그인 시 북마크 여부 포함) |
| 공개 | GET | `/tags/unique` | 전체 태그 목록 |
| 공개 | POST | `/chat` | AI 챗봇 질문 |
| 공개 | GET | `/posts` | 커뮤니티 글 목록 (`page`, `size`, 최신순, 본문 150자 미리보기) |
| 공개 | GET | `/posts/{postId}` | 글 상세 (첨부 사례 요약 포함) |
| 공개 | GET | `/posts/{postId}/comments` | 댓글 목록 (오래된 순) |
| 로그인 | GET / PUT / DELETE | `/users/profile` | 내 정보 조회·수정·탈퇴 |
| 로그인 | POST | `/users/password` | 비밀번호 변경 |
| 로그인 | GET | `/users/bookmarks` | 내 북마크 목록 |
| 로그인 | POST / DELETE | `/users/bookmarks/{caseId}` | 북마크 추가·삭제 |
| 로그인 | POST | `/posts` | 글 작성 (제목 100자, 본문 5,000자, 사례 최대 3개) |
| 작성자 | PUT | `/posts/{postId}` | 글 수정 |
| 작성자·관리자 | DELETE | `/posts/{postId}` | 글 삭제 (댓글도 함께 삭제) |
| 로그인 | POST | `/posts/{postId}/comments` | 댓글 작성 (1,000자) |
| 작성자·관리자 | DELETE | `/comments/{commentId}` | 댓글 삭제 |
| 관리자 | GET | `/admin/users` | 회원 목록 (`role` 필터) |
| 관리자 | PATCH | `/admin/users/{userId}/role` | 회원 권한 변경 |
| 관리자 | DELETE | `/admin/users/{userId}` | 회원 삭제 |
| 관리자 | GET | `/admin/cases/getCases` | 사례 관리 목록 (`page`, `size`) |
| 관리자 | POST | `/admin/cases/import` | PubMed에서 사례 가져오기 |
| 관리자 | POST | `/admin/cases/import/cancel` | 진행 중인 가져오기 중지 |
| 관리자 | POST | `/admin/cases/{caseId}/modify` | 사례 수정 |
| 관리자 | DELETE | `/cases/{id}` | 사례 삭제 |

### 사례 수집 방식
1. PubMed에서 `misdiagnosis OR "diagnostic error" OR "wrong diagnosis"`로 검색합니다.
2. 검색 결과를 50건씩, 최대 3,000건까지 훑습니다.
3. 이미 저장된 PMID는 건너뛰고, 제목이나 초록에 키워드가 실제로 들어간 논문만 저장합니다.
4. NCBI 호출 제한을 지키기 위해 요청 사이에 약 1.2초씩 기다립니다.

> 매번 검색 결과의 앞에서부터 3,000건을 훑기 때문에, 이미 한 번 가져왔다면 다시 실행해도 새로 추가되는 사례는 거의 없습니다.

---

## 폴더 구조

```
demo/src/main/java/com/example/demo/
├── config/                # 보안(SecurityConfig), RestTemplate, 인터셉터 설정
├── controller/            # REST API (Case, Bookmark, User, Admin, Chat, Post)
├── service/               # 비즈니스 로직
│   ├── NIHApiService      #   PubMed 사례 수집
│   ├── PubMedParser       #   논문 XML → Case 변환
│   ├── CaseService        #   검색·상세·수정·삭제
│   ├── BookmarkService    #   북마크
│   ├── PostService        #   커뮤니티 글·댓글
│   ├── ChatService        #   Gemini 챗봇
│   └── UserService 외     #   회원·인증·비밀번호 재설정 메일
├── document_and_entity/   # MongoDB 문서(Case, User, Bookmark, Post, Comment)와 Repository
└── dto/                   # 요청·응답 DTO
```

---

## 개선해야 할 점

- ~~의사 등 의료 실무진의 피드백을 반영할 수 있는 창구~~ → 커뮤니티 게시판으로 추가
- 학습 페이지(노트 등) 기능 도입
- 커뮤니티 댓글에 답글(대댓글) 기능
