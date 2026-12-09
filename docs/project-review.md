# 무드툰 기말 프로젝트 검토

2026년 12월 9일 기준. 원격 `develop`의 `f94a71992b556e430261e3db8d8c4a77f5c7be8a`에서 검토를 시작했다. 노션 내보내기의 Markdown 70개와 CSV 4개, 주요 화면 이동도와 ERD를 확인했다. 이미지 전체의 세부 문구를 전사한 것은 아니다. 원본 내보내기는 인증 정보가 포함되어 있으므로 저장소에 넣지 않는다.

## 현재 프로젝트

지난 학기 웹 프론트 프로젝트를 바탕으로 웹툰 검색·저장·댓글·게시판·리뷰·관리 기능을 제공하는 풀스택 커뮤니티다. 현재 기획은 감정·날씨 추천을 제외하고 Spring 게시판 및 회원 기능을 확장하는 방향이다.

React가 `/api`를 호출하면 Spring MVC가 요청을 받고 서비스에서 인증·권한과 업무 규칙을 검사한다. JPA와 JdbcTemplate으로 PostgreSQL에 접근한다. Docker는 React 빌드 결과와 Spring을 함께 패키징한다. 실제 배포 리비전과 운영 DB 상태는 이번 로컬 검증 범위에 포함되지 않는다.

## 노션에서 고쳐야 할 내용

| 문서에 남은 설명 | 최신 develop에서 확인한 내용 | 확인할 소스 |
| --- | --- | --- |
| `main`, `com/example/demo` 기준 분석 | 현재 기본 브랜치는 `develop`, 패키지는 `com/moodtoon` | `backend/src/main/java/com/moodtoon` |
| 로그인 제한·비밀번호 변경 없음 | 15분 내 10회 실패하면 5분 제한. 비밀번호 변경 후 현재 세션 만료 | `auth/LoginAttemptService.java`, `auth/AuthService.java`, `auth/AuthController.java` |
| 차단 회원 로그인 403 | 로그인은 가능. 글·댓글 작성/수정을 제한하고 본인 삭제는 허용 | `auth/AuthService.java`, `common/AccessService.java`, `post/PostService.java` |
| 공개 이름이 로그인 아이디로 대체됨 | 닉네임 없으면 UUID 기반 기본 표시 이름 사용 | `user/User.java`, `post/PostService.java`, `user/ProfileController.java` |
| 활동 로그 없음 | 게시글·댓글 CRUD와 회원 차단/해제 기록. 원래 작업의 트랜잭션에 참여 | `activity/ActivityLog.java` |
| useData는 전역 캐시가 아님 | 선택적으로 탭 메모리 캐시를 사용. 탐색 조건과 사용자로 조회 구분 | `frontend/src/hooks/useData.js`, `frontend/src/services/responseCache.js` |
| 작품 댓글 중복 제출·날짜·취소 미구현 | 최근 커밋에서 이미 처리됨 | `frontend/src/components/Comment`, `frontend/src/components/Board/PostComments.jsx` |
| 통계의 누적 값이 전체 가입 회원 수 | 현재 응답은 `dailyVisitors`, `totalVisits` | `admin/VisitorStatisticsController.java` |
| 배너 한 개, `/api/banner` | 복수 배너와 `/api/banners`, `/api/admin/banners` | `admin/AdminBannerController.java` |

일부 문서는 초안과 수정본이 한 페이지에 함께 있어 앞부분과 뒷부분이 다르다. 발표 자료에는 최신 구현을 기준으로 한 설명만 남기고 과거 상태는 개발 기록으로 구분하는 것이 좋다. CSV에 있는 문서 제목이 모두 상세 내용 완성을 뜻하지는 않는다. 발표 로드맵 등 일부 링크 대상은 내보내기에 본문이 포함되지 않았다.

## 오늘 작업 우선순위

| 우선순위 | 작업 | 이유와 범위 |
| --- | --- | --- |
| 1 | 댓글 조회 실패·재시도 및 작품 이동 상태 수정 | 실패를 빈 결과로 오인하고 이전 작품 댓글이 남는 실제 화면 문제. DB 변경 없이 수정 가능 |
| 1 | 인증·권한 회귀 테스트 | 로그인 제한과 관리자/작성자 권한을 반복 검증하여 수업의 인증·인가·테스트 개념을 설명할 근거 확보 |
| 1 | 문서와 최신 코드 정합성 정리 | 이미 구현된 기능을 미구현으로 발표하는 실수 방지 |
| 2 | 테스트 환경에서 시연 동선 확인 | 검색 → 상세 → 리뷰 작성 → 댓글 → 관리자 기록을 실제 DB와 연결해 확인 |
| 후속 | 게시판 이미지 첨부 | 파일 저장소·용량·형식·권한·삭제 정책까지 정해야 하므로 별도 기능 단위로 구현 |
| 후속 | 다중 서버의 로그인 제한·세션·수집 상태 공유 | 현재 메모리 상태와 프로세스 락의 범위를 넘어서는 구조 변경 |

## 발표에서 설명할 수업 개념

1. **3계층과 DI**: `PostController → PostService → PostRepository`. 컨트롤러가 HTTP를 처리하고 서비스가 작성자·공지 권한을 판단한다. 필요한 객체는 생성자로 주입한다.
2. **인증과 인가**: 세션으로 로그인한 회원을 식별한 뒤 DB의 역할·작성자를 확인한다. 관리자도 타인의 본문을 수정할 수 없고 삭제만 허용한다.
3. **필터와 공통 예외 처리**: CSRF는 Spring Security 필터에서 검사한다. 서비스의 `ResponseStatusException`은 `ApiErrorHandler`가 상태 코드와 JSON 메시지로 바꾼다.
4. **트랜잭션과 AOP**: 게시글 변경과 활동 로그가 같은 트랜잭션에 참여한다. `ActivityLog.record`의 `MANDATORY`는 기존 트랜잭션을 요구한다. 단위 테스트에서 호출을 확인하는 것과 실제 DB 롤백을 증명하는 것은 다르다.
5. **시간과 테스트**: 로그인 제한은 주입 가능한 `Clock`으로 시간을 제어하여 15분 집계·5분 해제 경계를 기다리지 않고 검증한다.
6. **비동기 응답과 화면 상태**: 응답이 비어 있는 성공과 조회 실패를 구분하고, 요청한 작품과 사용자가 바뀌면 이전 응답을 화면에 쓰지 않는다.

## 운영 전 확인

내보내기의 실행 안내에 실제 DB 접속 비밀번호로 보이는 평문 값이 있다. 문서에서 제거하고 담당자가 DB 비밀번호와 배포 보안 비밀을 함께 교체해야 한다. 이 작업에서는 해당 값으로 DB에 접속하거나 원격 비밀번호를 변경하지 않았다.

운영에 반영하기 전 팀원이 변경한 최신 커밋을 다시 확인하고, 테스트 전용 계정·DB에서 시연한다. 노션 배포 기록에 모든 브랜치를 대상으로 한 자동 배포 설정이 언급되므로 작업 브랜치 push 전 실제 트리거 범위를 확인한다.
