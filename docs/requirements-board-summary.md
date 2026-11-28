# 업무 보드 · 요약 기능 요구사항 명세서

| 항목 | 내용 |
|---|---|
| 대상 시스템 | taskhistory (업무 이력 관리) |
| 추가 기능 | 업무 보드(Jira Board 방식), 프로젝트 요약(Jira Summary 방식), 하위 작업과 진행도 자동 계산(Jira Sub-task 방식) |
| 작성일 | 2026-11-28 |
| 상태 | 초안 v2 (하위 작업·진행도 변경 반영. 10장 "결정 필요 사항" 확정 후 구현 시작) |

---

## 1. 목적과 범위

### 1.1 목적
지금은 업무를 **표 목록**(10개씩 페이지)으로만 볼 수 있다. Jira의 두 기능을 이 앱 방식에 맞춰 추가한다.

- **보드**: 진행상태별 칸에 업무 카드를 늘어놓고, 카드를 끌어 다른 칸에 놓으면 진행상태가 바뀐다.
- **요약**: 팀 업무 현황(상태 분포, 중요도, 팀원별 업무량, 최근 활동, 마감 임박·지연)을 한 화면에서 본다.
- **하위 작업**: 업무 아래에 하위 작업을 등록하고, 진행도는 직접 입력하지 않고 하위 작업 완료 비율로 계산한다.

### 1.2 범위
| 포함 | 제외 |
|---|---|
| 상태 칸 보드 조회, 드래그로 상태 변경 | 스프린트, 백로그, 에픽 |
| 하위 작업 등록·완료 체크·삭제, 진행도 자동 계산 | 하위 작업의 담당자·마감일·상태(하위 작업은 제목과 완료 여부만) |
| 빠른 필터, 스윔레인(행 구분) | 칸 안에서 카드 순서를 직접 바꾸기(Rank) |
| 팀 요약 대시보드 | 칸 추가·이름 변경 같은 보드 설정 화면 |
| 기존 권한·히스토리 규칙 그대로 적용 | AI 요약(Atlassian Intelligence 방식, LLM 연동) |
| | 실시간 갱신(WebSocket) |

### 1.3 반드시 지킬 원칙
1. **기술 스택은 바꾸지 않는다.** 새 라이브러리를 추가하지 않는다(차트·드래그 라이브러리 포함).
2. **DB 변경은 하위 작업에 필요한 만큼만 한다.** 보드·요약은 기존 칼럼만 쓴다. 하위 작업 때문에 테이블 1개 추가, `tasks.progress` NULL 허용 변경이 필요하다. `hbm2ddl.auto=validate`이므로 운영 DDL을 코드 배포 전에 먼저 실행한다(9.3 참고).
3. **업무 변경 규칙은 `Task` 엔티티에만 둔다.** 보드에서 상태를 바꿔도 기존 `PATCH /api/tasks/{id}`를 호출하고, 하위 작업이 바뀌어도 진행도·상태 계산은 `Task` 메서드가 한다. 히스토리 기록도 같은 트랜잭션에서 남긴다.
4. **권한 규칙은 업무 목록과 같다.** 일반 회원은 자기 팀, 관리자는 전체 팀. 수정은 작성자·관리자.

---

## 2. 현재 앱 분석

### 2.1 기술 스택
| 구분 | 사용 기술 |
|---|---|
| 언어 | Java 25 |
| 프레임워크 | Spring MVC 7 (Spring Boot 미사용, Boot BOM 4.1.3은 버전 관리만), `@EnableWebMvc` + Java Config |
| 배포 | WAR (`ROOT.war`), 외부 Tomcat |
| 화면 | JSP + JSTL, 순수 JavaScript (`fetch`, 템플릿 문자열), 라이브러리 없음 |
| 데이터 | Spring Data JPA, Hibernate, HikariCP, MySQL |
| JSON | Jackson 3 (`tools.jackson`) |
| 검증·보안 | Hibernate Validator, BCrypt(spring-security-crypto), 세션 로그인 + `LoginCheckInterceptor`, `@AdminOnly` |
| 로그 | Logback (Tomcat logs, 30일 보관) |
| 테스트 | 테스트 코드 없음 |

### 2.2 패키지 구조
```
com.inzent.taskhistory
├── config            RootConfig, JpaConfig, WebConfig, WebAppInitializer
├── common            ErrorCode, BusinessException, GlobalExceptionHandler, PageResponse, LoginCheckInterceptor, AdminOnly
├── domain            엔티티 + enum (Task, TaskHistory, Member, Request, TaskStatus, Importance, Team ...)
├── repository        JpaRepository + @Query(JPQL)
├── service           @Service, @Transactional
├── dto.request       record (+ Bean Validation)
├── dto.response      record (+ static from/of 변환)
└── controller
    ├── api           @RestController, /api/**
    └── page          @Controller, JSP 뷰 이름만 반환
webapp
├── WEB-INF/views     JSP (common/head.jsp, common/nav.jsp 포함)
└── static/js         화면별 JS 1개 + common.js
```

### 2.3 코딩 스타일 (새 코드도 그대로 따른다)
| 항목 | 규칙 | 예시 위치 |
|---|---|---|
| 의존성 주입 | `@RequiredArgsConstructor` + `private final` 필드 | `TaskService` |
| 엔티티 | `@Getter`, `@NoArgsConstructor(access = PROTECTED)`, setter 없음, 업무 규칙은 엔티티 메서드 | `Task.update()`, `Task.dDay()` |
| DTO | `record`. 응답은 `static from(...)` / `of(...)`로 변환, 날짜는 `@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")` | `TaskListResponse` |
| 조회 쿼리 | `@Query` JPQL 텍스트 블록, 선택 조건은 `(:값 is null or ...)` | `TaskRepository.search` |
| 반복 | 스트림보다 `for` + `new ArrayList<>()` | `TaskService.list` |
| 서비스 | 조회는 `@Transactional(readOnly = true)`, 없으면 `orElse(null)` 후 `BusinessException(ErrorCode.X)` | `TaskService.findTask` |
| 컨트롤러 | 로그인 회원은 `@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember` | `TaskApiController` |
| 오류 | `ErrorCode` enum에 추가, 메시지는 사용자용 한국어 문장 | `ErrorCode` |
| JS | `api()`, `showError()`, `esc()`, `label()`, `fmt()` 공통 함수 사용, 화면별 JS 파일 1개, 사용자 값은 항상 `esc()` | `task-list.js` |
| JSP | `head.jsp`, `nav.jsp` include, 화면 JS는 `<body>` 끝에서 로드 | `tasks/list.jsp` |
| 커밋 | `- 기능 설명` 형식의 한국어 한 줄 | `git log` |

### 2.4 주석 스타일
- 한국어 `//` 한 줄 주석. **무엇을/왜** 하는지 짧게 적는다. 예: `// 관리자는 전체 팀(null), 일반 회원은 자기 팀만`
- 메서드 위에 기능 이름 한 줄. 예: `// 업무 목록`, `// 업무 삭제 (소프트 삭제)`
- 긴 메서드 안에서는 단계 번호. 예: `// 1. 데이터 정합성 맞추기`, `// 2. ...`
- 경우 나누기는 조건 위에 한 줄. 예: `// 완료로 바꾸고 진행도를 수정안한 경우 - 진행도 100으로 변경`
- Javadoc(`/** */`)은 설명이 두 줄 이상 필요한 복잡한 메서드에만 쓴다 (`Task.update`).
- 설정·어노테이션 옆에는 끝 주석. 예: `@EnableTransactionManagement // @Transactional 동작`
- JSP·XML은 `<!-- -->`, JS도 같은 한국어 한 줄 주석.
- **요구사항 번호(FR-xx 등)는 코드 주석에 쓰지 않는다** (커밋 `70dd126`에서 제거한 규칙).

---

## 3. Jira 기능 분석

### 3.1 Jira 보드 (Kanban / Scrum Board)
| Jira 기능 | 설명 | 이 앱에 적용 |
|---|---|---|
| 칸(Column) | 칸 하나가 하나 이상의 상태에 연결. 카드를 옮기면 상태 전환(Transition) | **적용.** 칸 = `TaskStatus` 5개, 고정 |
| 카드 | 키, 요약, 담당자 아바타, 우선순위 아이콘, 기한, 라벨 등 | **적용.** 제목, 작성자, 중요도, 진행도, 마감일·D-day |
| 드래그 앤 드롭 | 전환 화면(Transition screen)이 있으면 옮길 때 입력창이 뜸 | **적용.** 입력창 없이 바로 이동, 막히는 이동은 오류 안내 (5.2) |
| 칸별 개수 / WIP 제한 | 칸 머리에 개수, 제한 초과 시 빨간 표시 | 개수는 **적용**, WIP 제한은 선택(Could) |
| 스윔레인 | 담당자, 에픽, 우선순위, 쿼리별로 가로 줄 구분 | **적용.** 없음 / 작성자 / 중요도 |
| 빠른 필터 | "내 이슈만", "최근 업데이트" 등 버튼 토글 | **적용.** 내 업무, 마감 임박, 지연, 중요도, 검색어 |
| 완료 칸 숨김 | Kanban은 기본적으로 오래된 완료 이슈를 보드에서 숨김(기본 2주) | **적용.** 완료·취소는 최근 14일 수정분만 |
| 하위 작업 / 진행률 | 하위 작업 완료 비율로 상위 진행률 표시 | **적용.** 3.4, 5.4 |
| 칸 안 순서(Rank) | 끌어서 우선순위 순서 지정 | **제외.** 순서 칼럼이 없음. 중요도 → 마감일 순 고정 정렬 |
| 백로그·스프린트 | Scrum 전용 | **제외** |
| 카드 상세 패널 | 카드 클릭 시 오른쪽 패널 | 기존 업무 상세 화면으로 이동 |

### 3.2 Jira 요약 (Summary 탭)
| Jira 위젯 | 설명 | 이 앱에 적용 |
|---|---|---|
| 최근 7일 카드 4개 | 완료 / 업데이트 / 생성 / 마감 예정 건수 | **적용** (계산식 5.3) |
| 상태 개요(Status overview) | 상태별 도넛 차트, 가운데 전체 건수 | **적용.** CSS `conic-gradient` 도넛 |
| 최근 활동(Recent activity) | 누가 무엇을 언제 바꿨는지 피드 | **적용.** `TaskHistory` 활용 |
| 우선순위 분석(Priority breakdown) | 우선순위별 막대 | **적용.** 중요도(상/중/하) 막대 |
| 작업 유형(Types of work) | 이슈 유형 비율 | **제외.** 업무 유형 개념 없음 |
| 팀 업무량(Team workload) | 담당자별 할당 비율 | **적용.** 작성자(=담당자)별 미완료 업무 비율 |
| Epic 진행률 | 에픽별 진행 막대 | **대체.** "지연 업무 목록"으로 바꿈 |

> 참고: Jira에는 이슈 내용을 AI로 요약하는 기능도 있으나, LLM 연동은 새 외부 의존성이 필요하므로 이번 범위에서 제외한다.

### 3.3 이 앱과 Jira 개념 대응
| Jira | taskhistory |
|---|---|
| Project / Board | Team (일반 회원은 자기 팀, 관리자는 팀 선택 또는 전체) |
| Issue | Task |
| Status | `TaskStatus` (WAITING, IN_PROGRESS, ON_HOLD, DONE, CANCELED) |
| Priority | `Importance` (HIGH, MEDIUM, LOW) |
| Assignee | `Task.writer` (작성자 = 담당자) |
| Due date | `Task.dueDate`, `Task.dDay()` |
| Activity / History | `TaskHistory` (숨김 제외) |
| Sub-task / Child work item | `Subtask` (새로 추가, 제목 + 완료 여부) |
| Progress (하위 작업 완료 비율) | `Task.progress` (직접 입력 → 자동 계산으로 변경) |

### 3.4 진행도 방식 차이 (Jira 하위 작업)
| 항목 | Jira | 현재 앱 | 변경 후 |
|---|---|---|---|
| 진행도 입력 | 직접 입력하는 % 칸 없음 | 사용자가 0~100 직접 입력 | **직접 입력 없음** |
| 진행도 계산 | 하위 작업 중 완료된 비율 | 입력값 그대로 | 하위 작업 있음: 완료 비율 / 없음: 진행도 없음, 완료 상태면 100 |
| 하위 작업 | 상위 업무 아래 등록, 각자 상태·담당자 있음 | 없음 | 제목 + 완료 여부만 |
| 하위 작업이 모두 끝나면 | 상위 상태는 그대로 (자동화 규칙을 따로 만들어야 바뀜) | - | 상위 업무를 **자동으로 완료** (현재 앱의 "진행도 100이면 완료" 규칙을 이어감) |

> 이 표의 Jira 동작은 공식 문서로 다시 확인하지 않은 내용이다.

---

## 4. 사용자와 권한

| 기능 | 비회원 | 회원 | 관리자 |
|---|---|---|---|
| 보드·요약 화면 보기 | 로그인 화면으로 이동 | 자기 팀만 | 팀 선택, 기본값 전체 |
| 카드 옮기기 (상태 변경) | - | 자기가 작성한 업무만 | 모든 업무 |
| 카드 클릭 → 업무 상세 | - | 같은 팀 업무 | 모든 업무 |

- 회원이 `team` 파라미터로 다른 팀을 요청하면 무시하고 자기 팀으로 조회한다 (업무 목록과 같은 방식: 서버가 팀을 정함).
- 업무의 팀은 등록 시점에 고정이므로(`Task.team`, `updatable = false`) 팀을 옮긴 회원의 이전 업무는 이전 팀 보드에 남는다. 이는 의도된 동작이다.

---

## 5. 기능 요구사항

우선순위: **M**(Must, 1차 필수) / **S**(Should, 1차 권장) / **C**(Could, 여유 있을 때)

### 5.1 보드 조회

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-BRD-01 | 메뉴에 "보드"를 추가하고 `/board` 화면을 제공한다. | M |
| FR-BRD-02 | 칸은 대기중 → 진행중 → 보류 → 완료 → 취소 순서로 5개 고정이다. | M |
| FR-BRD-03 | 칸 머리에 상태 이름과 카드 개수를 표시한다. | M |
| FR-BRD-04 | 카드에 제목, 작성자 이름, 중요도(상/중/하), 진행도, 마감일, D-day를 표시한다. 하위 작업이 있으면 "하위 작업 2/5"와 진행도 막대를, 없으면 진행도를 표시하지 않는다(완료 칸은 100%). D-day가 `delay`면 기존 `.delay` 스타일(빨간 굵은 글씨)을 쓴다. | M |
| FR-BRD-05 | 삭제된 업무(`deletedAt` 있음)는 표시하지 않는다. | M |
| FR-BRD-06 | 완료·취소 칸은 최근 14일 안에 수정된 업무만 보여 준다. 칸 아래에 "그 이전 업무는 업무 목록에서 확인" 안내와 목록 링크를 둔다. | M |
| FR-BRD-07 | 칸 안 카드는 중요도(상→하), 마감일(빠른 순), 수정일(최신 순) 순서로 정렬한다. | M |
| FR-BRD-08 | 카드를 누르면 업무 상세(`/tasks/{id}`)로 이동한다. | M |
| FR-BRD-09 | 관리자는 팀 선택 상자(전체 + 팀 8개, `/api/teams` 사용)로 보드를 바꿔 볼 수 있다. 회원에게는 팀 선택 상자를 보이지 않는다. | M |
| FR-BRD-10 | 빠른 필터: [내 업무] [마감 임박(D-3 이내)] [지연] 토글 버튼과 중요도 선택, 제목 검색어 입력. 여러 필터는 AND로 적용한다. | S |
| FR-BRD-11 | 스윔레인 선택: 없음(기본) / 작성자별 / 중요도별. 가로 줄마다 이름과 건수를 표시한다. | S |
| FR-BRD-12 | 마지막으로 고른 필터·스윔레인은 브라우저 `localStorage`에 저장하고 다음 방문 때 복원한다. 저장 실패는 무시한다. | C |
| FR-BRD-13 | 칸별 WIP 제한(예: 진행중 5건)을 넘으면 칸 머리를 빨간색으로 표시한다. 제한 값은 JS 상수로 둔다. | C |
| FR-BRD-14 | 업무가 하나도 없으면 칸마다 "업무가 없습니다."를 표시한다. | M |

### 5.2 보드에서 상태 변경 (드래그 앤 드롭)

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-BRD-20 | 작성자·관리자가 옮길 수 있는 카드만 끌 수 있다(`movable=true`). 나머지 카드는 끌 수 없고 커서도 기본 모양이다. | M |
| FR-BRD-21 | HTML5 기본 Drag and Drop API로 구현한다(라이브러리 없음). 끌고 있는 동안 놓을 수 있는 칸을 강조한다. | M |
| FR-BRD-22 | 카드를 다른 칸에 놓으면 기존 `PATCH /api/tasks/{id}`를 호출한다. 새 상태 변경 API는 만들지 않는다. | M |
| FR-BRD-23 | 입력이 필요 없는 이동은 확인창 없이 바로 바꾼다(아래 표). | M |
| FR-BRD-24 | 진행도를 직접 입력하지 않으므로 이동할 때 입력창은 없다. 막히는 이동은 아래 표대로 오류 메시지를 보여 준다. | M |
| FR-BRD-25 | 서버 오류(권한, 규칙 위반, 없음)는 `showError()`로 보여 주고 카드를 원래 칸으로 되돌린다. | M |
| FR-BRD-26 | 성공하면 보드를 다시 불러와 개수·정렬·D-day를 서버 값으로 맞춘다. | M |
| FR-BRD-27 | 같은 칸에 놓으면 아무 요청도 보내지 않는다. | M |
| FR-BRD-28 | 상태 변경은 기존 히스토리 규칙대로 `TaskHistory`에 남는다(STATUS, 자동으로 바뀐 PROGRESS 포함). | M |

**이동별 처리 (5.4 진행도 규칙에서 도출)** — 보내는 값은 모두 `{status}` 하나

| 출발 → 도착 | 하위 작업 없음 | 하위 작업 있음 |
|---|---|---|
| 아무 칸 → 완료 | 이동, 진행도 100 | 모두 완료면 이동. **미완료가 남으면 막음** (`SUBTASKS_NOT_DONE`) |
| 완료 → 완료 외 칸 | 이동, 진행도 없음으로 | 이동, 진행도는 완료 비율 그대로 |
| 그 외 이동 | 이동 | 이동 |

### 5.3 요약

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-SUM-01 | 메뉴에 "요약"을 추가하고 `/summary` 화면을 제공한다. 팀 범위·관리자 팀 선택은 보드와 같다(FR-BRD-09). | M |
| FR-SUM-02 | **최근 7일 카드 4개**를 표시한다. 각 카드는 누르면 해당 조건의 업무 목록으로 이동할 수 있으면 좋다(C). | M |
| FR-SUM-03 | **상태 개요**: 상태별 건수 도넛 차트(CSS `conic-gradient`)와 범례, 가운데에 전체 건수. | M |
| FR-SUM-04 | **중요도 분석**: 미완료 업무(대기중·진행중·보류)의 상/중/하 건수 가로 막대. | M |
| FR-SUM-05 | **팀 업무량**: 작성자별 미완료 업무 건수와 비율(%) 막대. 건수 많은 순. | M |
| FR-SUM-06 | **최근 활동**: 최근 히스토리 20건(숨김 제외). "시각 · 변경자 · 업무 제목 · 변경 내용" 한 줄. 변경 내용 문구는 업무 상세 히스토리와 같다(`진행상태: 진행중 → 완료`). 업무 내용(CONTENT) 변경은 "업무 내용 수정"만 표시. | M |
| FR-SUM-07 | 최근 활동에서 삭제되지 않은 업무는 제목에 상세 링크를 걸고, 삭제된 업무는 링크 없이 "(삭제됨)"을 붙인다. | M |
| FR-SUM-08 | **지연 업무**: 마감일이 지났고 완료·취소가 아닌 업무를 마감일 오래된 순으로 최대 10건, 제목·작성자·마감일·지연 일수 표시. | S |
| FR-SUM-09 | 조회 기간 선택(7 / 14 / 30일). 기본 7일. | C |
| FR-SUM-10 | 업무가 하나도 없으면 각 위젯에 "업무가 없습니다."를 표시한다. 0으로 나누지 않는다. | M |

**지표 계산식** (모두 삭제되지 않은 업무, 조회 팀 범위 기준, 기준 시각 = 서버 현재 시각)

| 지표 | 계산 |
|---|---|
| 생성 | `createdAt >= 지금 - 7일` |
| 업데이트 | `updatedAt >= 지금 - 7일` (생성 포함, Jira와 같음) |
| 완료 | 히스토리 중 `field = STATUS`, `afterValue = 'DONE'`, `createdAt >= 지금 - 7일`, 숨김 제외인 **업무 수(중복 제거)** |
| 마감 예정 | `오늘 <= dueDate <= 오늘 + 7일`, 상태가 완료·취소가 아님 |
| 지연 | `dueDate < 오늘`, 상태가 완료·취소가 아님 (`Task.dDay()`가 `delay`인 업무와 같음) |
| 미완료 | 상태가 대기중·진행중·보류 |

### 5.4 하위 작업과 진행도

**진행도 규칙** (기존 "사용자가 0~100 입력" 규칙을 대체한다)

| 경우 | 진행도 | 화면 표시 |
|---|---|---|
| 하위 작업 없음, 완료가 아님 | 없음 (`null`) | `-` |
| 하위 작업 없음, 완료 | 100 | `100%` |
| 하위 작업 있음 | `완료 하위 작업 수 ÷ 전체 하위 작업 수 × 100` (반올림) | `40% (2/5)` |

**요구사항**

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-SUB-01 | 업무 상세 화면에 하위 작업 목록(체크박스 + 제목)과 추가 입력칸을 둔다. | M |
| FR-SUB-02 | 하위 작업은 제목(필수, 공백 불가, 최대 200자)과 완료 여부만 가진다. 등록 순서대로 표시한다. | M |
| FR-SUB-03 | 하위 작업 추가·완료 체크·체크 해제·제목 수정·삭제는 업무 작성자와 관리자만 할 수 있다. 다른 사람에게는 체크박스를 비활성화하고 버튼을 보이지 않는다. | M |
| FR-SUB-04 | 삭제된 업무, 취소 상태 업무의 하위 작업은 바꿀 수 없다 (`TASK_NOT_FOUND`, `TASK_CANCELED`). | M |
| FR-SUB-05 | 업무 수정 화면과 `PATCH /api/tasks/{id}`에서 진행도 입력을 없앤다. | M |
| FR-SUB-06 | 하위 작업이 바뀔 때마다 진행도를 다시 계산하고, 값이 바뀌면 PROGRESS 히스토리를 남긴다(사유 없음). | M |
| FR-SUB-07 | 하위 작업이 **모두 완료**되면 상위 업무가 대기중·진행중이면 **완료**로 바꾼다. | M |
| FR-SUB-08 | 완료된 업무에 하위 작업을 추가하거나 체크를 해제하면 상위 업무를 **진행중**으로 바꾼다. | M |
| FR-SUB-09 | 대기중 업무의 하위 작업을 처음 완료하면 상위 업무를 **진행중**으로 바꾼다 (기존 "대기중에서 진행도를 올리면 진행중" 규칙을 이어감). | M |
| FR-SUB-10 | 보류·취소 업무는 하위 작업이 바뀌어도 상태를 자동으로 바꾸지 않는다(진행도만 다시 계산). | M |
| FR-SUB-11 | 미완료 하위 작업이 남은 업무는 완료로 바꿀 수 없다(보드 이동, 업무 수정 모두). 오류 `SUBTASKS_NOT_DONE`. | M |
| FR-SUB-12 | 마지막 하위 작업을 삭제하면 진행도는 "없음"이 된다(완료 상태면 100). | M |
| FR-SUB-13 | 하위 작업 추가·완료·해제·삭제를 히스토리에 남긴다. 업무 상세 히스토리에 "하위 작업 추가: API 설계"처럼 표시한다. 제목 수정은 히스토리에 남기지 않는다. | M |
| FR-SUB-14 | 업무 등록 화면에서 하위 작업을 함께 입력할 수 있다. | S |
| FR-SUB-15 | 업무 목록 진행도 칸은 위 화면 표시 규칙을 따른다. | M |

**바뀌는 기존 규칙**
- "진행도를 낮추면 변경 사유 필수"는 사용자가 진행도를 직접 바꾸지 않으므로 없어진다. 사유 필수는 **마감일 변경**에만 남는다. `REASON_REQUIRED` 메시지를 "마감일을 바꿀 때는 변경 사유가 필요합니다."로 바꾼다.
- "진행도 100 ⇔ 완료" 규칙은 "완료면 진행도 100"으로 바뀐다. 하위 작업이 모두 끝난 업무를 사용자가 보류·진행중으로 옮기는 것은 허용한다(진행도 100% 표시).
- `INVALID_PROGRESS_STATUS`는 더 이상 쓰지 않으므로 지운다.

**기존 데이터 처리**
- 기존 업무는 하위 작업이 없으므로 완료 업무는 100, 나머지는 진행도 "없음"으로 바꾼다. 이전 진행도 값은 히스토리에 남아 있다.

---

## 6. API 명세 (초안)

공통: 로그인 필요(없으면 401 `UNAUTHENTICATED`), 오류 형식은 기존 `ErrorResponse { code, message, errors }`.

### 6.1 `GET /api/board` — 보드 조회
| 파라미터 | 타입 | 설명 |
|---|---|---|
| team | Team, 선택 | 관리자만 의미 있음. 없으면 전체. 회원은 무시하고 자기 팀 |
| importance | Importance, 선택 | 중요도 필터 |
| keyword | String, 선택 | 제목 검색 |
| mine | boolean, 선택 | true면 내가 작성한 업무만 |
| due | String, 선택 | `SOON`(D-3 이내) 또는 `DELAY` |

응답 200
```json
{
  "team": "ECM1",
  "columns": [
    {
      "status": "IN_PROGRESS",
      "count": 2,
      "cards": [
        {
          "id": 12, "title": "배치 개선", "progress": 40,
          "subtaskDone": 2, "subtaskTotal": 5,
          "importance": "HIGH", "writer": { "id": 3, "name": "홍길동" },
          "dueDate": "2026-12-01", "dDay": "D-3",
          "updatedAt": "2026-11-27T10:00:00",
          "movable": true
        }
      ]
    }
  ]
}
```
- `columns`는 항상 5개, FR-BRD-02 순서.
- `progress`는 하위 작업이 없고 완료가 아니면 `null`. `subtaskTotal`이 0이면 하위 작업 없음.
- `movable` = 관리자이거나 작성자. 화면 표시용이며 실제 권한 검사는 `PATCH`에서 한다.
- 스윔레인은 화면에서 `cards`를 묶어 그린다(서버 변경 없음).
- 보드는 페이지를 나누지 않는다. 팀당 업무 수가 많아지면 10장 결정 항목 참고.

### 6.2 상태 변경 — 기존 `PATCH /api/tasks/{taskId}` 재사용
요청 본문에서 `progress`를 뺀다(FR-SUB-05). 보드는 `{status}`만 보낸다. 오류는 `FORBIDDEN`, `TASK_NOT_FOUND`, `REASON_REQUIRED`(마감일 변경), `SUBTASKS_NOT_DONE`(새로 추가), `VALIDATION_FAILED`.
`TaskDetailResponse`에 `subtasks: [{ id, title, done }]`를 추가하고, `progress`는 `null`이 될 수 있다(`TaskListResponse`도 같음).

### 6.3 `GET /api/summary` — 요약 조회
| 파라미터 | 타입 | 설명 |
|---|---|---|
| team | Team, 선택 | 6.1과 같음 |
| days | int, 선택 | 7(기본), 14, 30만 허용. 그 외 `VALIDATION_FAILED` (FR-SUM-09 구현 시) |

응답 200
```json
{
  "team": "ECM1",
  "days": 7,
  "recent": { "created": 4, "updated": 11, "completed": 3, "dueSoon": 2 },
  "statusCounts": [ { "status": "WAITING", "count": 5 }, "..." ],
  "importanceCounts": [ { "importance": "HIGH", "count": 2 }, "..." ],
  "workload": [ { "memberId": 3, "name": "홍길동", "count": 4, "percent": 40 } ],
  "activities": [
    {
      "taskId": 12, "taskTitle": "배치 개선", "taskDeleted": false,
      "actorName": "홍길동", "action": "UPDATE", "field": "STATUS",
      "beforeValue": "IN_PROGRESS", "afterValue": "DONE",
      "createdAt": "2026-11-27T10:00:00"
    }
  ],
  "delayed": [ { "id": 7, "title": "문서 정리", "writerName": "김철수", "dueDate": "2026-11-20", "delayDays": 8 } ]
}
```
- `statusCounts`는 5개 상태 모두, `importanceCounts`는 3개 모두 포함(0건도 포함).
- CONTENT 변경 활동은 `beforeValue`/`afterValue`를 `null`로 보낸다(긴 본문 전송 방지).

### 6.4 화면 주소
| 주소 | 뷰 |
|---|---|
| `GET /board` | `board.jsp` |
| `GET /summary` | `summary.jsp` |

### 6.5 하위 작업 API (작성자, 관리자)
| 메서드 · 주소 | 본문 | 응답 |
|---|---|---|
| `POST /api/tasks/{taskId}/subtasks` | `{ "title": "API 설계" }` | 201 `TaskDetailResponse` |
| `PATCH /api/tasks/{taskId}/subtasks/{subtaskId}` | `{ "title"?: "...", "done"?: true }` 보낸 항목만 변경 | 200 `TaskDetailResponse` |
| `DELETE /api/tasks/{taskId}/subtasks/{subtaskId}` | 없음 | 200 `TaskDetailResponse` |

- 응답을 업무 상세 전체로 돌려줘서 화면이 진행도·상태·히스토리를 한 번에 다시 그린다(기존 업무 수정 API와 같은 방식).
- 오류: `FORBIDDEN`, `TASK_NOT_FOUND`, `SUBTASK_NOT_FOUND`(새로 추가, 다른 업무의 하위 작업 id 포함), `TASK_CANCELED`(새로 추가), `VALIDATION_FAILED`.
- `POST /api/tasks`(업무 등록)에 `subtasks: ["제목", ...]`를 선택 항목으로 추가한다(FR-SUB-14).

---

## 7. 화면 설계

### 7.1 보드 (`/board`)
```
[nav: 업무 목록 | 보드 | 요약 | 업무 등록 | 마이페이지 ...]
업무 보드                                  [팀: 전체 ▼](관리자만)
[검색어____] [중요도 전체▼] [내 업무] [마감 임박] [지연]   스윔레인 [없음▼]
┌ 대기중 3 ──┐┌ 진행중 2 ──┐┌ 보류 0 ──┐┌ 완료 1 ───┐┌ 취소 0 ──┐
│┌─────────┐││┌─────────┐││업무가     ││┌─────────┐││업무가    │
││배치 개선 ││││...      │││없습니다.  │││...      │││없습니다. │
││상 · 홍길동│││         │││           │││         │││          │
││▓▓▓░░ 40% ││││         │││           │││         │││          │
││12-01 D-3 ││││         │││           │││         │││          │
│└─────────┘││└─────────┘││           ││└─────────┘││          │
└───────────┘└───────────┘└───────────┘│14일 이전은 업무 목록에서 │
```
- 칸은 가로로 나란히(`display: flex`), 화면이 좁으면 가로 스크롤.
- 스타일은 `head.jsp` 공통 스타일을 해치지 않도록 화면 JSP 안 `<style>`에 둔다.

### 7.2 요약 (`/summary`)
```
업무 요약                                  [팀: 전체 ▼](관리자만)
┌ 완료 3 ┐┌ 업데이트 11 ┐┌ 생성 4 ┐┌ 마감 예정 2 ┐   (최근 7일)
┌ 상태 개요 ──────────┐┌ 최근 활동 ─────────────────────────┐
│   (도넛)  ■대기중 5 ││11-27 10:00 홍길동 · 배치 개선      │
│    15     ■진행중 6 ││  진행상태: 진행중 → 완료           │
│           ■ ...     ││...                                 │
├ 중요도 (미완료) ────┤└────────────────────────────────────┘
│상 ▓▓▓▓ 2  중 ...    │┌ 팀 업무량 (미완료) ────────────────┐
└─────────────────────┘│홍길동 ▓▓▓▓▓▓ 4 (40%)              │
┌ 지연 업무 ──────────────────────────────────────────────────┐
```

---

## 8. 비기능 요구사항

| ID | 요구사항 |
|---|---|
| NFR-01 | 새 라이브러리(Maven 의존성, CDN 스크립트 포함)를 추가하지 않는다. |
| NFR-02 | DB 스키마 변경은 9.3에 적은 것만 한다. 운영 DDL을 코드 배포 전에 먼저 실행한다(`validate` 때문에 순서가 바뀌면 서버가 시작되지 않음). |
| NFR-03 | 보드·요약 API는 팀당 업무 500건 기준 1초 안에 응답한다. N+1 조회를 만들지 않는다(작성자는 `join fetch`, 집계는 `group by`). |
| NFR-04 | 화면에 넣는 모든 사용자 입력 값은 `esc()`로 처리한다(XSS 방지). |
| NFR-05 | 권한은 서버에서 검사한다. 화면의 `movable`, 팀 선택 상자 숨김은 표시용이다. |
| NFR-06 | 최신 Chrome·Edge에서 동작한다(HTML5 DnD, `conic-gradient`). |
| NFR-07 | 2장 코딩·주석 스타일을 따른다. 코드 주석에 요구사항 번호를 쓰지 않는다. |
| NFR-08 | 동시에 같은 업무를 바꾸면 마지막 요청이 반영된다(기존과 같음, 낙관적 잠금 없음). 이동 후 보드를 다시 불러와 최신 값을 보여 준다. |

---

## 9. 설계와 구현 계획

### 9.1 추가·변경 파일
| 구분 | 파일 | 내용 |
|---|---|---|
| 새 파일 | `controller/api/BoardApiController.java` | `GET /api/board` |
| 새 파일 | `controller/api/SummaryApiController.java` | `GET /api/summary` |
| 새 파일 | `controller/page/BoardPageController.java` | `/board`, `/summary` 뷰 반환 |
| 새 파일 | `service/BoardService.java` | 팀 결정, 조회, 칸별 묶기, `movable` 계산 |
| 새 파일 | `service/SummaryService.java` | 지표 계산 |
| 새 파일 | `dto/request/BoardSearchCondition.java` | record (team, importance, keyword, mine, due) |
| 새 파일 | `dto/response/BoardResponse.java` | record + 안쪽 record `Column`, `Card` (`TaskDetailResponse` 방식) |
| 새 파일 | `dto/response/SummaryResponse.java` | record + 안쪽 record `Recent`, `StatusCount`, `ImportanceCount`, `Workload`, `Activity`, `Delayed` |
| 변경 | `repository/TaskRepository.java` | 보드 조회, 상태·중요도·작성자별 집계, 기간 건수 쿼리 추가 |
| 변경 | `repository/TaskHistoryRepository.java` | 최근 활동, 최근 완료 업무 수 쿼리 추가 |
| 새 파일 | `WEB-INF/views/board.jsp`, `summary.jsp` | 화면 |
| 새 파일 | `static/js/board.js`, `summary.js` | 화면 JS |
| 변경 | `WEB-INF/views/common/nav.jsp` | "보드", "요약" 메뉴 |
| 변경 | `static/js/common.js` | 히스토리 문구 함수(`historyText`, `valueText`)를 `task-detail.js`에서 옮겨 공용화 (요약 최근 활동에서 재사용). 진행도 표시 함수 추가(`null`이면 `-`), `LABELS.field`에 하위 작업 항목 추가 |
| 새 파일 | `domain/Subtask.java` | 엔티티 (`task` ManyToOne LAZY, `title`, `done`, `createdAt`). `TaskHistory`처럼 `Task`가 아닌 하위 작업 쪽에서만 참조한다 |
| 새 파일 | `repository/SubtaskRepository.java` | 업무별 목록, 업무별 전체·완료 건수 |
| 새 파일 | `service/SubtaskService.java` | 추가·수정·삭제 → `Task.recalculateProgress()` 호출 → 히스토리 저장 |
| 새 파일 | `controller/api/SubtaskApiController.java` | 6.5 API |
| 새 파일 | `dto/request/SubtaskCreateRequest.java`, `SubtaskUpdateRequest.java` | record |
| 변경 | `domain/Task.java` | `progress`를 `Integer`(NULL 허용)로. `update()`에서 진행도 인자 제거, 완료 시 100·완료 해제 시 하위 작업 기준 재계산, 미완료 하위 작업 있으면 완료 금지. `recalculateProgress(int total, int done)` 추가 — 바뀐 항목을 `List<FieldChange>`로 돌려줌(기존 `update()`와 같은 방식) |
| 변경 | `domain/HistoryField.java` | `SUBTASK_ADD`, `SUBTASK_DONE`, `SUBTASK_UNDONE`, `SUBTASK_DELETE` 추가 (값 칼럼에 하위 작업 제목) |
| 변경 | `common/ErrorCode.java` | `SUBTASKS_NOT_DONE`, `SUBTASK_NOT_FOUND`, `TASK_CANCELED` 추가, `INVALID_PROGRESS_STATUS` 제거, `REASON_REQUIRED` 메시지 변경 |
| 변경 | `dto/request/TaskUpdateRequest.java`, `TaskCreateRequest.java` | 수정에서 `progress` 제거, 등록에 `subtasks` 추가 |
| 변경 | `dto/response/TaskDetailResponse.java`, `TaskListResponse.java` | `progress` `Integer`, 상세에 `subtasks` 추가 |
| 변경 | `service/TaskService.java` | 등록 시 하위 작업 저장, 수정 시 하위 작업 건수를 `Task.update()`에 전달 |
| 변경 | `tasks/form.jsp`, `task-form.js` | 진행도 입력 제거, 등록 화면에 하위 작업 입력 |
| 변경 | `tasks/detail.jsp`, `task-detail.js` | 하위 작업 목록·체크·추가·삭제 |
| 변경 | `task-list.js` | 진행도 `null` 표시 |

> 팀 결정 로직(관리자면 요청 팀 또는 전체, 회원이면 자기 팀)은 `TaskService.list`, `BoardService`, `SummaryService`에서 같다. 세 곳에 복사하지 않도록 작은 공통 메서드로 뺀다(위치는 구현 시 `Member`의 메서드 또는 service 내부 메서드 중 택1).

### 9.2 쿼리 방향 (기존 스타일)
```java
// 보드: 삭제 제외, 팀·필터, 완료·취소는 기준일 이후 수정분만
@Query("""
        select t from Task t join fetch t.writer m
        where t.deletedAt is null
          and (:team is null or t.team = :team)
          and (:importance is null or t.importance = :importance)
          and (:title is null or t.title like concat('%', :title, '%'))
          and (:writerId is null or m.id = :writerId)
          and (t.status not in :closedStatuses or t.updatedAt >= :closedSince)
        """)
List<Task> findForBoard(...);

// 상태별 건수
@Query("""
        select new com.inzent.taskhistory.dto.response.SummaryResponse$StatusCount(t.status, count(t))
        from Task t
        where t.deletedAt is null and (:team is null or t.team = :team)
        group by t.status
        """)
List<SummaryResponse.StatusCount> countByStatus(@Param("team") Team team);
```
- 마감 임박·지연(`due`) 필터는 `dueDate` 범위 조건으로 쿼리에 넣는다.
- 정렬(FR-BRD-07)은 중요도 enum 순서가 문자열 정렬과 다르므로 서비스에서 `Comparator`로 정렬하거나 JPQL `case when`으로 정렬한다.

### 9.3 DB 변경 (코드 배포 전에 실행)
```sql
-- 1. 하위 작업 테이블
CREATE TABLE subtasks (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    task_id    BIGINT       NOT NULL,
    title      VARCHAR(200) NOT NULL,
    is_done    ENUM('Y','N') NOT NULL DEFAULT 'N',
    created_at DATETIME(6)  NOT NULL,
    CONSTRAINT fk_subtasks_task FOREIGN KEY (task_id) REFERENCES tasks (id),
    INDEX idx_subtasks_task (task_id)
);

-- 2. 진행도 NULL 허용 + 기존 데이터 정리 (완료는 100, 나머지는 없음)
ALTER TABLE tasks MODIFY progress TINYINT NULL;
UPDATE tasks SET progress = CASE WHEN status = 'DONE' THEN 100 ELSE NULL END;

-- 3. task_histories.field가 MySQL ENUM이면 새 값 추가 (VARCHAR면 생략)
-- ALTER TABLE task_histories MODIFY field ENUM('TITLE','CONTENT','IMPORTANCE','DUE_DATE','PROGRESS','STATUS',
--     'SUBTASK_ADD','SUBTASK_DONE','SUBTASK_UNDONE','SUBTASK_DELETE');

-- 4. 조회 성능 (권장)
CREATE INDEX idx_tasks_team_deleted_status ON tasks (team, deleted_at, status);
CREATE INDEX idx_task_histories_created_at ON task_histories (created_at);
```
- 완료 여부는 기존 `is_admin`, `is_hidden`과 같이 `ENUM('Y','N')` + `YesNoConverter`로 맞춘다.
- 실제 칼럼 타입(`created_at` 정밀도, `field` 타입)은 운영 DDL을 보고 맞춘다. 저장소에 DDL 파일이 없다.
- 하위 작업 삭제는 실제 삭제(DELETE)로 한다. 기록은 히스토리 `SUBTASK_DELETE`에 제목으로 남는다.

### 9.4 단계별 작업 (커밋 단위)
| 단계 | 작업 | 완료 기준 |
|---|---|---|
| 0 | 10장 결정 사항 확정, 운영 DDL 확인 | 명세서 갱신 |
| 1 | `- 진행도 자동 계산 전환` : DDL 1~3, `Task` 진행도 규칙 변경, 수정 화면 진행도 입력 제거, 목록 표시 | FR-SUB-05, 11, 12, 15 |
| 2 | `- 하위 작업` : 엔티티·API·상세 화면, 자동 상태 변경, 히스토리 | FR-SUB-01~04, 06~10, 13 |
| 3 | `- 업무 등록 하위 작업 입력` | FR-SUB-14 |
| 4 | `- 보드 조회` : 보드 API·화면(읽기 전용), 메뉴 | FR-BRD-01~09, 14 |
| 5 | `- 보드 상태 변경` : 드래그 앤 드롭, 되돌리기 | FR-BRD-20~28 |
| 6 | `- 보드 필터, 스윔레인` | FR-BRD-10, 11 |
| 7 | `- 요약 조회` : 요약 API·화면, 히스토리 문구 공용화 | FR-SUM-01~07, 10 |
| 8 | `- 지연 업무, 인덱스` | FR-SUM-08, DDL 4 |
| 9 | (Could) 기간 선택, WIP 제한, 필터 저장 | FR-SUM-09, FR-BRD-12, 13 |
| 10 | 11장 시나리오로 수동 확인 | 전 항목 통과 |

> 하위 작업을 보드보다 먼저 하는 이유: 보드 카드와 이동 규칙이 새 진행도 규칙에 의존한다.

---

## 10. 결정 필요 사항

| # | 질문 | 제안(기본값) |
|---|---|---|
| D1 | 관리자의 보드·요약 기본 범위는 전체 팀인가, 관리자 본인 팀인가? | 업무 목록과 같게 **전체** |
| D2 | 완료·취소 칸을 몇 일치까지 보여 줄까? | **14일** (Jira 기본 2주) |
| ~~D3~~ | ~~완료 → 다른 칸 이동 시 진행도 기본값~~ | 진행도 직접 입력이 없어져 필요 없음 |
| D8 | 하위 작업이 모두 완료되면 상위 업무를 자동 완료할까? | **자동 완료** (FR-SUB-07, 기존 규칙과 맞춤. Jira는 자동 완료 안 함) |
| D9 | 미완료 하위 작업이 남은 업무를 완료로 옮기면? | **막고 안내** (FR-SUB-11) |
| D10 | 취소된 업무의 하위 작업을 바꿀 수 있게 할까? | **못 바꿈** (FR-SUB-04) |
| D11 | 하위 작업 삭제는 실제 삭제인가, 숨김(소프트 삭제)인가? | **실제 삭제 + 히스토리 기록** |
| D4 | "최근 완료" 집계에서 숨김 처리된 히스토리를 셀까? | **세지 않음** (화면에 보이는 이력 기준) |
| D5 | 중요도 분석·팀 업무량 기준은 미완료만인가, 전체인가? | **미완료만** (Jira는 전체지만 현재 부담을 보기에 적합) |
| D6 | 팀 업무가 수백 건 이상이면 보드에 상한을 둘까? | 1차는 상한 없음. 칸당 100건 넘으면 "더 보기" 추가 검토 |
| D7 | 테스트 코드를 이번에 도입할까? (현재 테스트 없음) | 이번에는 도입하지 않고 11장 수동 시나리오로 확인 |

---

## 11. 확인 시나리오 (수동)

| # | 시나리오 | 기대 결과 |
|---|---|---|
| T1 | 회원 A(ECM1)가 `/board` 접속 | ECM1 업무만, 5칸, 칸별 개수 맞음 |
| T2 | 회원 A가 `/api/board?team=DB1` 호출 | ECM1 업무만 반환 |
| T3 | 관리자가 팀 선택 상자에서 DB1 선택 | DB1 업무만 표시 |
| T4 | 로그아웃 상태로 `/board`, `/api/board` | 로그인 화면 이동 / 401 |
| T5 | A가 자기 업무(대기중, 하위 작업 없음)를 진행중으로 끌기 | 바로 이동, 진행도 `-`, 히스토리에 STATUS 1건 |
| T6 | A가 하위 작업 없는 진행중 업무를 완료로 끌기 | 완료 칸, 진행도 100, 히스토리 STATUS·PROGRESS 2건 |
| T7 | A가 하위 작업 2/5인 업무를 완료로 끌기 | `SUBTASKS_NOT_DONE` 메시지, 원래 칸으로 복귀 |
| T8 | A가 하위 작업 없는 완료 업무를 진행중으로 끌기 | 진행중 칸, 진행도 `-`, 입력창 없음 |
| T9 | A가 같은 팀 B의 카드 끌기 시도 | 끌리지 않음. API 직접 호출 시 403 |
| T10 | 15일 전에 완료된 업무 | 완료 칸에 없음, 업무 목록에는 있음 |
| T11 | 삭제된 업무 | 보드·요약 건수·지연 목록에 없음. 최근 활동에는 "(삭제됨)", 링크 없음 |
| T12 | 업무 0건인 팀 요약 | 모든 위젯 "업무가 없습니다.", 오류 없음 |
| T13 | 최근 7일 카드 | 계산식(5.3)대로 직접 센 값과 같음 |
| T14 | 제목에 `<script>` 포함 업무 | 보드·요약 모두 글자로만 표시 |
| T15 | 기존 업무 목록·상세·수정·삭제 | 진행도 입력이 없어진 것 외에는 이전과 같음 (회귀 없음) |
| T16 | DDL 실행 후 기존 데이터 | 완료 업무는 100, 나머지는 `-` |
| T17 | 대기중 업무에 하위 작업 3개 추가 | 진행도 0% (0/3), 상태 대기중 그대로 |
| T18 | T17에서 1개 완료 | 33% (1/3), 상태 진행중, 히스토리 SUBTASK_DONE·PROGRESS·STATUS |
| T19 | 나머지 2개 완료 | 100%, 상태 완료 |
| T20 | 완료 업무에 하위 작업 1개 추가 | 75% (3/4), 상태 진행중 |
| T21 | 하위 작업을 모두 삭제 | 진행도 `-` (완료 상태였으면 100) |
| T22 | 보류 업무의 하위 작업 모두 완료 | 100%, 상태 보류 그대로 |
| T23 | 같은 팀 B가 A 업무의 하위 작업 체크 시도 | 체크박스 비활성화. API 직접 호출 시 403 |
| T24 | 다른 업무의 하위 작업 id로 `PATCH` 호출 | 404 `SUBTASK_NOT_FOUND` |
| T25 | 마감일 변경 시 사유 없이 저장 | `REASON_REQUIRED` (새 메시지) |
