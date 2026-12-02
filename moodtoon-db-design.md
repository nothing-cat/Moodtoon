# 무드툰 데이터베이스 설계서

| 항목 | 내용 |
| --- | --- |
| 기준일 | 2026-12-02 |
| 코드 기준 | Moodtoon 커밋 `c54d6f7` |
| DBMS | Supabase PostgreSQL, `public` 스키마 |
| 데이터 접근 | Spring Boot에서 JPA 및 JdbcTemplate 사용 |
| 설계 범위 | 저장소에서 확인한 13개 테이블 |

## 1. 설계 개요

회원과 작품을 중심으로 관심 작품, 작품 댓글, 커뮤니티 활동을 연결한다. 작품은 장르를 최대 하나 참조하고, 연결 테이블을 통해 여러 플랫폼에 등록할 수 있다. 관리자는 배너, 회원 차단, 방문 통계 데이터를 관리한다.

## 2. ERD

Supabase PostgreSQL의 `public` 스키마에서 확인한 13개 테이블과 외래 키 15개를 반영했다. 연결선의 실선은 외래 키가 자식 테이블의 기본 키에 포함된 관계를, 점선은 기본 키에 포함되지 않은 관계를 나타낸다.

### 2.1 웹툰·플랫폼·즐겨찾기

```mermaid
erDiagram
    direction TB
    genres o|..o{ webtoons : 분류
    webtoons ||--o{ webtoon_platforms : 플랫폼연결
    platforms ||--o{ webtoon_platforms : 플랫폼연결
    users ||--o{ favorite_webtoons : 즐겨찾기
    webtoons ||--o{ favorite_webtoons : 즐겨찾기
```

### 2.2 웹툰 댓글·공감

```mermaid
erDiagram
    direction TB
    users ||..o{ comments : 작성
    webtoons ||..o{ comments : 댓글
    comments ||--o{ comment_likes : 공감
    users ||--o{ comment_likes : 공감
```

### 2.3 게시글·댓글·좋아요

```mermaid
erDiagram
    direction TB
    users ||..o{ posts : 작성
    webtoons o|..o{ posts : 관련작품
    posts ||..o{ post_comments : 댓글
    users ||..o{ post_comments : 작성
    posts ||--o{ post_likes : 좋아요
    users ||--o{ post_likes : 좋아요
```

### 2.4 배너·방문 집계

| 테이블 | 기본 키 | 외래 키 |
| --- | --- | --- |
| `banners` | `id` | 없음 |
| `daily_visitors` | `(visit_date, visitor_id)` | 없음 |

### 2.5 외래 키와 삭제 정책

| 자식 테이블 | 외래 키 | 참조 대상 | NULL 허용 | 부모 행 삭제 시 |
| --- | --- | --- | --- | --- |
| `webtoons` | `genre_id` | `genres.id` | 예 | SET NULL |
| `webtoon_platforms` | `webtoon_id` | `webtoons.id` | 아니요 | CASCADE |
| `webtoon_platforms` | `platform_id` | `platforms.id` | 아니요 | CASCADE |
| `favorite_webtoons` | `user_id` | `users.id` | 아니요 | CASCADE |
| `favorite_webtoons` | `webtoon_id` | `webtoons.id` | 아니요 | CASCADE |
| `comments` | `user_id` | `users.id` | 아니요 | CASCADE |
| `comments` | `webtoon_id` | `webtoons.id` | 아니요 | CASCADE |
| `comment_likes` | `comment_id` | `comments.id` | 아니요 | CASCADE |
| `comment_likes` | `user_id` | `users.id` | 아니요 | CASCADE |
| `posts` | `user_id` | `users.id` | 아니요 | CASCADE |
| `posts` | `webtoon_id` | `webtoons.id` | 예 | RESTRICT |
| `post_comments` | `post_id` | `posts.id` | 아니요 | CASCADE |
| `post_comments` | `user_id` | `users.id` | 아니요 | CASCADE |
| `post_likes` | `post_id` | `posts.id` | 아니요 | CASCADE |
| `post_likes` | `user_id` | `users.id` | 아니요 | CASCADE |

장르를 삭제하면 연결된 웹툰의 `genre_id`가 NULL이 된다. 게시글에서 참조 중인 웹툰은 참조를 해제하거나 해당 게시글을 삭제한 뒤 삭제할 수 있다. CASCADE 관계에서는 부모 행과 함께 연결된 자식 행도 삭제된다.

## 3. 테이블 명세

PK는 기본 키, FK는 외래 키, 필수는 NOT NULL, 선택은 NULL 허용을 뜻한다. 컬럼 타입과 관계는 저장소의 SQL 및 JPA 매핑을 PostgreSQL 타입으로 정리했다. 기본값은 마이그레이션에서 확인한 경우에 표기했다.

### 3.1 `users`

회원 계정과 프로필 설정

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `id` | uuid | PK · JPA에서 UUID 생성 | 회원 식별자 |
| `username` | varchar(20) | 필수 · UNIQUE | 로그인 아이디 |
| `password_hash` | text | 필수 | BCrypt 비밀번호 해시 |
| `role` | varchar(10) | 필수 | USER 또는 ADMIN |
| `created_at` | timestamptz | 필수 | 가입 시각 |
| `is_blocked` | boolean | 필수 · 기본 false | 차단 여부 |
| `blocked_until` | timestamptz | 선택 | 차단 만료 시각. 차단 상태에서 NULL이면 영구 차단 |
| `nickname` | varchar(20) | 선택 · 공백 제거 후 2~20자 CHECK | 프로필 표시 이름 |
| `show_favorites` | boolean | 필수 · 기본 false | 좋아하는 작품 공개 |
| `show_posts` | boolean | 필수 · 기본 false | 작성 게시글 공개 |
| `show_comments` | boolean | 필수 · 기본 false | 작성 댓글 공개 |

### 3.2 `genres`

웹툰 장르

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `id` | text | PK | 장르 식별자 |
| `name` | text | 필수 · UNIQUE | 장르명 |

### 3.3 `platforms`

웹툰 연재 플랫폼

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `id` | text | PK | 플랫폼 식별자 |
| `name` | text | 필수 · UNIQUE | 플랫폼명 |

### 3.4 `webtoons`

작품 기본 정보

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `id` | text | PK | 작품 식별자 |
| `title` | text | 필수 | 작품 제목 |
| `picture_writer` | text | 선택 | 그림 작가 |
| `story_writer` | text | 선택 | 글 작가 |
| `description` | text | 선택 | 줄거리 |
| `thumbnail_url` | text | 선택 | 표지 URL |
| `genre_id` | text | 선택 · FK → genres.id | 작품 장르 |
| `age_rating` | text | 선택 | 연령 등급 |
| `created_at` | timestamptz | 필수 | 등록 시각 |
| `updated_at` | timestamptz | 필수 | 수정 시각 |

### 3.5 `webtoon_platforms`

작품과 플랫폼의 다대다 관계

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `webtoon_id` | text | 복합 PK · FK → webtoons.id | 작품 |
| `platform_id` | text | 복합 PK · FK → platforms.id | 연재 플랫폼 |

### 3.6 `favorite_webtoons`

회원이 좋아하는 작품과 최근 열람 시각

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `user_id` | uuid | 복합 PK · FK → users.id | 회원 |
| `webtoon_id` | text | 복합 PK · FK → webtoons.id | 작품 |
| `created_at` | timestamptz | 필수 | 등록 시각 |
| `last_clicked_at` | timestamptz | 필수 · 기본 now() | 최근 선택 시각 |

### 3.7 `comments`

웹툰 상세 페이지 댓글

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `id` | bigint | PK · IDENTITY | 작품 댓글 식별자 |
| `webtoon_id` | text | 필수 · FK → webtoons.id | 댓글이 달린 작품 |
| `user_id` | uuid | 필수 · FK → users.id | 작성자 |
| `text` | text | 필수 | 댓글 본문 |
| `empathy_count` | integer | 필수 | 공감 수 |
| `created_at` | timestamptz | 필수 | 작성 시각 |
| `updated_at` | timestamptz | 필수 | 수정 시각 |

### 3.8 `comment_likes`

회원별 작품 댓글 공감 기록

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `comment_id` | bigint | 복합 PK · FK → comments.id | 작품 댓글 |
| `user_id` | uuid | 복합 PK · FK → users.id | 공감한 회원 |
| `created_at` | timestamptz | 필수 | 공감 시각 |

### 3.9 `posts`

커뮤니티 게시글

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `id` | bigint | PK · IDENTITY | 게시글 식별자 |
| `user_id` | uuid | 필수 · FK → users.id | 작성자 |
| `webtoon_id` | text | 선택 · FK → webtoons.id | 연결 작품. 리뷰도 비워 둘 수 있음 |
| `category` | varchar(10) | 필수 | NOTICE(공지), GENERAL(일반), REVIEW(리뷰), QUESTION(질문) |
| `title` | text | 필수 | 제목 |
| `content` | text | 필수 | 본문 |
| `view_count` | bigint | 필수 | 조회수 |
| `created_at` | timestamptz | 필수 | 작성 시각 |
| `updated_at` | timestamptz | 필수 | 수정 시각 |

### 3.10 `post_comments`

커뮤니티 게시글 댓글

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `id` | bigint | PK · IDENTITY | 게시글 댓글 식별자 |
| `post_id` | bigint | 필수 · FK → posts.id | 게시글 |
| `user_id` | uuid | 필수 · FK → users.id | 작성자 |
| `content` | text | 필수 | 댓글 본문 |
| `created_at` | timestamptz | 필수 | 작성 시각 |
| `updated_at` | timestamptz | 필수 | 수정 시각 |

### 3.11 `post_likes`

회원별 게시글 좋아요 기록

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `post_id` | bigint | 복합 PK · FK → posts.id | 게시글 |
| `user_id` | uuid | 복합 PK · FK → users.id | 좋아요를 누른 회원 |
| `created_at` | timestamptz | 필수 | 좋아요 시각 |

### 3.12 `banners`

홈 배너 이미지와 노출 순서

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `id` | integer | PK | 배너 식별자. 오름차순으로 조회 |
| `image_url` | text | 필수 | 이미지 URL |
| `alt_text` | text | 필수 | 대체 텍스트 |
| `link_url` | text | 선택 | 클릭 시 이동할 URL |
| `updated_at` | timestamptz | 필수 · 기본 now() | 갱신 시각 |

### 3.13 `daily_visitors`

날짜별 방문 기록

| 컬럼 | 타입 | 제약 및 참조 | 설명 |
| --- | --- | --- | --- |
| `visit_date` | date | 복합 PK | 서울 시간 기준 방문일 |
| `visitor_id` | uuid | 복합 PK | 방문 식별자. 회원 FK 없이 기록 |

## 4. 데이터 처리 규칙

| 기능 | 저장 및 처리 방식 |
| --- | --- |
| 회원가입 | 아이디 기준으로 계정을 식별하고 비밀번호는 BCrypt 해시로 저장한다. |
| 프로필 | 닉네임이 비어 있으면 아이디를 표시한다. 좋아하는 작품, 작성 글, 작성 댓글 공개 여부를 각각 저장한다. |
| 작품 플랫폼 | 작품과 플랫폼 ID를 복합 PK로 묶어 동일한 연결의 중복 등록을 방지한다. |
| 좋아하는 작품 | 회원과 작품 ID를 복합 PK로 묶는다. `last_clicked_at`을 이용해 최근 열어 본 순서로 정렬한다. |
| 댓글 공감 | `comment_likes`에서 회원별 공감을 관리하고 `comments.empathy_count`에 표시용 집계 값을 저장한다. |
| 게시글 좋아요 | `post_likes`에 회원별 좋아요를 한 건씩 저장한다. 게시글 테이블에는 조회수를 저장한다. |
| 배너 | ID로 표시 순서를 관리한다. 초기 단일 배너용 ID 제한은 008 마이그레이션에서 제거했다. |
| 방문자 통계 | 동일 방문 ID는 하루에 한 번 저장한다. 일일 방문자는 당일 행 수이고, 누적 방문은 모든 날짜의 행 수 합계다. |
| 접근 권한 | 004, 007 마이그레이션은 배너와 방문 통계 테이블에 행 수준 보안(RLS)을 켜고 `anon`, `authenticated`, `PUBLIC` 권한을 회수한다. |

## 5. 마이그레이션과 인덱스

| 파일 | 변경 내용 |
| --- | --- |
| `001_favorite_last_clicked_at.sql` | 최근 선택 시각을 추가하고 기존 행은 등록 시각으로 채운다. `favorite_webtoons_user_recent_idx (user_id, last_clicked_at DESC)` 인덱스를 생성한다. |
| `003_merge_ridi_platform.sql` | 리디북스 플랫폼 연결을 리디로 합친다. |
| `004_admin_features.sql` | 회원 차단 여부를 추가하고 배너 테이블을 만든다. |
| `005_user_nickname.sql` | 닉네임을 추가한다. |
| `006_profile_visibility.sql` | 프로필 공개 설정 세 가지를 추가한다. |
| `007_daily_visitors.sql` | 일별 방문 기록 테이블을 만든다. |
| `008_admin_management.sql` | 차단 만료 시각을 추가하고 단일 배너 제약을 제거한다. |

## 6. 확인 범위

- 근거는 `database/migrations/`, `backend/src/main/java/com/example/demo/`의 JPA 엔티티와 SQL, `backend/src/main/resources/application.properties`다.
- 저장소에는 기존 테이블을 전제로 하는 증분 SQL이 있으며, Hibernate 자동 DDL 생성 설정은 `none`이다.
- 운영 Supabase의 실제 카탈로그는 조회하지 않았다. 외래 키의 삭제 정책(`ON DELETE`), 기본 테이블의 실제 SQL 타입과 추가 인덱스, 운영 DB의 마이그레이션 적용 여부는 별도 확인이 필요하다.

