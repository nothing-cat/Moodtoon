# 무드툰

여러 플랫폼의 웹툰을 검색하고 작품 이야기와 리뷰를 나누는 웹툰 커뮤니티입니다. [WebtoonOOOO의 기존 구현](https://github.com/nothing-cat/WebtoonOOOO)과 [11/28 화면설계](https://app.notion.com/p/11-28-426b83d6ae57805e8546e328597bf5f6)를 기반으로 구성했습니다.

## Windows에서 실행하기

JDK 21, Node.js 24, 기존 WebtoonOOOO에서 사용하던 Supabase PostgreSQL 접속 정보가 필요합니다. 기존 DB에 연결할 때는 이전 프로젝트에서 사용하던 URL, 사용자 이름, DB 비밀번호를 그대로 사용하세요.

최신 게시판 기능은 기존 DB 마이그레이션에 이어 `database/migrations/20261209130639_post_images.sql`, `database/migrations/20261209133152_post_review_webtoons.sql` 순서로 적용한 DB가 필요합니다. 코드 업로드만으로 SQL이 자동 적용되지는 않습니다. 이 작업에서는 공유 DB 적용과 운영 배포를 수행하지 않았습니다.

**PowerShell 1 · Spring Boot**

```powershell
cd C:\homework\Moodtoon\backend
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://<Supabase 호스트>:5432/postgres'
$env:SPRING_DATASOURCE_USERNAME = '<Supabase DB 접속 사용자>'
$env:SPRING_DATASOURCE_PASSWORD = '<Supabase DB 비밀번호>'
.\gradlew.bat bootRun --args="--spring.profiles.active=local"
```

예시의 꺾쇠 부분에는 기존 프로젝트의 실제 값을 넣습니다. 세션 풀러를 사용했다면 사용자 이름은 `postgres.<프로젝트 참조값>` 형식입니다. KMAS 동기화를 쓸 때만 같은 터미널에서 `KMAS_API_KEY`를 설정하세요.

**PowerShell 2 · React**

```powershell
cd C:\homework\Moodtoon\frontend
npm.cmd ci
npm.cmd run dev
```

Vite가 표시하는 주소를 엽니다. 기본 주소는 `http://localhost:5173`입니다. Vite가 `/api` 요청을 Spring의 8080 포트로 전달합니다.

## 페이지 설계와 수정 위치

화면 주소는 `frontend/src/App.jsx`에 모여 있습니다. 화면별 JSX와 CSS는 `frontend/src/pages`에 있고, 공통 헤더·사이드바·푸터와 웹툰 카드는 `frontend/src/components`에서 관리합니다.

| 화면 | 경로 | 구현과 수정 위치 |
| --- | --- | --- |
| 홈 | `/` | `Home/Home.jsx`. 배너, 최근 열어본 저장 작품, 인기 웹툰, 게시판 인기글을 섹션별로 조회합니다. |
| 탐색 | `/explore` | `Explore/Explore.jsx`. 제목·작가 검색, 장르·플랫폼 필터, 인기 모드, 페이지 번호를 URL에 저장합니다. |
| 웹툰 상세 | `/webtoon/:id` | `WebtoonDetail/WebtoonDetail.jsx`. 작품 정보, 저장 버튼, 댓글, 관련 리뷰를 보여줍니다. 리뷰를 바로 작성하면 해당 작품이 미리 선택됩니다. |
| 게시판 | `/board` | `Board/Board.jsx`. 전체·공지·일반·리뷰·질문 탭, 인기글 토글, 페이지 이동을 관리합니다. |
| 게시글 상세 | `/board/:id` | `Board/PostDetail.jsx`. 본문, 연결된 작품, 좋아요, 댓글을 보여줍니다. 서버에서 작성자와 관리자 권한을 확인합니다. |
| 글쓰기·수정 | `/board/write`, `/board/:id/edit` | `Board/PostEditor.jsx`. Tiptap 자유 편집기에서 사진 붙여넣기·서식을 지원하며, 리뷰에 웹툰을 최대 10개 연결할 수 있습니다. 사진은 JPG/PNG 최대 3장, 장당 2MB·1,200만 화소 이하입니다. |
| 로그인·회원가입 | `/login`, `/signup` | `auth/`. 가입 후 로그인으로, 로그인 성공 후 홈으로 이동합니다. 로그인 상태는 `context/AuthContext.jsx`에서 공유합니다. |
| 내 프로필 | `/profile` | `Profile/Profile.jsx`. 닉네임, 공개 설정, 저장 작품, 내가 작성한 글과 두 종류의 댓글을 관리합니다. |
| 공개 프로필 | `/profile/:id` | `Profile/PublicProfile.jsx`. 서버에서 공개 여부를 판단한 작품·글·댓글을 표시합니다. |
| 관리자 | `/admin` | `Admin/Admin.jsx`, `Admin/Statistics.jsx`. 작품 등록·KMAS 동기화, 회원 차단, 배너 변경, 방문 통계를 탭으로 제공합니다. |
| 경로 오류 | 미등록 React 경로 | `NotFound/NotFound.jsx`. 안내와 홈 이동 링크를 표시합니다. |

## 유지 보수할 때

- API 주소, 세션 쿠키 및 쓰기 요청의 CSRF 토큰 처리는 `frontend/src/services/apiClient.js`에서 관리합니다. 기능별 요청은 같은 폴더의 API 파일에서 수정합니다.
- Spring 코드는 `backend/src/main/java/com/moodtoon` 아래 기능별 패키지에 있습니다. 예를 들어 게시판 정책은 `post`, 작품 검색은 `webtoon`, 회원 공개 범위는 `user`에서 확인할 수 있습니다.
- `database/migrations`에는 기존 Supabase 스키마에 적용하는 변경 이력이 있습니다. 새 DB용 전체 생성 스크립트는 포함되어 있지 않습니다. 기존 운영 DB에는 마이그레이션 적용 여부를 먼저 확인하세요.
- 로컬 HTTP 환경은 `local` 프로필로 실행합니다. 배포에서는 기본 HTTPS 세션 쿠키 설정을 사용하세요.
- Docker는 React와 Spring을 함께 빌드합니다. `FrontendRoutes.java`에서 주요 상세·편집 주소를 React로 전달합니다. 프론트엔드를 별도 호스팅하면 화면 주소를 `index.html`로 보내는 설정이 필요합니다.

프론트엔드는 `npm.cmd run build`, 백엔드는 `.\gradlew.bat test`로 확인합니다. 실제 DB를 여는 통합 테스트는 `SPRING_DATASOURCE_URL`이 설정된 경우에 실행됩니다.

프론트엔드 컴포넌트 회귀 테스트는 `frontend`에서 `npm.cmd test`로 실행합니다.
기말 발표 준비와 최신 문서 정합성은 [프로젝트 검토](docs/project-review.md),
이번 수정 및 테스트 범위는 [댓글 오류 개선과 인증·권한 검증](docs/improvements-2026-12-09.md)을 참고하세요.

최신 게시판 기능과 검증·배포 범위는 [노션 최종 수정 요청서](docs/presentation-2026-12-10/01_노션_최종수정요청서.txt),
발표 준비는 [화면 공유용 자료](docs/presentation-2026-12-10/02_게시판_발표자료.txt)와 [발표 대본](docs/presentation-2026-12-10/03_게시판_발표대본.txt)을 사용하세요.
아래의 이전 작업 문서는 당시의 기록이며, 이미지·자유 편집기·여러 작품 리뷰 상태는 최신 요청서를 우선합니다.

이어서 적용한 [게시판 UI·댓글 정렬·작성 내용 보호](docs/board-improvements-2026-12-09.md)와
[발표 전 시연 체크리스트](docs/demo-checklist.md)에서 변경 이유와 확인 범위를 볼 수 있습니다.
