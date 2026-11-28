# 스페이스 · 보드 · 요약 · 하위 작업 요구사항 명세서

| 항목 | 내용 |
|---|---|
| 대상 시스템 | taskhistory (업무 이력 관리) |
| 변경 내용 | 팀을 **스페이스**로 대체(만든 사람이 이메일로 초대·내보내기), 이메일 로그인, 관리자·요청 기능 제거, **에픽 → 업무 → 하위 작업** 3단계, 업무·하위 작업 담당자, 진행도 자동 계산, 업무 보드(Jira Board 방식), 요약(Jira Summary 방식), 주간보고 |
| 작성일 | 2026-11-28 |
| 상태 | 확정본 (구현 시작 가능) |

---

## 1. 목적과 범위

### 1.1 목적
- **스페이스**: 팀을 없애고, 한 사람이 스페이스를 만들어 같이 일할 사람을 이메일로 초대한다. 업무는 스페이스에 속하고 스페이스 멤버만 본다. 여러 팀이 함께 하는 일도 스페이스 하나로 처리한다.
- **회원 간소화**: 이름·이메일·비밀번호로 가입하고 이메일로 로그인한다. 권한을 주고받는 절차(관리자, 요청·승인)를 없앤다.
- **에픽 · 하위 작업**: 업무를 묶는 주제인 에픽(필수)을 두고, 업무 아래에 하위 작업을 둔다. 진행도는 직접 입력하지 않고 하위 작업 완료 비율로 계산한다.
- **담당자**: 작성자와 담당자를 나눈다. 업무와 하위 작업마다 담당자가 있다(필수, 기본값 있음, 바꿀 수 있음).
- **보드**: 진행상태별 칸에 업무 카드를 늘어놓고 끌어서 상태를 바꾼다.
- **요약**: 스페이스 업무 현황을 한 화면에서 본다.

### 1.2 범위
| 포함 | 제외 |
|---|---|
| 스페이스 만들기·이름 변경·주인 넘기기·나가기, 이메일로 초대, 내보내기 | 초대 수락 절차(초대하면 바로 멤버), 스페이스별 세부 권한 설정 |
| 이메일 로그인, 이름·이메일·비밀번호 가입 | 이메일 인증(보류), 비밀번호 찾기(메일 발송) |
| 에픽 등록·검색·수정·삭제, 업무의 에픽 선택(필수) | 에픽의 담당자·상태·기간 |
| 하위 작업 등록·완료 체크·삭제, 진행도 자동 계산 | 하위 작업의 마감일·상태 |
| 업무·하위 작업 담당자 (필수, 수정 가능) | 담당자 여러 명 |
| 상태 칸 보드, 드래그로 상태 변경, 빠른 필터, 스윔레인 | 스프린트, 백로그, 에픽, 칸 안 순서 바꾸기(Rank) |
| 스페이스 요약 대시보드 | AI 요약(LLM 연동), 실시간 갱신(WebSocket) |
| **제거**: 팀, 사원번호, 시스템 관리자, 요청 기능 전체(관리자 권한·팀 변경·히스토리 삭제 요청), 계정 잠금 해제 화면, 업무 상태 보류·취소, 소프트 삭제 | |

### 1.3 반드시 지킬 원칙
1. **기술 스택은 바꾸지 않는다.** 새 라이브러리를 추가하지 않는다(차트·드래그·메일 라이브러리 포함).
2. **DB 변경은 9.3에 적은 것만 한다.** `hbm2ddl.auto=validate`이므로 운영 DDL·데이터 이전 SQL을 코드 배포 직전에 실행한다.
3. **업무 변경 규칙은 `Task` 엔티티에만 둔다.** 보드에서 상태를 바꿔도 `PATCH /api/tasks/{id}`를 호출하고, 하위 작업이 바뀌어도 진행도·상태 계산은 `Task` 메서드가 한다. 히스토리는 같은 트랜잭션에서 남긴다.
4. **스페이스 권한 검사는 한 곳에 모은다.** "멤버인가", "주인인가"를 서비스마다 따로 쓰지 않는다(9.2).

---

## 2. 현재 앱 분석

### 2.1 기술 스택
| 구분 | 사용 기술 |
|---|---|
| 언어 | Java 25 |
| 프레임워크 | Spring MVC 7 (Spring Boot 미사용, Boot BOM 4.1.3은 버전 관리만), `@EnableWebMvc` + Java Config |
| 배포 | WAR (`ROOT.war`), 외부 Tomcat |
| 화면 | JSP + JSTL, 순수 JavaScript (`fetch`, 템플릿 문자열), 라이브러리 없음 |
| 데이터 | Spring Data JPA, Hibernate, HikariCP, MySQL (`hbm2ddl.auto=validate`) |
| JSON | Jackson 3 (`tools.jackson`) |
| 검증·보안 | Hibernate Validator, BCrypt(spring-security-crypto), 세션 로그인 + `LoginCheckInterceptor` |
| 로그 | Logback (Tomcat logs, 30일 보관) |
| 테스트 | 테스트 코드 없음 |

### 2.2 패키지 구조
```
com.inzent.taskhistory
├── config            RootConfig, JpaConfig, WebConfig, WebAppInitializer
├── common            ErrorCode, BusinessException, GlobalExceptionHandler, PageResponse, LoginCheckInterceptor, PasswordPolicy
├── domain            엔티티 + enum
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
| 엔티티 | `@Getter`, `@NoArgsConstructor(access = PROTECTED)`, setter 없음, 업무 규칙은 엔티티 메서드, 연관관계는 `ManyToOne(LAZY)` 한쪽만 | `Task.update()`, `TaskHistory` |
| Y/N 칼럼 | `@Convert(converter = YesNoConverter.class)` + `ENUM('Y','N')` | `TaskHistory.hidden` |
| DTO | `record`. 응답은 `static from(...)` / `of(...)`, 날짜는 `@JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")`, 묶음은 안쪽 record | `TaskDetailResponse` |
| 조회 쿼리 | `@Query` JPQL 텍스트 블록, 선택 조건은 `(:값 is null or ...)`, 함께 쓰는 연관은 `join fetch` | `TaskRepository.search` |
| 반복 | 스트림보다 `for` + `new ArrayList<>()` | `TaskService.list` |
| 서비스 | 조회는 `@Transactional(readOnly = true)`, 없으면 `orElse(null)` 후 `BusinessException(ErrorCode.X)` | `TaskService.findTask` |
| 컨트롤러 | 로그인 회원은 `@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember`, 메서드 위에 `// 기능 (권한)` | `TaskApiController` |
| 오류 | `ErrorCode` enum, 메시지는 사용자용 한국어 문장 | `ErrorCode` |
| JS | `api()`, `showError()`, `esc()`, `label()`, `fmt()` 공통 함수, 화면별 JS 1개, 사용자 값은 항상 `esc()` | `task-list.js` |
| JSP | `head.jsp`, `nav.jsp` include, 화면 JS는 `<body>` 끝에서 로드 | `tasks/list.jsp` |
| 커밋 | `- 기능 설명` 형식의 한국어 한 줄 | `git log` |

### 2.4 주석 스타일
- 한국어 `//` 한 줄 주석. **무엇을/왜** 하는지 짧게. 예: `// 관리자는 전체 팀(null), 일반 회원은 자기 팀만`
- 메서드 위에 기능 이름 한 줄. 예: `// 업무 목록`, `// 업무 삭제 (소프트 삭제)`
- 긴 메서드 안에서는 단계 번호. 예: `// 1. 데이터 정합성 맞추기`
- 경우 나누기는 조건 위에 한 줄. 예: `// 완료로 바꾸고 진행도를 수정안한 경우 - 진행도 100으로 변경`
- Javadoc(`/** */`)은 설명이 두 줄 이상 필요한 복잡한 메서드에만 (`Task.update`).
- 설정·어노테이션 옆에는 끝 주석. 예: `@EnableTransactionManagement // @Transactional 동작`
- JSP·XML은 `<!-- -->`, JS도 같은 한국어 한 줄 주석.
- **요구사항 번호(FR-xx 등)는 코드 주석에 쓰지 않는다** (커밋 `70dd126`에서 제거한 규칙).

### 2.5 지금 회원·권한 구조 (바뀌기 전)
- 회원가입: 사원번호, 비밀번호, 이름, 이메일, 팀. 로그인은 사원번호.
- 권한: 같은 팀이면 업무 보기, 수정·삭제는 작성자·관리자(`is_admin`). 관리자는 전체 팀을 본다.
- 요청: 관리자 권한 부여·해제, 팀 변경, 히스토리 삭제 → 관리자가 승인·거절.
- 첫 관리자를 만드는 기능은 없다(DB에서 직접 `is_admin='Y'`).
- 업무의 팀은 등록 시점에 고정이라, 팀을 옮긴 작성자는 자기 업무를 볼 수 없게 된다.

---

## 3. Jira 기능 분석

> 3.1~3.3은 Jira에 대한 기존 지식으로 정리했고, 3.4는 Atlassian 공식 문서로 확인했다(출처는 3.6).

### 3.1 Jira 보드 (Kanban / Scrum Board)
| Jira 기능 | 설명 | 이 앱에 적용 |
|---|---|---|
| 칸(Column) | 칸 하나가 하나 이상의 상태에 연결. 카드를 옮기면 상태 전환. 기본 칸: Scrum은 To Do / In Progress / Done, Kanban은 Backlog / Selected for Development / In Progress / Done | **적용.** Scrum 기본 칸처럼 3칸(대기 / 진행 중 / 완료). 업무 상태도 3개로 줄여 칸과 1:1 |
| 카드 | 키, 요약, 담당자, 우선순위, 기한 등 | **적용.** 제목, 작성자, 중요도, 진행도·하위 작업 수, 마감일·D-day |
| 드래그 앤 드롭 | 전환 화면이 있으면 옮길 때 입력창이 뜸 | **적용.** 입력창 없이 바로 이동, 막히는 이동은 오류 안내 |
| 칸별 개수 / WIP 제한 | 칸 머리에 개수, 제한 초과 시 빨간 표시 | 개수는 **적용**, WIP 제한은 선택(Could) |
| 스윔레인 | 담당자, 에픽, 우선순위별 가로 줄 | **적용.** 없음 / 작성자 / 중요도 |
| 빠른 필터 | "내 이슈만" 등 토글 | **적용.** 내 업무, 마감 임박, 지연, 중요도, 검색어 |
| 완료 칸 숨김 | Kanban은 오래된 완료 이슈를 보드에서 숨김 | **적용.** 완료는 최근 14일 수정분만 |
| 칸 안 순서(Rank) | 끌어서 순서 지정 | **제외.** 중요도 → 마감일 순 고정 정렬 |
| 백로그·스프린트 | Scrum 전용 | **제외** |

### 3.2 Jira 요약 (Summary 탭)
> 공식 문서([What is the summary view?](https://support.atlassian.com/jira-software-cloud/docs/what-is-the-summary-view/))와 실제 Jira 요약 화면 캡처를 기준으로 정리했다.

**배치**: 맨 위 카드 4개 한 줄 → 아래 2열 카드 격자 3줄. 카드마다 제목 + 한 줄 설명 + 링크.

| Jira 카드 | 화면에 보이는 것 | 이 앱에 적용 |
|---|---|---|
| 맨 위 카드 4개 | 아이콘 + "1개 완료함 / 6개 업데이트함 / 6개 만듦 / 0개 마감 예정", 아래 "지난 7일"·"다음 7일 이내" | **적용.** 같은 문구와 배치 |
| 상태 개요 | 도넛, 가운데 "6 총 업무 항목 수", 오른쪽 상태별 범례·건수, [모든 업무 항목 보기] 링크 | **적용.** 상태 3개 |
| 최근 활동 | 날짜 묶음("오늘"), "OOO님이 [업무]의 'status' 필드를 업데이트했습니다" + 업무 칩 + 상태 배지 + "12분 전", 카드 안 스크롤, 펼치기 버튼 | **적용.** `TaskHistory`로 같은 형태 |
| 우선순위 분석 | 세로 막대: Highest / High / Medium / Low / Lowest / 없음 | **제외** |
| 업무 유형 | 유형별(Subtask, 스토리, 작업, 에픽) 가로 막대 + % | **제외.** 업무 유형 개념 없음 |
| 팀 워크로드 | 담당자별 가로 막대 + %, "할당되지 않음" 줄 포함 | **적용.** 업무 담당자별(담당자 필수라 "할당되지 않음" 없음) |
| Epic 진행률 | 에픽별 진행 막대. 에픽이 없으면 빈 화면 안내 | **대체.** 같은 자리에 **주간보고 작성**(이 앱에서 새로 만드는 기능, Jira에는 없음) |

- Jira는 하위 작업(Subtask)도 업무 항목으로 세지만, 이 앱의 하위 작업은 상태가 없으므로 상태 개요·업무량에는 업무만 센다.
- Atlassian 문서에 따르면 새 요약 화면은 베타이고, 차트 위젯은 보고서(Reports)로 옮겨 가는 중이다.

### 3.3 Jira 하위 작업과 진행도
| 항목 | Jira | 현재 앱 | 변경 후 |
|---|---|---|---|
| 진행도 입력 | 직접 입력하는 % 칸 없음 | 0~100 직접 입력 | **직접 입력 없음** |
| 진행도 계산 | 하위 작업 중 완료 비율 | 입력값 그대로 | 하위 작업 있음: 완료 비율 / 없음: 진행도 없음, 완료면 100 |
| 하위 작업 | 각자 상태·담당자 있음 | 없음 | 제목 + 완료 여부만 |
| 하위 작업이 모두 끝나면 | 상위 상태는 그대로 (자동화 규칙 필요) | - | 상위 업무 **자동 완료** (현재 앱의 "진행도 100이면 완료" 규칙을 이어감) |

### 3.4 Jira 권한 구조
**접근 수준 (팀 관리형 스페이스)**
| 수준 | 보기 | 등록·수정 |
|---|---|---|
| Open | 사이트 사용자 누구나 | 누구나 (Member 역할) |
| Limited | 누구나 보기·댓글 | 못 함 (Viewer 역할) |
| Private | Jira 관리자와 추가된 사람만 | 추가된 사람만 |

- 회사 관리형 프로젝트는 "보기", "이슈 등록" 같은 권한을 권한 묶음(Permission scheme)으로 그룹·프로젝트 역할·개인에게 준다.

**관리자 단계**
| 관리자 | 하는 일 | 누가 되나 |
|---|---|---|
| 조직 관리자 | 최상위 관리자. 사이트 관리자 지정·해제 | 조직을 처음 만든 사람이 자동으로 된다 |
| 사이트 관리자 | 사이트 사용자·앱 관리 | 조직 관리자가 지정 |
| Jira 관리자 | Jira 설정, 권한 묶음 | `jira-admins` 그룹에 추가 |
| 스페이스(프로젝트) 관리자 | 접근 수준, 멤버, 역할 | 스페이스 역할로 지정 |

**이 앱에 적용**: Private 스페이스 방식만 쓴다. 스페이스를 만든 사람이 곧 스페이스 관리자이고, 그 위의 관리자 단계(조직·사이트·Jira 관리자)는 두지 않는다. 권한을 요청하고 승인받는 절차도 Jira처럼 없다.

### 3.5 개념 대응
| Jira | taskhistory (변경 후) |
|---|---|
| Space / Project | `Space` |
| Space admin | 스페이스 주인 (만든 사람, 넘길 수 있음) |
| Space member | `SpaceMember` |
| Issue | `Task` |
| Sub-task | `Subtask` |
| Status | `TaskStatus` (WAITING, IN_PROGRESS, DONE) — 보류·취소 제거 |
| Delete work items | 영구 삭제(업무·하위 작업·히스토리). 상태와 상관없이 스페이스 멤버 누구나 삭제, 삭제 기록을 남김 (Jira도 권한만 보고 상태는 보지 않음) |
| Priority | `Importance` (HIGH, MEDIUM, LOW) |
| Epic | `Epic` (주제. 담당자 없음) |
| Reporter | `Task.writer` (작성자, 바뀌지 않음) |
| Assignee | `Task.assignee`, `Subtask.assignee` (담당자) |
| Due date | `Task.dueDate`, `Task.dDay()` |
| History | `TaskHistory` |

### 3.6 출처 (3.4)
- [Manage how people and agents access your team-managed space](https://support.atlassian.com/jira-software-cloud/docs/manage-how-people-access-your-team-managed-project/)
- [Team-managed space permissions](https://support.atlassian.com/jira-software-cloud/docs/next-gen-permissions/)
- [JIRA Permissions General Overview](https://support.atlassian.com/jira/kb/jira-permissions-general-overview/)
- [What are the different types of admin roles?](https://support.atlassian.com/user-management/docs/what-are-the-different-types-of-admin-roles/)
- [Create an Atlassian organization](https://support.atlassian.com/organization-administration/docs/get-started-with-an-atlassian-organization/)

---

## 4. 사용자와 권한

시스템 관리자는 없다. 권한은 **스페이스마다** 정해진다.

| 기능 | 비회원 | 스페이스 밖 회원 | 스페이스 멤버 | 스페이스 주인 |
|---|---|---|---|---|
| 회원가입·로그인 | O | - | - | - |
| 스페이스 만들기 | - | O | O | O |
| 스페이스 업무·보드·요약 보기 | - | X (403) | O | O |
| 에픽 등록·수정·삭제 | - | X | O | O |
| 업무 등록·수정·삭제, 하위 작업, 담당자 변경, 보드 이동 | - | X | O | O |
| 멤버 초대·내보내기 | - | X | X | O |
| 스페이스 이름 변경, 주인 넘기기 | - | X | X | O |
| 스페이스 나가기 | - | - | O | 주인을 넘긴 뒤에만 |

- 주인도 멤버 목록에 들어 있다(멤버 테이블에 주인 행이 있음).
- 스페이스 밖 회원이 업무 주소를 직접 열면 403 `FORBIDDEN`.
- **멤버는 누구나 제한 없이 수정·삭제한다.** 대신 모든 수정은 히스토리에, 모든 삭제는 삭제 기록(FR-TSK-10)에 남아 누가 했는지 추적된다.

---

## 5. 기능 요구사항

우선순위: **M**(Must, 1차 필수) / **S**(Should, 1차 권장) / **C**(Could, 여유 있을 때)

### 5.1 회원

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-MEM-01 | 회원가입은 이름(필수, 최대 50자), 이메일(필수, 이메일 형식, 최대 255자), 비밀번호(기존 `PasswordPolicy`)만 받는다. 사원번호·팀 입력을 없앤다. | M |
| FR-MEM-02 | 로그인은 이메일 + 비밀번호로 한다. 실패 메시지는 "이메일 또는 비밀번호가 일치하지 않습니다." | M |
| FR-MEM-03 | 이메일은 저장·비교하기 전에 앞뒤 공백을 지우고 소문자로 바꾼다(가입, 로그인, 이메일 변경, 초대). `Hong@a.com`과 `hong@a.com`은 같은 이메일이다. | M |
| FR-MEM-04 | 이메일은 중복될 수 없다(`DUPLICATE_EMAIL`). | M |
| FR-MEM-05 | 마이페이지에서 이름을 바꿀 수 있다. 이메일을 바꿀 때는 현재 비밀번호를 함께 받는다(틀리면 `INVALID_CURRENT_PASSWORD`). | M |
| FR-MEM-06 | 비밀번호 변경은 기존 기능(현재 비밀번호 확인 후 변경)을 그대로 쓴다. | M |
| FR-MEM-07 | 로그인 5회 실패 시 15분 잠금은 그대로 둔다. 관리자 잠금 해제는 없어지므로 15분 뒤 자동 해제만 있다. 잠금 메시지를 "15분 후 자동으로 해제됩니다."로 바꾼다. | M |
| FR-MEM-08 | 마이페이지의 권한 요청, 팀 변경 요청, 요청 내역을 없앤다. | M |
| FR-MEM-09 | 로그인 후 첫 화면은 스페이스 목록(`/spaces`)이다. | M |

### 5.2 스페이스

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-SPC-01 | 회원은 누구나 스페이스를 만들 수 있다. 이름(필수, 공백 불가, 최대 100자). 만든 사람이 주인이 되고 멤버에도 들어간다. | M |
| FR-SPC-02 | 스페이스 목록 화면에 내가 멤버인 스페이스를 이름·주인·멤버 수와 함께 보여 준다. 스페이스가 없으면 "스페이스를 만들어 보세요"와 만들기 버튼을 보여 준다. | M |
| FR-SPC-03 | 주인은 이메일로 회원을 초대한다. 초대하면 수락 절차 없이 바로 멤버가 된다. | M |
| FR-SPC-04 | 가입하지 않은 이메일이면 `MEMBER_NOT_FOUND`("가입하지 않은 이메일입니다."), 이미 멤버면 `ALREADY_SPACE_MEMBER`. | M |
| FR-SPC-05 | 주인은 멤버를 내보낼 수 있다. 자기 자신(주인)은 내보낼 수 없다(`OWNER_CANNOT_LEAVE`). | M |
| FR-SPC-06 | 멤버는 스스로 나갈 수 있다. 주인은 주인을 넘긴 뒤에만 나갈 수 있다(`OWNER_CANNOT_LEAVE`). | M |
| FR-SPC-07 | 주인은 다른 멤버에게 주인을 넘길 수 있다. 멤버가 아닌 회원에게는 넘길 수 없다. | M |
| FR-SPC-08 | 주인은 스페이스 이름을 바꿀 수 있다. | M |
| FR-SPC-09 | 멤버 목록에 이름·이메일·주인 표시를 보여 준다(동명이인 구분). 주인에게만 내보내기 버튼을 보여 준다. | M |
| FR-SPC-10 | 내보낸 사람·나간 사람이 쓴 업무는 스페이스에 그대로 남고, 남은 멤버가 이어서 수정한다. 작성자 이름 옆에 "(나감)"을 표시한다. | M |
| FR-SPC-11 | 내보내진 사람은 그 순간부터 스페이스와 업무를 볼 수 없다(다음 요청부터 403). | M |
| FR-SPC-12 | 메뉴에 현재 스페이스 이름과 스페이스 바꾸기 선택 상자를 둔다. 스페이스 안 메뉴는 [업무 목록] [보드] [요약] [멤버]. | M |
| FR-SPC-13 | 주인은 스페이스를 **영구 삭제**할 수 있다. 에픽, 업무, 하위 작업, 히스토리, 삭제 기록, 멤버를 한 트랜잭션에서 모두 지운다. 삭제 전 경고창: "스페이스 [이름]을 삭제하면 에픽 N개, 업무 N건, 하위 작업 N건과 모든 히스토리가 삭제되며 되돌릴 수 없습니다. 확인을 위해 스페이스 이름을 입력하세요." 이름을 똑같이 입력해야 [삭제]가 눌린다. 서버 로그에 한 줄 남긴다(스페이스가 없어지므로 DB 기록은 남지 않음). | S |
| FR-SPC-14 | 마지막으로 연 스페이스를 기억해 로그인 후 그 스페이스로 바로 간다(`localStorage`, 실패는 무시). | C |

### 5.3 업무 (권한 기준 변경)

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-TSK-01 | 업무는 스페이스 하나에 속한다. 등록할 때 현재 스페이스로 정하고 바꾸지 않는다. | M |
| FR-TSK-02 | 업무 목록은 현재 스페이스의 업무만 보여 준다. 기존 검색(제목·작성자), 상태·중요도 필터, 수정일 내림차순, 10개씩 페이지는 그대로. 검색 종류에 담당자를 추가하고, 에픽 필터를 추가한다. | M |
| FR-TSK-03 | 업무 상세·수정·삭제, 하위 작업, 담당자 변경은 스페이스 멤버 누구나 할 수 있다. (기존: 작성자·관리자) | M |
| FR-TSK-12 | 업무 등록 시 **에픽(필수)**과 **담당자(필수)**를 고른다. 에픽은 에픽 선택창(FR-PCK-10~16)으로 고르고, 처음 값은 비어 있다. 담당자는 담당자 선택(FR-PCK-01~06)으로 고르고, 기본값은 **나(작성자)**. 담당자는 현재 스페이스 멤버만 고를 수 있다(`NOT_SPACE_MEMBER`). | M |
| FR-TSK-13 | 업무 수정에서 에픽·담당자를 바꿀 수 있다. 바꾸면 히스토리에 "에픽: A → B", "담당자: 홍길동 → 김철수"로 남긴다. | M |
| FR-TSK-14 | 작성자는 업무를 만든 사람으로 고정이다. 상세 화면에 작성자와 담당자를 따로 보여 준다. | M |
| FR-TSK-15 | 담당자가 스페이스에서 나가면 담당자는 그대로 두고 이름 옆에 "(나감)"을 표시한다. 멤버 누구나 담당자를 다른 멤버로 바꿀 수 있다. 나간 사람을 새로 담당자로 고를 수는 없다. | M |
| FR-TSK-08 | 삭제는 **영구 삭제**다. 업무, 하위 작업, 히스토리를 한 트랜잭션에서 모두 지운다. 소프트 삭제(`deleted_at`)는 없앤다. 업무 상태와 상관없이 삭제할 수 있다. | M |
| FR-TSK-09 | 삭제 버튼을 누르면 경고 확인창을 띄운다: "이 업무를 삭제하면 업무 내용, 업무 히스토리 N건, 하위 작업 N건이 모두 삭제되며 되돌릴 수 없습니다. 삭제할까요?" (N은 현재 건수). 확인해야만 삭제 요청을 보낸다. | M |
| FR-TSK-10 | **삭제 기록**: 업무를 지우면 `deletion_logs`에 스페이스, 종류(업무), 제목, 에픽 이름, 지운 사람, 지운 시각을 남긴다. 요약의 최근 활동에 "홍길동님이 [배치 개선] 업무를 삭제했습니다"로 보여 준다(링크 없음). 서버 로그에도 한 줄 남긴다. | M |
| FR-TSK-16 | **동시 수정 막기**: 업무에 버전 번호(`version`)를 둔다(JPA `@Version`). 업무 수정·보드 이동 요청은 화면이 받은 `version`을 함께 보내고, 그 사이 다른 사람이 먼저 바꿨으면 409 `TASK_CONFLICT`("다른 사람이 먼저 수정했습니다. 새로고침 후 다시 시도하세요.")를 돌려준다. 화면은 메시지를 보여 주고 최신 내용을 다시 불러온다. 하위 작업 변경이 정확히 같은 순간에 겹쳐 생기는 낙관적 잠금 예외도 같은 오류로 돌려준다. | M |
| FR-TSK-11 | 업무 상태는 대기중·진행중·완료 3개다. 진행하다 접는 업무는 **완료**로 처리한다(별도 취소 상태 없음). | M |
| FR-TSK-05 | 업무 목록에 [내 업무] 필터를 추가한다. **내 업무** = 내가 업무 담당자이거나, 내가 담당자인 하위 작업이 있는 업무. | S |
| FR-TSK-06 | **내 업무** 화면(`/my-tasks`): 내가 멤버인 모든 스페이스의 내 업무(FR-TSK-05 기준)를 스페이스·에픽 이름과 함께 보여 준다. 하위 작업만 맡은 업무에는 "하위 작업 담당" 표시. 완료는 기본으로 숨기고 체크하면 보여 준다. | S |
| FR-TSK-07 | 히스토리 삭제 요청 버튼을 없앤다. 이미 숨김 처리된 히스토리는 계속 숨긴다. | M |

### 5.3-1 에픽

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-EPC-01 | 에픽은 업무를 묶는 **주제**다. 스페이스 하나에 속하고, 이름(필수, 공백 불가, 최대 100자, 스페이스 안에서 중복 불가 `DUPLICATE_EPIC_NAME`)과 설명(선택, 최대 1000자)을 가진다. 담당자·상태·기간은 없다. | M |
| FR-EPC-02 | 스페이스 메뉴에 [에픽]을 추가하고 `/spaces/{spaceId}/epics` 화면을 제공한다. 에픽마다 이름, 설명 한 줄, 업무 수, 진행률(완료 업무 ÷ 전체 업무, 막대 + `3/8`)을 보여 준다. 이름순. | M |
| FR-EPC-03 | 에픽 이름 검색(부분 일치). | M |
| FR-EPC-04 | 에픽 등록·수정(이름, 설명). 멤버 누구나. 이름을 바꿔도 업무는 그대로 그 에픽에 속한다. | M |
| FR-EPC-05 | 에픽 삭제는 **업무가 하나도 없을 때만** 된다(업무가 있으면 `EPIC_NOT_EMPTY` "업무를 다른 에픽으로 옮긴 뒤 삭제하세요."). 삭제하면 삭제 기록(종류 = 에픽)을 남긴다. | M |
| FR-EPC-06 | 에픽을 누르면 그 에픽으로 걸러진 업무 목록으로 이동한다. | M |
| FR-EPC-07 | 업무 등록·수정 화면의 에픽 선택창에서 바로 새 에픽을 만들 수 있다(FR-PCK-14). 에픽이 하나도 없어도 이 방법으로 업무를 등록할 수 있다. | M |
| FR-EPC-08 | 새 스페이스를 만들면 "기본" 에픽을 하나 자동으로 만든다(바로 업무를 등록할 수 있게). | S |

### 5.3-2 담당자 선택 · 에픽 선택 (화면 부품)

**담당자 선택** — 업무 담당자, 하위 작업 담당자(등록·수정·상세 모든 곳) 공통

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-PCK-01 | 담당자 칸은 선택된 사람 이름을 보여 주는 입력칸이다. 칸을 누르면 글자를 입력할 수 있게 되고, 바로 아래에 **현재 스페이스 멤버 목록**이 펼쳐진다(이름순, 이름 + 이메일). | M |
| FR-PCK-02 | 글자를 입력하면 이름이나 이메일에 그 글자가 들어간 멤버만 바로 걸러 보여 준다(대소문자 무시). | M |
| FR-PCK-03 | 목록에서 사람을 누르면 칸에 그 이름이 들어가고 목록이 닫힌다. 선택된 사람의 id가 저장 값이다. 상세 화면에서는 고르는 즉시 저장 요청을 보낸다. | M |
| FR-PCK-04 | 고르지 않고 칸 밖을 누르거나 Esc를 누르면 목록이 닫히고 원래 담당자로 되돌린다(담당자는 필수라 빈 값이 되지 않음). | M |
| FR-PCK-05 | 결과가 없으면 "일치하는 멤버가 없습니다."를 보여 준다. 나간 사람은 목록에 나오지 않는다. 내 이름에는 "(나)"를 붙인다. | M |
| FR-PCK-06 | 키보드: ↑↓로 이동, Enter로 선택. | S |

- 멤버 목록은 화면을 열 때 `GET /api/spaces/{spaceId}/members`로 한 번 받아 두고, 거르기는 화면(JS)에서 한다(새 API 없음).

**에픽 선택** — 업무 등록·수정의 에픽 칸

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-PCK-10 | 에픽 칸은 선택된 에픽 이름을 보여 주는 칸이다(직접 입력 안 됨). 칸을 누르면 **에픽 선택창**(`<dialog>`)이 열리고 현재 스페이스의 전체 에픽 목록(이름순, 이름 + 설명 한 줄 + 업무 수)을 보여 준다. | M |
| FR-PCK-11 | 선택창 위에 검색어 입력칸, [검색] 버튼, [등록] 버튼이 있다. | M |
| FR-PCK-12 | 검색어를 넣고 [검색]을 누르면(입력칸에서 Enter도 같음) 이름에 검색어가 들어간 에픽만 보여 준다(`GET /api/spaces/{spaceId}/epics?keyword=`). 검색어가 비어 있으면 전체. | M |
| FR-PCK-13 | 목록에서 에픽을 누르면 칸에 그 에픽이 선택되고 창이 닫힌다. | M |
| FR-PCK-14 | [등록]을 누르면 검색어 입력칸의 글자를 이름으로 에픽을 만들고(`POST /api/spaces/{spaceId}/epics`), 만든 에픽을 칸에 선택한 뒤 창을 닫는다. 입력칸이 비어 있으면 [등록]은 비활성화. | M |
| FR-PCK-15 | 같은 이름의 에픽이 이미 있으면 새로 만들지 않고 그 에픽을 선택한다(서버의 `DUPLICATE_EPIC_NAME`을 받으면 그 이름의 에픽을 찾아 선택). | M |
| FR-PCK-16 | 결과가 없으면 "일치하는 에픽이 없습니다. [등록]으로 만들 수 있습니다."를 보여 준다. 창 닫기(×, Esc)를 누르면 원래 선택을 유지한다. | M |

### 5.4 하위 작업과 진행도

**진행도 규칙** (기존 "사용자가 0~100 입력" 규칙을 대체한다)

| 경우 | 진행도 | 화면 표시 |
|---|---|---|
| 하위 작업 없음, 완료가 아님 | 없음 (`null`) | `-` |
| 하위 작업 없음, 완료 | 100 | `100%` |
| 하위 작업 있음 | `완료 하위 작업 수 ÷ 전체 × 100` (반올림) | `40% (2/5)` |

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-SUB-01 | 업무 상세 화면에 하위 작업 목록(체크박스 + 제목)과 추가 입력칸을 둔다. | M |
| FR-SUB-02 | 하위 작업은 제목(필수, 공백 불가, 최대 200자), **담당자(필수)**, 완료 여부를 가진다. 담당자 기본값은 **작성자(하위 작업을 추가하는 사람 = 지금 로그인한 사람)**이고, 담당자 선택(FR-PCK-01~06)으로 바꾼다. 현재 스페이스 멤버만 고를 수 있다. 등록 순서대로 표시한다. | M |
| FR-SUB-03 | 하위 작업 추가·체크·해제·제목 수정·담당자 변경·삭제는 스페이스 멤버 누구나 할 수 있다. 담당자를 바꾸면 히스토리에 "하위 작업 담당자: API 설계 (홍길동 → 김철수)"로 남긴다. 담당자가 나가면 "(나감)" 표시, 멤버 누구나 바꿀 수 있다(FR-TSK-15와 같음). | M |
| FR-SUB-04 | 없는 업무의 하위 작업은 바꿀 수 없다(`TASK_NOT_FOUND`). | M |
| FR-SUB-05 | 업무 수정 화면과 `PATCH /api/tasks/{id}`에서 진행도 입력을 없앤다. | M |
| FR-SUB-06 | 하위 작업이 바뀔 때마다 진행도를 다시 계산하고, 값이 바뀌면 PROGRESS 히스토리를 남긴다(사유 없음). | M |
| FR-SUB-07 | 하위 작업이 모두 완료되면 상위 업무를 완료로 바꾼다. | M |
| FR-SUB-08 | 완료된 업무에 하위 작업을 추가하거나 체크를 해제하면 상위 업무를 진행중으로 바꾼다. | M |
| FR-SUB-09 | 대기중 업무의 하위 작업을 처음 완료하면 상위 업무를 진행중으로 바꾼다(기존 "대기중에서 진행도를 올리면 진행중" 규칙을 이어감). | M |
| FR-SUB-11 | 미완료 하위 작업이 남아 있어도 완료로 바꿀 수 있다(진행하다 접는 업무). 화면은 "미완료 하위 작업 N개가 남아 있습니다. 완료할까요?" 확인창을 띄운다. 남은 하위 작업은 체크하지 않은 채로 두어 "하지 않은 일"이 기록으로 남는다. 진행도는 "완료면 100" 규칙대로 100. | M |
| FR-SUB-12 | 마지막 하위 작업을 삭제하면 진행도는 없음(완료 상태면 100). | M |
| FR-SUB-13 | 하위 작업 추가·완료·해제·삭제를 히스토리에 남긴다("하위 작업 추가: API 설계"). 제목 수정은 남기지 않는다. | M |
| FR-SUB-14 | 업무 등록 화면에서 하위 작업을 함께 입력할 수 있다. | S |
| FR-SUB-15 | 업무 목록·내 업무·보드의 진행도 표시는 위 규칙을 따른다. | M |

**바뀌는 기존 규칙**
- "진행도를 낮추면 사유 필수"는 없어지고, 사유 필수는 **마감일 변경**에만 남는다. `REASON_REQUIRED` 메시지를 "마감일을 바꿀 때는 변경 사유가 필요합니다."로 바꾼다.
- "진행도 100 ⇔ 완료"는 "완료면 진행도 100"으로 바뀐다. 하위 작업이 모두 끝난 업무를 진행중으로 옮기는 것은 허용한다(진행도는 완료 비율 100%).
- `INVALID_PROGRESS_STATUS`는 지운다.

### 5.5 보드

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-BRD-01 | 스페이스 메뉴에 [보드]를 추가하고 `/spaces/{spaceId}/board` 화면을 제공한다. | M |
| FR-BRD-02 | 칸은 대기 → 진행 중 → 완료 3개 고정. 업무 상태 3개와 1:1. | M |
| FR-BRD-03 | 칸 머리에 칸 이름과 카드 개수. | M |
| FR-BRD-04 | 카드에 에픽 이름(작은 표시), 제목, **담당자** 이름("(나감)" 포함), 중요도, 진행도("하위 작업 2/5" + 막대, 하위 작업이 없으면 표시 안 함, 완료는 100%), 마감일, D-day. `delay`는 기존 `.delay` 스타일. | M |
| FR-BRD-06 | 완료 칸은 최근 14일 안에 수정된 업무만. 칸 아래에 "그 이전 업무는 업무 목록에서 확인" 안내와 링크. | M |
| FR-BRD-07 | 칸 안 정렬: 중요도(상→하), 마감일(빠른 순), 수정일(최신 순). | M |
| FR-BRD-08 | 카드를 누르면 업무 상세로 이동. | M |
| FR-BRD-09 | 빠른 필터: [내 업무](FR-TSK-05 기준) [마감 임박(D-3 이내)] [지연] 토글, 에픽 선택, 중요도 선택, 제목 검색. AND 조건. | S |
| FR-BRD-10 | 스윔레인: 없음(기본) / 에픽별 / 담당자별 / 중요도별. 줄마다 이름과 건수. | S |
| FR-BRD-11 | 필터·스윔레인 선택을 `localStorage`에 저장·복원(실패는 무시). | C |
| FR-BRD-12 | 칸별 WIP 제한 초과 시 칸 머리 빨간색(제한 값은 JS 상수). | C |
| FR-BRD-13 | 업무가 없으면 칸마다 "업무가 없습니다.". | M |
| FR-BRD-20 | 멤버는 모든 카드를 끌 수 있다. HTML5 기본 Drag and Drop API로 구현하고(라이브러리 없음), 끄는 동안 놓을 칸을 강조한다. | M |
| FR-BRD-21 | 다른 칸에 놓으면 `PATCH /api/tasks/{id}`에 `{status}`를 보낸다. 같은 칸이면 요청하지 않는다. | M |
| FR-BRD-22 | 실패하면 `showError()`로 보여 주고 카드를 원래 칸으로 되돌린다. | M |
| FR-BRD-23 | 성공하면 보드를 다시 불러와 개수·정렬·진행도·D-day를 서버 값으로 맞춘다. | M |
| FR-BRD-24 | 상태 변경은 기존 히스토리 규칙대로 남는다(STATUS, 자동으로 바뀐 PROGRESS 포함). | M |
| FR-BRD-25 | 미완료 하위 작업이 남은 카드를 완료 칸에 놓으면 FR-SUB-11 확인창을 띄운다. 취소하면 원래 칸으로 되돌린다. | M |

**놓은 칸에 따른 상태** (끌기는 칸이 바뀔 때만 요청)
| 놓은 칸 | 바뀌는 상태 |
|---|---|
| 대기 | 대기중 |
| 진행 중 | 진행중 |
| 완료 | 완료 |

**이동별 처리**
| 출발 → 도착 | 하위 작업 없음 | 하위 작업 있음 |
|---|---|---|
| 아무 칸 → 완료 | 이동, 진행도 100 | 모두 완료면 바로 이동. 미완료가 남으면 확인창 후 이동, 진행도 100 |
| 완료 → 다른 칸 | 이동, 진행도 없음 | 이동, 진행도는 완료 비율 그대로 |
| 그 외 | 이동 | 이동 |

### 5.6 요약

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-SUM-01 | 스페이스 메뉴에 [요약]을 추가하고 `/spaces/{spaceId}/summary` 화면을 제공한다. 배치: 맨 위 카드 4개 한 줄, 그 아래 2열 카드 격자 2줄(상태 개요 · 최근 활동 / 팀 업무량 · 주간보고). 각 카드는 제목 + 한 줄 설명을 가진다. 좁은 화면에서는 1열. | M |
| FR-SUM-02 | 맨 위 카드 4개: 아이콘 + "N개 완료함" / "N개 업데이트함" / "N개 만듦" / "N개 마감 예정", 아래에 "지난 7일"(마감 예정은 "다음 7일 이내"). 누르면 조건에 맞는 업무 목록으로 이동(C). | M |
| FR-SUM-03 | 상태 개요: "업무의 상태 스냅샷을 확인하세요." + [모든 업무 보기](업무 목록 링크). 도넛(CSS `conic-gradient`) 가운데에 "N 총 업무 수", 오른쪽 범례에 상태별 색과 건수(대기중·진행중·완료). | M |
| FR-SUM-05 | 팀 업무량: "팀원별 업무 분배를 봅니다." **업무 담당자**(아이콘 + 이름)별 비율 막대(막대 안에 %), 많은 순. 미완료 업무 기준. 나간 사람은 "(나감)". (담당자가 필수라 Jira의 "할당되지 않음" 줄은 없음) | M |
| FR-SUM-06 | 최근 활동: "스페이스에서 일어나는 최신 정보를 파악하세요." 날짜별 묶음 머리(오늘 / 어제 / `11월 25일`). 한 줄은 "**홍길동**님이 [업무 제목]의 진행상태를 진행중 → 완료로 바꿨습니다" + 업무 링크 칩 + 현재 상태 배지 + 상대 시간("12분 전", "3시간 전", 하루 넘으면 `11-25 14:20`). 숨김 히스토리 제외. 업무 내용 변경은 "업무 내용을 수정했습니다"만. 삭제 기록(업무·에픽)도 시간순으로 섞어 보여 준다(링크 없음). | M |
| FR-SUM-07 | 최근 활동은 처음 20건을 보여 주고, 카드 안에서 스크롤해 끝에 닿으면 다음 20건을 더 불러온다. 오른쪽 위 펼치기 버튼으로 카드를 크게 볼 수 있다(C). | S |
| FR-SUM-09 | 기간 선택 7 / 14 / 30일(기본 7). 맨 위 카드의 "지난 N일"·"다음 N일 이내" 문구도 같이 바뀐다. | C |
| FR-SUM-10 | 업무가 없으면 카드마다 빈 화면(아이콘 + "업무가 없습니다.")을 보여 준다. 0으로 나누지 않는다. | M |

**주간보고** (요약 화면의 네 번째 카드)

| ID | 요구사항 | 우선 |
|---|---|---|
| FR-WR-01 | 주간보고 카드: "이번 주에 완료한 업무를 모아 보고서로 만듭니다." 카드에는 이번 주 기간(`11/23(월) ~ 11/29(일)`), 완료 업무 수, 완료 업무 제목 목록(최대 5건 + "외 N건"), [주간보고 작성] 버튼을 보여 준다. | M |
| FR-WR-02 | **이번 주** = 월요일 00:00 ~ 일요일 23:59:59 (서버 시간대 기준). | M |
| FR-WR-03 | **이번 주에 완료한 업무** = 내가 담당자인 업무 중, 지금 상태가 완료이고, 마지막으로 완료로 바뀐 시각(히스토리 `field = STATUS`, `afterValue = 'DONE'` 중 가장 최근, 숨김 제외)이 그 주 안에 있는 업무. 완료했다가 다시 진행중으로 돌린 업무는 빠진다. 하위 작업이 모두 끝나 자동 완료된 업무도 포함(히스토리가 남으므로). | M |
| FR-WR-12 | **다른 사람 업무 안의 내 하위 작업**: 업무 담당자가 내가 아니어도, 내가 담당자인 하위 작업을 이번 주에 완료했으면(지금 완료 상태 + 마지막 `SUBTASK_DONE` 히스토리가 그 주 안) 그 업무와 **내가 완료한 그 하위 작업**을 보고서에 넣는다. 업무가 아직 완료가 아니어도 넣는다. | M |
| FR-WR-04 | 범위 선택: [내 업무](기본, FR-WR-03 + FR-WR-12) / [스페이스 전체](담당자별로 묶고, 사람마다 같은 규칙 적용). | M |
| FR-WR-05 | [주간보고 작성]을 누르면 보고서 창(`<dialog>`)을 띄우고, 아래 형식의 **글자(plain text)**를 편집 가능한 입력칸(`<textarea>`)에 채운다. 사용자가 고친 뒤 복사할 수 있다. | M |
| FR-WR-06 | [복사] 버튼으로 입력칸 내용 전체를 클립보드에 복사하고 "복사했습니다." 안내를 2초 보여 준다. `navigator.clipboard.writeText`를 쓰고, 쓸 수 없으면(HTTP 접속 등 보안 연결이 아닌 경우) 입력칸을 선택한 뒤 `document.execCommand('copy')`로 복사한다. 둘 다 실패하면 "Ctrl+C로 복사해 주세요."와 함께 내용을 선택해 둔다. | M |
| FR-WR-07 | [이전 주] [다음 주] 버튼으로 다른 주의 보고서를 만들 수 있다. 미래 주로는 갈 수 없다. | S |
| FR-WR-08 | 각 업무 아래에 완료한 하위 작업만 적는다(형식은 아래). 완료하지 않은 하위 작업과 그 건수는 쓰지 않는다. 체크박스 [하위 작업 포함](기본 켜짐)으로 끌 수 있다. | M |
| FR-WR-09 | 완료 업무가 없으면 카드와 보고서에 "이번 주에 완료한 업무가 없습니다."를 보여 준다. | M |
| FR-WR-11 | **내 업무** 화면에도 [주간보고 작성] 버튼을 두어, 내가 멤버인 모든 스페이스의 완료 업무를 스페이스별로 묶어 한 번에 만든다. | C |

**보고서 글자 형식** (완료한 업무와 완료한 하위 작업만 쓴다)
```
2026-11-23 ~ 2026-11-29
1. 배치 개선
   - API 설계, 화면 작업
2. 문서 정리
3. 옛 기능 정리
   - 코드 삭제
```
- 첫 줄: 주 기간 `yyyy-MM-dd ~ yyyy-MM-dd`만.
- 업무: `번호. 제목`. 완료 날짜·상태·건수는 쓰지 않는다. 순서는 완료 시각 오래된 순.
- 하위 작업: 업무 바로 아래 `   - ` 뒤에 **완료한** 하위 작업 제목을 쉼표로 이어 쓴다. 완료하지 않은 하위 작업은 쓰지 않는다. 완료한 하위 작업이 없으면 줄을 넣지 않는다.
  - 내가 담당자인 업무(FR-WR-03): 그 업무의 완료한 하위 작업 전부(담당자 상관없이).
  - 남의 업무(FR-WR-12): 내가 담당자이고 이번 주에 완료한 하위 작업만.
- 두 종류를 같은 번호 목록에 섞고, 완료 시각 순으로 놓는다(남의 업무는 내 하위 작업을 마지막으로 완료한 시각).
- 범위가 스페이스 전체면 기간 줄 아래에 담당자마다 `[홍길동]` 줄을 넣고 그 아래에 같은 형식으로 번호를 1부터 다시 매긴다(이름 순, 나간 사람은 "(나감)").
- 글자는 화면(JS)에서 6.6-1 응답으로 만든다. 서버는 데이터만 준다.

**지표 계산식** (현재 스페이스, 기준 = 서버 현재 시각)
| 지표 | 계산 |
|---|---|
| 생성 | `createdAt >= 지금 - 7일` |
| 업데이트 | `updatedAt >= 지금 - 7일` (생성 포함) |
| 완료 | 히스토리 `field = STATUS`, `afterValue = 'DONE'`, `createdAt >= 지금 - 7일`, 숨김 제외인 업무 수(중복 제거) |
| 마감 예정 | `오늘 <= dueDate <= 오늘 + 7일`, 완료 아님 |
| 미완료 | 대기중·진행중 |

### 5.7 없애는 기능
| 기능 | 처리 |
|---|---|
| 팀 (`Team`, `/api/teams`, 가입 시 팀 선택, 팀 필터) | 스페이스로 대체 |
| 사원번호 | 이메일로 대체 |
| 시스템 관리자 (`is_admin`, `@AdminOnly`, 관리자 메뉴) | 스페이스 주인으로 대체 |
| 요청 기능 전체 (관리자 권한 부여·해제, 팀 변경, 히스토리 삭제 / 목록·상세·승인·거절 화면) | 없앰 |
| 계정 잠금 해제 화면 | 15분 자동 해제만 |
| "마지막 관리자는 해제 불가" (`LAST_ADMIN`) | 없앰. 대신 "주인은 넘긴 뒤에만 나가기" |
| 업무 상태 보류(`ON_HOLD`)·취소(`CANCELED`) | 없앰. 기존 보류는 진행중, 취소는 완료로 옮김 |
| 업무 소프트 삭제 (`deleted_at`, 히스토리 DELETE) | 영구 삭제로 바꿈 |

---

## 6. API 명세 (초안)

공통: 비회원 API를 뺀 나머지는 로그인 필요(없으면 401 `UNAUTHENTICATED`). 오류 형식은 기존 `ErrorResponse { code, message, errors }`. `{spaceId}`가 들어간 API는 멤버가 아니면 403 `FORBIDDEN`, 없는 스페이스는 404 `SPACE_NOT_FOUND`.

### 6.1 회원·인증 (변경)
| 메서드 · 주소 | 권한 | 변경 |
|---|---|---|
| `POST /api/members` | 비회원 | 본문 `{ name, email, password }` (사원번호·팀 제거) |
| `POST /api/auth/login` | 비회원 | 본문 `{ email, password }` |
| `PATCH /api/members/me` | 회원 | 본문 `{ name?, email?, currentPassword? }` — 이메일을 보내면 `currentPassword` 필수 |
| `GET /api/members/me` | 회원 | 응답에서 `employeeNo`, `team`, `isAdmin` 제거 |
| `POST /api/auth/logout`, `PATCH /api/members/me/password` | 회원 | 변경 없음 |
| `POST /api/members/me/role-requests`, `.../team-requests`, `GET .../me/requests`, `POST /api/members/{employeeNo}/unlock`, `/api/requests/**`, `GET /api/teams` | - | **삭제** |

### 6.2 스페이스
| 메서드 · 주소 | 권한 | 본문 → 응답 |
|---|---|---|
| `GET /api/spaces` | 회원 | → `[{ id, name, ownerName, memberCount, isOwner }]` 내가 멤버인 스페이스 |
| `POST /api/spaces` | 회원 | `{ name }` → 201 `{ id }` |
| `GET /api/spaces/{spaceId}` | 멤버 | → `{ id, name, owner: { id, name }, isOwner, epicCount, taskCount, subtaskCount }` |
| `PATCH /api/spaces/{spaceId}` | 주인 | `{ name }` → 200 |
| `DELETE /api/spaces/{spaceId}` | 주인 | → 204 영구 삭제 (FR-SPC-13). 경고창 건수는 `GET /api/spaces/{spaceId}`의 `epicCount`, `taskCount`, `subtaskCount` |
| `GET /api/spaces/{spaceId}/members` | 멤버 | → `[{ memberId, name, email, isOwner, joinedAt }]` |
| `POST /api/spaces/{spaceId}/members` | 주인 | `{ email }` → 201 멤버 1건 |
| `DELETE /api/spaces/{spaceId}/members/{memberId}` | 주인 | → 204 내보내기 |
| `DELETE /api/spaces/{spaceId}/members/me` | 멤버 | → 204 나가기 |
| `PATCH /api/spaces/{spaceId}/owner` | 주인 | `{ memberId }` → 200 주인 넘기기 |

### 6.3 업무 (변경)
| 메서드 · 주소 | 권한 | 변경 |
|---|---|---|
| `GET /api/spaces/{spaceId}/tasks` | 멤버 | 기존 `GET /api/tasks`를 옮김. 파라미터에 `mine`, `epicId` 추가, `searchType`에 `ASSIGNEE` 추가. 응답에 `epicName`, `assigneeName` 추가 |
| `POST /api/spaces/{spaceId}/tasks` | 멤버 | 기존 `POST /api/tasks`를 옮김. 본문에 `epicId`(필수), `assigneeId`(선택, 없으면 작성자), `subtasks: [{ title, assigneeId? }]`(선택, 담당자 없으면 작성자) 추가. 오류 `EPIC_NOT_FOUND`, `NOT_SPACE_MEMBER` |
| `GET /api/tasks/mine` | 회원 | 새로 추가. 내 업무(모든 스페이스), `includeClosed`, `page` |
| `GET /api/tasks/{taskId}` | 멤버 | 응답에 `space: { id, name }`, `epic: { id, name }`, `assignee: { id, name, left }`, `version`, `subtasks: [{ id, title, done, assignee: { id, name, left } }]`, 작성자 `left`, 경고창용 `historyCount` 추가, `progress`는 `null` 가능 |
| `PATCH /api/tasks/{taskId}` | 멤버 | 본문에서 `progress` 제거, `status`는 3개만, `epicId`·`assigneeId` 추가, **`version`(필수)** 추가. 오류 `TASK_CONFLICT`(409) 추가, `INVALID_PROGRESS_STATUS` 제거 |
| `DELETE /api/tasks/{taskId}` | 멤버 | 상태 상관없이 영구 삭제 + 삭제 기록(FR-TSK-08, 10) |
| `POST /api/tasks/{taskId}/histories/{historyId}/delete-requests` | - | **삭제** |

### 6.4 하위 작업
| 메서드 · 주소 | 본문 | 응답 |
|---|---|---|
| `POST /api/tasks/{taskId}/subtasks` | `{ title, assigneeId? }` (없으면 하위 작업을 추가하는 사람) | 201 `TaskDetailResponse` |
| `PATCH /api/tasks/{taskId}/subtasks/{subtaskId}` | `{ title?, done?, assigneeId? }` | 200 `TaskDetailResponse` |
| `DELETE /api/tasks/{taskId}/subtasks/{subtaskId}` | 없음 | 200 `TaskDetailResponse` |

- 권한: 스페이스 멤버. 응답을 업무 상세 전체로 돌려줘서 진행도·상태·히스토리를 한 번에 다시 그린다.
- 오류: `FORBIDDEN`, `TASK_NOT_FOUND`, `SUBTASK_NOT_FOUND`(다른 업무의 하위 작업 id 포함), `NOT_SPACE_MEMBER`(담당자), `VALIDATION_FAILED`.

### 6.4-1 에픽
| 메서드 · 주소 | 본문 → 응답 |
|---|---|
| `GET /api/spaces/{spaceId}/epics?keyword=` | → `[{ id, name, description, taskCount, doneCount }]` 이름순 |
| `POST /api/spaces/{spaceId}/epics` | `{ name, description? }` → 201 `{ id }` |
| `PATCH /api/epics/{epicId}` | `{ name?, description? }` → 200 |
| `DELETE /api/epics/{epicId}` | → 204. 업무가 있으면 409 `EPIC_NOT_EMPTY` |

- 권한: 스페이스 멤버. 오류: `EPIC_NOT_FOUND`, `DUPLICATE_EPIC_NAME`, `EPIC_NOT_EMPTY`.

### 6.5 `GET /api/spaces/{spaceId}/board`
파라미터: `epicId`, `importance`, `keyword`, `mine`(boolean), `due`(`SOON` | `DELAY`) — 모두 선택
```json
{
  "spaceId": 3,
  "columns": [
    {
      "column": "IN_PROGRESS",
      "count": 2,
      "cards": [
        {
          "id": 12, "title": "배치 개선", "status": "IN_PROGRESS", "progress": 40,
          "subtaskDone": 2, "subtaskTotal": 5,
          "importance": "HIGH", "epic": { "id": 2, "name": "검색 개편" },
          "assignee": { "id": 3, "name": "홍길동", "left": false },
          "dueDate": "2026-12-01", "dDay": "D-3",
          "updatedAt": "2026-11-27T10:00:00", "version": 4
        }
      ]
    }
  ]
}
```
- `columns`는 항상 3개(`WAITING`, `IN_PROGRESS`, `DONE` 순). 칸 = 상태.
- 페이지를 나누지 않는다. 스윔레인은 화면에서 묶는다.

### 6.6 `GET /api/spaces/{spaceId}/summary`
파라미터: `days` (7 기본, 14, 30만 허용 — FR-SUM-09 구현 시)
```json
{
  "spaceId": 3, "days": 7,
  "recent": { "created": 4, "updated": 11, "completed": 3, "dueSoon": 2 },
  "statusCounts": [ { "status": "WAITING", "count": 5 } ],
  "workload": [ { "memberId": 3, "name": "홍길동", "left": false, "count": 4, "percent": 40 } ],
  "activities": [
    {
      "type": "HISTORY", "id": 501, "taskId": 12, "taskTitle": "배치 개선", "taskStatus": "IN_PROGRESS",
      "actorName": "홍길동", "action": "UPDATE", "field": "STATUS",
      "beforeValue": "IN_PROGRESS", "afterValue": "DONE",
      "createdAt": "2026-11-27T10:00:00"
    },
    {
      "type": "DELETION", "id": 7, "targetType": "TASK", "title": "옛 문서", "actorName": "김철수",
      "createdAt": "2026-11-27T09:00:00"
    }
  ],
  "weekly": { "weekStart": "2026-11-23", "weekEnd": "2026-11-29", "myDoneCount": 3, "myDoneTitles": ["배치 개선", "문서 정리", "옛 기능 정리"] }
}
```
- `statusCounts` 3개 모두 포함(0건 포함). `weekly`는 주간보고 카드 표시용(이번 주, 내 업무). CONTENT 활동은 `beforeValue`/`afterValue`를 `null`로.
- `activities`는 히스토리와 삭제 기록을 시간 내림차순으로 합친 처음 20건. 더 불러오기는 `GET /api/spaces/{spaceId}/summary/activities?before={마지막 createdAt}` → 다음 20건. 서비스에서 두 테이블을 각각 20건씩 읽어 합친 뒤 20건을 자른다. `taskStatus`는 업무의 현재 상태(배지용).
- 날짜 묶음·상대 시간은 화면(JS)에서 `createdAt`으로 계산한다.

### 6.6-1 `GET /api/spaces/{spaceId}/weekly-report` — 주간보고 데이터
파라미터: `weekStart`(선택, 월요일 날짜 `yyyy-MM-dd`, 없으면 이번 주. 월요일이 아니거나 미래 주면 `VALIDATION_FAILED`), `scope`(`MINE` 기본 | `ALL`)
```json
{
  "spaceName": "통합 검색", "weekStart": "2026-11-23", "weekEnd": "2026-11-29",
  "scope": "MINE", "memberName": "홍길동",
  "tasks": [
    {
      "id": 12, "title": "배치 개선", "completedAt": "2026-11-27T16:10:00",
      "assignee": { "id": 3, "name": "홍길동", "left": false },
      "mine": true,
      "doneSubtasks": ["API 설계", "화면 작업"]
    },
    {
      "id": 15, "title": "화면 개편", "completedAt": "2026-11-28T11:00:00",
      "assignee": { "id": 4, "name": "김철수", "left": false },
      "mine": false,
      "doneSubtasks": ["버튼 디자인"]
    }
  ]
}
```
- 권한: 스페이스 멤버. `tasks`는 완료 시각 오래된 순. `mine = false`는 남의 업무 안의 내 하위 작업(FR-WR-12)이고, `completedAt`은 그 하위 작업을 마지막으로 완료한 시각, `doneSubtasks`는 내가 완료한 것만.
- 쿼리는 "업무별 마지막 STATUS→DONE 히스토리 시각"을 `group by task` + `max(createdAt)`로 구하고, 주 범위와 지금 상태 완료를 조건으로 건다. 하위 작업은 업무 id 목록으로 한 번에 조회한다(N+1 방지).

### 6.7 화면 주소
| 주소 | 뷰 |
|---|---|
| `/` | `/spaces`로 이동 |
| `/login`, `/signup`, `/mypage` | 기존 (내용 변경) |
| `/spaces` | 스페이스 목록·만들기 |
| `/spaces/{spaceId}/tasks`, `/tasks/new` | 업무 목록, 업무 등록 |
| `/spaces/{spaceId}/board`, `/summary`, `/members` | 보드, 요약, 멤버 관리 |
| `/tasks/{taskId}`, `/tasks/{taskId}/edit` | 업무 상세, 수정 (기존 주소 유지) |
| `/my-tasks` | 내 업무 |
| `/admin/**`, `/tasks` | **삭제** (`/tasks`는 `/spaces`로 이동) |

---

## 7. 화면 설계

### 7.1 공통 메뉴
```
[스페이스: 통합 검색 ▼] 업무 목록 | 보드 | 요약 | 멤버    ·   내 업무 | 마이페이지 | 홍길동님 [로그아웃]
```
- 스페이스 밖 화면(`/spaces`, `/my-tasks`, `/mypage`)에서는 스페이스 메뉴를 숨긴다.

### 7.2 스페이스 목록 (`/spaces`)
```
내 스페이스                                         [+ 새 스페이스]
┌──────────────────────┐┌──────────────────────┐
│ 통합 검색             ││ ECM1팀                │
│ 주인 홍길동 · 멤버 4명 ││ 주인 김철수 · 멤버 7명 │
└──────────────────────┘└──────────────────────┘
```

### 7.3 멤버 (`/spaces/{id}/members`)
```
멤버 (4)                         [이메일______] [초대] (주인만)
홍길동  hong@company.com  주인
김철수  kim@company.com          [내보내기] (주인만)
...
[스페이스 나가기]   [주인 넘기기 ▼] [이름 변경] (주인만)
```

### 7.4 보드 (`/spaces/{id}/board`)
```
[검색어____] [중요도 전체▼] [내 업무] [마감 임박] [지연]   스윔레인 [없음▼]
┌ 대기 1 ──────────┐┌ 진행 중 1 ────────┐┌ 완료 1 ──────────┐
│┌───────────────┐││┌───────────────┐││┌───────────────┐│
││배치 개선       ││││화면 개편       ││││문서 정리       ││
││상 · 홍길동      ││││중 · 김철수      ││││하 · 홍길동      ││
││12-01 D-3       ││││▓▓░░ 2/5         ││││100%            ││
│└───────────────┘│││12-05 D-7       ││││└───────────────┘│
│                  ││└───────────────┘││┌───────────────┐│
│                  ││                  ││14일 이전은 업무 목록에서│
```

### 7.5 요약 (`/spaces/{id}/summary`) — Jira 요약 화면 배치를 따른다
```
┌──────────────┐┌──────────────┐┌──────────────┐┌──────────────┐
│✓ 1개 완료함   ││✎ 6개 업데이트함││□ 6개 만듦     ││▦ 0개 마감 예정│
│  지난 7일     ││  지난 7일     ││  지난 7일     ││  다음 7일 이내│
└──────────────┘└──────────────┘└──────────────┘└──────────────┘
┌ 상태 개요 ─────────────────────┐┌ 최근 활동 ──────────────────[⤢]┐
│업무의 상태 스냅샷을 확인하세요. ││스페이스에서 일어나는 최신 정보…  │
│[모든 업무 보기]                ││오늘                             │
│   ╭───╮      ■ 대기중 1        ││홍길동님이 [배치 개선]의 진행상태를│
│  │ 6 │      ■ 진행중 3        ││진행중 → 완료로 바꿨습니다  [완료] │
│  │총 업무│   ■ 완료 2          ││12분 전                          │
│   ╰───╯                        ││… (스크롤하면 20건씩 더)          │
└────────────────────────────────┘└─────────────────────────────────┘
┌ 팀 업무량 ─────────────────────┐┌ 주간보고 ───────────────────────┐
│팀원별 업무 분배를 봅니다.      ││이번 주에 완료한 업무를 모아…     │
│홍길동  [██████░░░░ 60%]        ││11/23(월) ~ 11/29(일) · 완료 3건  │
│김철수  [████░░░░░░ 40%]        ││· 배치 개선  · 문서 정리 …        │
│                                ││            [주간보고 작성]       │
└────────────────────────────────┘└─────────────────────────────────┘
```
- 차트는 모두 CSS로 그린다(도넛 `conic-gradient`, 막대 `div` 너비·높이). 라이브러리 없음.
- 아이콘은 글자 기호나 인라인 SVG를 쓴다(아이콘 라이브러리 없음).

**주간보고 창**
```
┌ 주간보고 작성 ─────────────────────────────────────[×]┐
│[◀ 이전 주]  2026-11-23(월) ~ 2026-11-29(일)  [다음 주 ▶]│
│범위 (●내 업무 ○스페이스 전체)  [✓] 하위 작업 포함      │
│┌────────────────────────────────────────────────────┐│
││2026-11-23 ~ 2026-11-29                              ││
││1. 배치 개선                                        ││  ← 고칠 수 있음
││   - API 설계, 화면 작업                             ││
││2. 문서 정리                                        ││
│└────────────────────────────────────────────────────┘│
│                                      [복사] 복사했습니다.│
└────────────────────────────────────────────────────────┘
```

### 7.6 업무 상세 (추가 부분)
```
에픽: 검색 개편     작성자: 홍길동     담당자: [김철수 ▼]
하위 작업 2/5 (40%)
[x] API 설계        [홍길동 ▼]        [삭제]
[ ] 화면 작업       [이영희(나감) ▼]  [삭제]
[새 하위 작업________] [김철수 ▼] [추가]
```

### 7.7 업무 등록 (추가 부분)
```
에픽 *   [에픽을 선택하세요          ]   ← 누르면 에픽 선택창
담당자 * [홍길동(나)                 ]   ← 누르면 멤버 검색
하위 작업 [제목________] [홍길동(나)  ] [+]
```

**담당자 선택 (업무·하위 작업 공통)**
```
담당자 * [김                         ]
         ┌───────────────────────────┐
         │김철수  kim@company.com     │ ← 누르면 선택
         │김영희  young@company.com   │
         └───────────────────────────┘
```

**에픽 선택창**
```
┌ 에픽 선택 ───────────────────────────────[×]┐
│[검색어 또는 새 에픽 이름____] [검색] [등록]  │
│─────────────────────────────────────────────│
│검색 개편    검색 화면과 API를 바꾼다   업무 8│ ← 누르면 선택
│기본                                    업무 2│
│                                             │
│(결과 없음: "일치하는 에픽이 없습니다. [등록]으로 만들 수 있습니다.")│
└─────────────────────────────────────────────┘
```

### 7.8 에픽 (`/spaces/{id}/epics`)
```
에픽                                  [검색어____] [+ 새 에픽]
검색 개편      검색 화면과 API를 바꾼다      업무 8   [███░░░░ 3/8]   [수정] [삭제]
기본           -                            업무 2   [██████ 2/2]    [수정] [삭제]
```

---

## 8. 비기능 요구사항

| ID | 요구사항 |
|---|---|
| NFR-01 | 새 라이브러리(Maven 의존성, CDN 스크립트 포함)를 추가하지 않는다. |
| NFR-02 | DB 변경은 9.3에 적은 것만 한다. DDL·데이터 이전을 코드 배포 직전에 실행하고, 실행 전 DB를 백업한다. |
| NFR-03 | 보드·요약 API는 스페이스당 업무 500건 기준 1초 안에 응답한다. N+1 조회를 만들지 않는다. |
| NFR-04 | 화면에 넣는 모든 사용자 입력 값은 `esc()`로 처리한다. |
| NFR-05 | 권한은 서버에서 검사한다. 화면에서 버튼을 숨기는 것은 표시용이다. |
| NFR-06 | 최신 Chrome·Edge에서 동작한다(HTML5 DnD, `conic-gradient`, `<dialog>`, 클립보드 복사). |
| NFR-07 | 2장 코딩·주석 스타일을 따른다. 코드 주석에 요구사항 번호를 쓰지 않는다. |
| NFR-08 | 같은 업무를 동시에 바꾸면 먼저 저장한 쪽이 반영되고 나중 쪽은 `TASK_CONFLICT`를 받는다(FR-TSK-16). 보드 이동 후 다시 불러와 최신 값을 보여 준다. |
| NFR-09 | 멤버를 내보내면 다음 요청부터 바로 막힌다. 권한은 세션에 저장하지 않고 요청마다 DB에서 확인한다(지금 `LoginCheckInterceptor`와 같은 방식). |

---

## 9. 설계와 구현 계획

### 9.1 파일 변경
**삭제**
| 위치 | 파일 |
|---|---|
| domain | `Team`, `Request`, `RequestType`, `RequestStatus` |
| repository | `RequestRepository` |
| service | `RequestService` |
| controller | `TeamApiController`, `RequestApiController`, `RequestPageController` |
| common | `AdminOnly` |
| dto.request | `TeamRequestCreateRequest`, `RoleRequestCreateRequest`, `HistoryDeleteRequestCreateRequest`, `RejectRequest`, `RequestSearchCondition` |
| dto.response | `TeamResponse`, `RoleRequestResponse`, `MyRequestResponse`, `RequestListResponse`, `RequestDetailResponse`, `RequestDecisionResponse`, `RequestIdResponse` |
| views / js | `admin/*.jsp`, `admin-requests.js`, `admin-request-detail.js`, `admin-unlock.js` |

**새로 만들기**
| 위치 | 파일 | 내용 |
|---|---|---|
| domain | `Space` | 이름, 주인(`ManyToOne` LAZY), `createdAt`. `rename()`, `changeOwner()`, `isOwner(memberId)` |
| domain | `SpaceMember` | 스페이스·회원(`ManyToOne` LAZY), `joinedAt` |
| domain | `Subtask` | 업무·담당자(`ManyToOne` LAZY), 제목, 완료 여부, `createdAt`. `assign(member)` |
| domain | `Epic` | 스페이스(`ManyToOne` LAZY), 이름, 설명, `createdAt`. `update(name, description)` |
| domain | `DeletionLog`, `DeletionTarget`(enum `TASK`, `EPIC`) | 스페이스, 종류, 제목, 에픽 이름, 지운 사람, `deletedAt`. 수정 없음 |
| repository | `SpaceRepository`, `SpaceMemberRepository`, `SubtaskRepository`, `EpicRepository`, `DeletionLogRepository` | |
| service | `SpaceService` | 만들기(기본 에픽 함께)·초대·내보내기·나가기·주인 넘기기·영구 삭제(삭제 기록 → 하위 작업 → 히스토리 → 업무 → 에픽 → 멤버 → 스페이스 순) |
| service | `EpicService` | 등록·검색·수정·삭제(업무 있으면 막음, 삭제 기록) |
| service | `SpaceAccess` (`@Component`) | **권한 검사 한 곳**: `requireMember(spaceId, member)`, `requireOwner(spaceId, member)` |
| service | `SubtaskService`, `BoardService`, `SummaryService`, `WeeklyReportService` | 주간보고: 주 범위 계산, 완료 업무·하위 작업 조회 |
| controller.api | `SpaceApiController`, `EpicApiController`, `SubtaskApiController`, `BoardApiController`, `SummaryApiController` | |
| controller.page | `SpacePageController` | `/spaces/**`, `/my-tasks` 화면 |
| dto | `SpaceCreateRequest`, `SpaceUpdateRequest`, `InviteRequest`, `OwnerChangeRequest`, `EpicCreateRequest`, `EpicUpdateRequest`, `SubtaskCreateRequest`, `SubtaskUpdateRequest`, `BoardSearchCondition`, `EpicResponse`, `SpaceResponse`, `SpaceMemberResponse`, `BoardResponse`, `SummaryResponse`, `WeeklyReportResponse`, `MyTaskResponse` | record |
| common | `EmailNormalizer` | 앞뒤 공백 제거 + 소문자 (`PasswordPolicy`처럼 작은 클래스) |
| views / js | `spaces/list.jsp`, `spaces/members.jsp`, `epics.jsp`, `board.jsp`, `summary.jsp`, `my-tasks.jsp` + 같은 이름의 JS | |

**변경**
| 파일 | 내용 |
|---|---|
| `Member` | `employeeNo`, `team`, `admin` 필드와 `grantAdmin()`·`revokeAdmin()`·`changeTeam()` 제거. 생성자 `(password, name, email)` |
| `Task` | `@Version private int version` 추가. `team` → `space`(`ManyToOne` LAZY, 변경 불가). `epic`·`assignee`(`ManyToOne` LAZY, 필수) 추가, `update()`에서 에픽·담당자 변경도 `FieldChange`로. `progress` → `Integer`(NULL 허용). `update()`에서 진행도 인자 제거·하위 작업 건수 받기. `recalculateProgress(int total, int done)` 추가(바뀐 항목을 `List<FieldChange>`로) |
| `HistoryField` | `EPIC`, `ASSIGNEE`, `SUBTASK_ADD`, `SUBTASK_DONE`, `SUBTASK_UNDONE`, `SUBTASK_DELETE`, `SUBTASK_ASSIGNEE` 추가 |
| `TaskHistory` | `hide()` 제거(숨김 칼럼·조회 조건은 유지) |
| `MemberRepository` | `findByEmployeeNo`, `existsByEmployeeNo`, `countByAdmin` 제거, `findByEmail` 추가 |
| `TaskRepository` | `search`의 팀 조건을 스페이스 조건으로, 작성자 조건 추가. 보드·요약·내 업무 쿼리 추가 |
| `TaskHistoryRepository` | 최근 활동, 최근 완료 업무 수 추가 |
| `TaskService` | 수정 요청의 `version`이 엔티티와 다르면 `TASK_CONFLICT`. 팀·관리자 검사를 `SpaceAccess`로 교체, 에픽·담당자 확인(같은 스페이스, 현재 멤버), 하위 작업 함께 등록. 삭제: 멤버 확인 → 삭제 기록 저장 → 하위 작업·히스토리·업무 순서로 영구 삭제 → 로그 한 줄 |
| `TaskStatus` | `ON_HOLD`, `CANCELED` 제거. 단 `common.js`의 `LABELS.status`에는 보류·취소 이름을 남긴다(옛 히스토리 "진행중 → 보류" 표시용) |
| `HistoryAction` | `DELETE` 제거 |
| `TaskHistoryRepository`, `SubtaskRepository` | 업무별 일괄 삭제(`@Modifying @Query("delete from ... where task.id = :taskId")`) |
| `AuthService`, `MemberService` | 이메일 로그인, 가입 간소화, 이메일 변경 시 비밀번호 확인, `unlock()` 제거 |
| `LoginCheckInterceptor` | `@AdminOnly` 검사 제거 |
| `GlobalExceptionHandler` | `ObjectOptimisticLockingFailureException`(낙관적 잠금 실패)을 `TASK_CONFLICT`로 바꿔 응답 |
| `WebConfig` | 인터셉터 예외 경로에서 `/api/teams` 제거 |
| `ErrorCode` | 추가: `SPACE_NOT_FOUND`, `ALREADY_SPACE_MEMBER`, `OWNER_CANNOT_LEAVE`, `NOT_SPACE_MEMBER`(주인 넘기기·담당자 대상), `SUBTASK_NOT_FOUND`, `EPIC_NOT_FOUND`, `DUPLICATE_EPIC_NAME`, `EPIC_NOT_EMPTY`, `TASK_CONFLICT`(409). 제거: `INVALID_TEAM`, `SAME_TEAM`, `DUPLICATE_EMPLOYEE_NO`, `REQUEST_*`, `LAST_ADMIN`, `HISTORY_NOT_FOUND`, `INVALID_PROGRESS_STATUS`, `TASK_NOT_DELETABLE`. 메시지 변경: `INVALID_CREDENTIALS`, `ACCOUNT_LOCKED`, `REASON_REQUIRED`, `MEMBER_NOT_FOUND`(초대용 문구) |
| `SignupRequest`, `LoginRequest`, `UpdateProfileRequest` | 6.1 본문대로 |
| `TaskCreateRequest`, `TaskUpdateRequest`, `TaskSearchCondition` | `epicId`·`assigneeId`·`subtasks` 추가, `progress` 제거, `mine`·`epicId` 추가 |
| `TaskDetailResponse`, `TaskListResponse`, `MemberResponse` | 6.3, 6.1대로 |
| `MemberPageController`, `TaskPageController` | `/` → `/spaces`, 업무 목록·등록 주소를 스페이스 아래로 |
| `nav.jsp` | 7.1 메뉴 |
| `signup.jsp`·`signup.js`, `login.jsp`·`login.js` | 이메일 기준 |
| `mypage.jsp`·`mypage.js` | 요청 영역 제거, 이메일 변경 시 비밀번호 입력 |
| `tasks/*.jsp`, `task-list.js`, `task-form.js`, `task-detail.js` | 스페이스 주소, 진행도 입력 제거, 에픽·담당자 선택, 하위 작업(담당자 포함), 삭제 경고창, 히스토리 삭제 요청 버튼 제거 |
| `common.js` | `LABELS`에서 요청 관련 제거·하위 작업 필드 추가, 진행도 표시 함수, `historyText`·`valueText` 공용화(요약에서 재사용). **선택 부품 2개 추가**: `memberPicker(input, spaceId, onSelect)`(담당자 검색), `epicPicker(input, spaceId, onSelect)`(에픽 선택창). 업무 등록·수정·상세의 모든 담당자·에픽 칸에서 같은 함수를 쓴다 |

### 9.2 권한 검사 방식
```java
// 스페이스 권한 검사. 멤버·주인 확인을 서비스마다 따로 쓰지 않고 여기서만 한다
@Component
@RequiredArgsConstructor
public class SpaceAccess {

    private final SpaceRepository spaceRepository;
    private final SpaceMemberRepository spaceMemberRepository;

    // 멤버가 아니면 403
    public Space requireMember(Long spaceId, Member member) { ... }

    // 주인이 아니면 403
    public Space requireOwner(Long spaceId, Member member) { ... }
}
```
- 업무 API는 업무의 `space.id`로 `requireMember`를 부른다.
- 작성자가 나갔는지("(나감)")는 `space_members`에 그 회원이 있는지로 판단한다. 목록·보드는 한 번에 멤버 id 목록을 조회해 비교한다(N+1 방지).

### 9.3 DB 변경 (코드 배포 직전, 백업 후 직접 실행)
운영 DB의 `SHOW CREATE TABLE`(`members`, `tasks`, `task_histories`, `requests`, 2026-11-28 받음)을 기준으로 썼다. 새 테이블도 기존 규칙(칼럼 `COMMENT`, `datetime` + `DEFAULT CURRENT_TIMESTAMP`, 이름 `uk_`·`fk_`·`idx_`, `utf8mb4_0900_ai_ci`)을 따른다.

> **주의 — `tasks.updated_at`는 `ON UPDATE CURRENT_TIMESTAMP`다.** `UPDATE tasks ...`를 그냥 실행하면 모든 업무의 수정일이 이전한 시각으로 바뀌어 목록 정렬·보드 완료 칸(14일)·요약 숫자가 틀어진다. 아래 `UPDATE tasks`는 모두 `updated_at = updated_at`을 함께 넣어 수정일을 지킨다. (`ALTER TABLE`은 수정일을 바꾸지 않는다.)

```sql
-- 0. 확인
-- 이메일 중복은 uk_members_email(utf8mb4_0900_ai_ci, 대소문자 무시)이 이미 막고 있다. 앞뒤 공백만 확인
SELECT id, email FROM members WHERE email <> TRIM(email);

-- 1. 요청 기능 제거 (task_histories를 참조하므로 가장 먼저)
DROP TABLE `requests`;

-- 2. 소프트 삭제된 업무를 영구 삭제 (이후 단계에서 다룰 필요가 없도록 먼저)
DELETE h FROM task_histories h JOIN tasks k ON k.id = h.task_id WHERE k.deleted_at IS NOT NULL;
DELETE FROM tasks WHERE deleted_at IS NOT NULL;
-- 남은 DELETE 히스토리가 없는지 확인 (0이어야 6번의 ENUM 변경이 된다)
SELECT COUNT(*) FROM task_histories WHERE action = 'DELETE';

-- 3. 스페이스, 스페이스 멤버
CREATE TABLE `spaces` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '스페이스 번호',
  `name` varchar(100) NOT NULL COMMENT '스페이스 이름',
  `owner_id` bigint NOT NULL COMMENT '주인 (만든 사람, 넘길 수 있음)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '만든 날',
  `legacy_team` varchar(50) DEFAULT NULL COMMENT '이전 작업용 (10번에서 삭제)',
  PRIMARY KEY (`id`),
  KEY `fk_spaces_owner` (`owner_id`),
  CONSTRAINT `fk_spaces_owner` FOREIGN KEY (`owner_id`) REFERENCES `members` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='스페이스';

CREATE TABLE `space_members` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '번호',
  `space_id` bigint NOT NULL COMMENT '스페이스',
  `member_id` bigint NOT NULL COMMENT '회원',
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '들어온 날',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_space_members` (`space_id`,`member_id`),
  KEY `fk_space_members_member` (`member_id`),
  CONSTRAINT `fk_space_members_space` FOREIGN KEY (`space_id`) REFERENCES `spaces` (`id`),
  CONSTRAINT `fk_space_members_member` FOREIGN KEY (`member_id`) REFERENCES `members` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='스페이스 멤버';

-- 팀마다 스페이스 1개. 주인 = 그 팀에서 가장 먼저 가입한 회원, 현재 회원이 없는 팀은 그 팀 업무를 가장 먼저 쓴 사람 (D1)
INSERT INTO spaces (name, owner_id, legacy_team)
SELECT CASE t.team WHEN 'ECM1' THEN 'ECM1팀' WHEN 'ECM2' THEN 'ECM2팀' WHEN 'DB1' THEN 'DB1팀'
                   WHEN 'DB2' THEN 'DB2팀' WHEN 'EDM' THEN 'EDM팀' WHEN 'PPR' THEN 'PPR팀'
                   WHEN 'BD1' THEN '기술2본부 BD1팀' WHEN 'BD2' THEN '기술2본부 BD2팀' ELSE t.team END,
       COALESCE((SELECT m.id FROM members m WHERE m.team = t.team ORDER BY m.created_at, m.id LIMIT 1),
                (SELECT MIN(k.writer_id) FROM tasks k WHERE k.team = t.team)),
       t.team
FROM (SELECT team FROM members UNION SELECT team FROM tasks) t;

-- 멤버 = 지금 그 팀 회원 + 그 팀 업무를 쓴 적 있는 회원 (UNION이 중복을 없앰)
INSERT INTO space_members (space_id, member_id)
SELECT s.id, x.member_id
FROM spaces s
JOIN (SELECT team, id AS member_id FROM members
      UNION SELECT team, writer_id FROM tasks) x ON x.team = s.legacy_team;

-- 4. 에픽 (스페이스마다 "기존 업무")
CREATE TABLE `epics` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '에픽 번호',
  `space_id` bigint NOT NULL COMMENT '스페이스',
  `name` varchar(100) NOT NULL COMMENT '에픽 이름 (스페이스 안에서 중복 불가)',
  `description` varchar(1000) DEFAULT NULL COMMENT '설명',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '만든 날',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_epics_space_name` (`space_id`,`name`),
  CONSTRAINT `fk_epics_space` FOREIGN KEY (`space_id`) REFERENCES `spaces` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='에픽';

INSERT INTO epics (space_id, name) SELECT id, '기존 업무' FROM spaces;

-- 5. 업무
ALTER TABLE `tasks`
  ADD COLUMN `space_id` bigint DEFAULT NULL COMMENT '스페이스' AFTER `writer_id`,
  ADD COLUMN `epic_id` bigint DEFAULT NULL COMMENT '에픽' AFTER `space_id`,
  ADD COLUMN `assignee_id` bigint DEFAULT NULL COMMENT '담당자' AFTER `epic_id`,
  ADD COLUMN `version` int NOT NULL DEFAULT '0' COMMENT '동시 수정 확인용 버전',
  MODIFY `progress` tinyint DEFAULT NULL COMMENT '진행도 (0~100, 하위 작업이 없고 완료가 아니면 NULL)';

UPDATE tasks k JOIN spaces s ON s.legacy_team = k.team
   SET k.space_id = s.id, k.updated_at = k.updated_at;
UPDATE tasks k JOIN epics e ON e.space_id = k.space_id
   SET k.epic_id = e.id, k.updated_at = k.updated_at;
UPDATE tasks SET assignee_id = writer_id, updated_at = updated_at;
-- 상태 3개로: 보류 → 진행중, 취소 → 완료
UPDATE tasks SET status = 'IN_PROGRESS', updated_at = updated_at WHERE status = 'ON_HOLD';
UPDATE tasks SET status = 'DONE', updated_at = updated_at WHERE status = 'CANCELED';
-- 진행도: 완료는 100, 나머지는 없음
UPDATE tasks SET progress = CASE WHEN status = 'DONE' THEN 100 ELSE NULL END, updated_at = updated_at;

ALTER TABLE `tasks`
  MODIFY `writer_id` bigint NOT NULL COMMENT '작성자 (바뀌지 않음)',
  MODIFY `space_id` bigint NOT NULL COMMENT '스페이스',
  MODIFY `epic_id` bigint NOT NULL COMMENT '에픽',
  MODIFY `assignee_id` bigint NOT NULL COMMENT '담당자',
  MODIFY `status` enum('WAITING','IN_PROGRESS','DONE') NOT NULL DEFAULT 'WAITING' COMMENT '진행상태',
  DROP INDEX `idx_tasks_team_updated_at`,
  DROP COLUMN `team`,
  DROP COLUMN `deleted_at`,
  ADD KEY `idx_tasks_space_updated_at` (`space_id`,`updated_at`),
  ADD KEY `fk_tasks_epic` (`epic_id`),
  ADD KEY `fk_tasks_assignee` (`assignee_id`),
  ADD CONSTRAINT `fk_tasks_space` FOREIGN KEY (`space_id`) REFERENCES `spaces` (`id`),
  ADD CONSTRAINT `fk_tasks_epic` FOREIGN KEY (`epic_id`) REFERENCES `epics` (`id`),
  ADD CONSTRAINT `fk_tasks_assignee` FOREIGN KEY (`assignee_id`) REFERENCES `members` (`id`);
-- chk_tasks_progress(0~100)는 그대로 둔다. NULL은 CHECK를 통과한다.

-- 6. 히스토리
ALTER TABLE `task_histories`
  MODIFY `action` enum('CREATE','UPDATE') NOT NULL COMMENT '동작 (등록/수정)',
  MODIFY `field` enum('TITLE','CONTENT','IMPORTANCE','DUE_DATE','PROGRESS','STATUS',
                      'EPIC','ASSIGNEE','SUBTASK_ADD','SUBTASK_DONE','SUBTASK_UNDONE','SUBTASK_DELETE','SUBTASK_ASSIGNEE')
          DEFAULT NULL COMMENT '변경 항목 (UPDATE일 때만)',
  MODIFY `reason` varchar(500) DEFAULT NULL COMMENT '변경 사유 (마감일 변경 시 필수)',
  MODIFY `is_hidden` enum('Y','N') NOT NULL DEFAULT 'N' COMMENT '숨김 여부 (기존 히스토리 삭제 승인분만 Y)',
  ADD KEY `idx_task_histories_created_at` (`created_at`);

-- 7. 하위 작업
CREATE TABLE `subtasks` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '하위 작업 번호',
  `task_id` bigint NOT NULL COMMENT '업무',
  `assignee_id` bigint NOT NULL COMMENT '담당자',
  `title` varchar(200) NOT NULL COMMENT '제목',
  `is_done` enum('Y','N') NOT NULL DEFAULT 'N' COMMENT '완료 여부',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일',
  PRIMARY KEY (`id`),
  KEY `idx_subtasks_task_id` (`task_id`),
  KEY `fk_subtasks_assignee` (`assignee_id`),
  CONSTRAINT `fk_subtasks_task` FOREIGN KEY (`task_id`) REFERENCES `tasks` (`id`),
  CONSTRAINT `fk_subtasks_assignee` FOREIGN KEY (`assignee_id`) REFERENCES `members` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='하위 작업';

-- 8. 삭제 기록 (지운 대상과는 FK로 묶지 않는다)
CREATE TABLE `deletion_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '삭제 기록 번호',
  `space_id` bigint NOT NULL COMMENT '스페이스',
  `target_type` enum('TASK','EPIC') NOT NULL COMMENT '지운 대상 종류',
  `title` varchar(200) NOT NULL COMMENT '지운 업무 제목 또는 에픽 이름',
  `epic_name` varchar(100) DEFAULT NULL COMMENT '업무가 속했던 에픽 (업무일 때만)',
  `deleted_by` bigint NOT NULL COMMENT '지운 사람',
  `deleted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '지운 시각',
  PRIMARY KEY (`id`),
  KEY `idx_deletion_logs_space_deleted_at` (`space_id`,`deleted_at`),
  KEY `fk_deletion_logs_deleted_by` (`deleted_by`),
  CONSTRAINT `fk_deletion_logs_space` FOREIGN KEY (`space_id`) REFERENCES `spaces` (`id`),
  CONSTRAINT `fk_deletion_logs_deleted_by` FOREIGN KEY (`deleted_by`) REFERENCES `members` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='업무·에픽 삭제 기록';

-- 9. 회원: 사원번호·팀·관리자 제거, 이메일 정리
UPDATE members SET email = LOWER(TRIM(email));
ALTER TABLE `members`
  DROP INDEX `uk_members_employee_no`,
  DROP COLUMN `employee_no`,
  DROP COLUMN `team`,
  DROP COLUMN `is_admin`,
  MODIFY `email` varchar(255) NOT NULL COMMENT '이메일 (로그인 아이디, 소문자로 저장)';

-- 10. 이전 작업용 칼럼 정리
ALTER TABLE `spaces` DROP COLUMN `legacy_team`;
```
- 실행 전 전체 백업을 받는다. 2번의 영구 삭제는 되돌릴 수 없으므로 백업이 기존 소프트 삭제 업무의 유일한 사본이다. 백업 보관 기간을 정해 둔다.
- 운영 DB에 바로 하지 말고, 운영 DB를 복사한 테스트 DB에서 이 SQL과 새 코드를 먼저 돌려 본다.
- 하위 작업 삭제는 실제 삭제로 하고, 기록은 히스토리 `SUBTASK_DELETE`에 제목으로 남긴다.
- 서버 시간대는 한국 시간(Asia/Seoul)이다. 주간보고·요약의 날짜 계산은 서버 시간 기준이다.

### 9.4 단계별 작업 (커밋 단위)
| 단계 | 커밋 | 완료 기준 |
|---|---|---|
| 0 | 10.2 결정 확정, 운영 DDL 확인, 9.3 SQL 확정 | 명세서 갱신 |
| 1 | `- 스페이스 엔티티, 권한 검사` | `Space`, `SpaceMember`, `SpaceAccess` |
| 2 | `- 스페이스 만들기, 초대, 내보내기, 나가기, 주인 넘기기` | FR-SPC-01~12 |
| 3 | `- 업무를 스페이스 기준으로` | FR-TSK-01~04, 07 |
| 4 | `- 이메일 로그인, 회원가입 간소화` | FR-MEM-01~09 |
| 5 | `- 팀, 관리자, 요청 기능 제거` | 5.7 |
| 6 | `- 진행도 자동 계산 전환` | FR-SUB-05, 11, 12, 15 |
| 6-1 | `- 에픽`, `- 업무·하위 작업 담당자`, `- 삭제 기록` | 5.3-1, FR-TSK-05·08~10·12~15 |
| 7 | `- 하위 작업` | FR-SUB-01~04, 06~09, 11~14 |
| 8 | `- 보드 조회`, `- 보드 상태 변경`, `- 보드 필터, 스윔레인` | 5.5 |
| 9 | `- 요약 조회`, `- 주간보고 작성` | 5.6 |
| 10 | `- 내 업무` | FR-TSK-05, 06 |
| 11 | (Could) 스페이스 삭제, 기간 선택, WIP 제한, 저장 | 각 C 항목 |
| 12 | 11장 시나리오로 수동 확인 | 전 항목 통과 |

> 1~7단계는 DB 이전(9.3 전체)과 함께 **한 번에 배포**한다. 중간 상태(팀과 스페이스가 섞인 상태)로는 서버가 `validate`를 통과하지 못한다.

---

## 10. 결정 사항

### 10.1 확정
| 내용 | 결정 |
|---|---|
| 진행도 | 하위 작업 없으면 없음, 완료면 100, 하위 작업 있으면 완료 비율 |
| 팀 | 없앰. 스페이스로 대체 |
| 초대 | 스페이스 주인이 이메일로 초대 |
| 내보내기 | 스페이스 주인이 함 |
| 권한 요청·팀 변경 요청 | 없앰 |
| 히스토리 삭제 | 없앰 (기존 숨김은 유지) |
| 시스템 관리자 | 없앰 |
| 회원가입·로그인 | 이름·이메일·비밀번호, 이메일 로그인, 대소문자 무시, 중복 금지 |
| 주간보고 | 주 시작 월요일, 기본 범위 내 업무, 완료한 업무와 완료한 하위 작업만, 5.6 형식. 남의 업무 안에서 내가 완료한 하위 작업도 업무와 함께 넣음 |
| 에픽 | 업무마다 필수. 주제라 담당자 없음. 등록·검색·수정·삭제 |
| 담당자 | 업무·하위 작업 모두 필수, 기본값은 둘 다 작성자(만드는 사람), 멤버 누구나 수정. 담당자 선택은 검색형, 에픽 선택은 선택창(5.3-2) |
| 나간 담당자 | 그대로 두고 "(나감)" 표시, 멤버 누구나 담당자 변경 |
| 수정·삭제 권한 | 멤버 누구나 제한 없이. 수정은 히스토리, 삭제는 삭제 기록으로 추적 |
| 이메일 인증 | 보류 (다른 사람 이메일로 가입할 수 있는 위험을 받아들임) |
| 비밀번호 | 기존 변경 기능만 사용 (찾기·초기화 없음) |
| 업무 상태 | 대기중·진행중·완료 3개 (보류·취소 제거). 보드 칸도 같은 3개 |
| 진행하다 접는 업무 | 완료로 처리. 미완료 하위 작업이 있어도 확인 후 완료 가능 |
| 업무 삭제 | 멤버 누구나 상태 상관없이 삭제. 업무·하위 작업·히스토리 영구 삭제, 삭제 전 경고 확인창, 삭제 기록(`deletion_logs`)과 서버 로그에 기록 |

### 10.2 확정 (2026-11-28 추가)
| 내용 | 결정 |
|---|---|
| 기존 팀 데이터 이전 | 팀마다 스페이스 1개, 주인 = 그 팀에서 가장 먼저 가입한 회원, 멤버 = 현재 팀원 + 그 팀 업무를 쓴 회원 |
| 내보낸 사람의 업무 | 스페이스에 남고 "(나감)" 표시, 남은 멤버가 이어서 수정 |
| 초대 | 수락 절차 없음 (바로 멤버) |
| 회원 탈퇴 | 보류 (1차 없음) |
| 주인 퇴사·비밀번호 분실 | 1차는 DB에서 직접 처리 |
| 동시 수정 | 버전 번호로 막음 (FR-TSK-16) |
| 스페이스 삭제 | 영구 삭제 + 이름 입력 확인 (FR-SPC-13) |
| 보드 완료 칸 | 최근 14일 |
| 하위 작업이 모두 끝나면 | 업무 자동 완료 |
| 미완료 하위 작업이 남았는데 완료로 바꾸면 | 확인 후 완료 |
| 테스트 코드 | 쓰지 않는다. 11장 수동 시나리오로 확인 |
| 서버 시간대 | 한국 시간 (Asia/Seoul) |
| DB 이전 | 9.3 SQL을 직접 실행 |

### 10.3 제안값으로 진행 (바꿀 때만 알려 주세요)
| # | 내용 | 제안값 |
|---|---|---|
| D7 | 최근 완료 집계에서 숨김 히스토리 | 세지 않음 |
| D8 | 팀 업무량 기준 | 미완료만 (상태 개요는 전체) |
| D12 | 하위 작업 삭제 | 실제 삭제 + 히스토리 기록 |
| D13 | 스페이스당 업무가 아주 많을 때 보드 상한 | 1차는 없음 |
| D19 | 업무가 있는 에픽 삭제 | 막음 (업무를 옮긴 뒤 삭제) |
| D20 | 새 스페이스의 기본 에픽 | "기본" 에픽 자동 생성 |
| D21 | 에픽·담당자 | 1차에 넣음 |

---

## 11. 확인 시나리오 (수동)

**회원**
| # | 시나리오 | 기대 결과 |
|---|---|---|
| T1 | 이름·이메일·비밀번호로 가입 | 가입 성공, 사원번호·팀 입력 없음 |
| T2 | `Hong@A.com`으로 가입된 상태에서 `hong@a.com ` 가입 | `DUPLICATE_EMAIL` |
| T3 | `HONG@a.com`으로 로그인 | 성공 |
| T4 | 비밀번호 5회 틀림 | 15분 잠금, 새 메시지. 15분 뒤 로그인 가능 |
| T5 | 마이페이지에서 비밀번호 없이 이메일 변경 | 실패. 비밀번호를 넣으면 성공, 새 이메일로 로그인 |
| T6 | `/admin/requests`, `/api/teams` 접속 | 404 |

**스페이스**
| # | 시나리오 | 기대 결과 |
|---|---|---|
| T10 | A가 스페이스 "통합 검색" 만들기 | A가 주인, 멤버 1명 |
| T11 | A가 B의 이메일로 초대 | B의 스페이스 목록에 바로 보임 |
| T12 | 가입 안 된 이메일 / 이미 멤버인 이메일 초대 | `MEMBER_NOT_FOUND` / `ALREADY_SPACE_MEMBER` |
| T13 | B가 초대 API 호출 | 403 |
| T14 | C(멤버 아님)가 스페이스 업무 주소 열기 | 403 |
| T15 | A가 B 내보내기 | B는 다음 요청부터 403, B가 쓴 업무는 남고 "(나감)" 표시 |
| T16 | A가 나가기 | `OWNER_CANNOT_LEAVE`. B에게 주인을 넘긴 뒤 나가기 성공 |
| T17 | B(멤버)가 A가 쓴 업무 수정 | 성공, 히스토리에 B로 기록 |
| T18 | B(멤버)가 A가 쓴 완료 업무 삭제 | 경고창 후 삭제 성공. 최근 활동에 "B님이 [제목] 업무를 삭제했습니다", `deletion_logs`에 1건 |
| T18-1 | A(작성자)가 히스토리 5건·하위 작업 3건인 진행중 업무 삭제 | 경고창에 "히스토리 5건, 하위 작업 3건" 표시. 취소하면 그대로, 확인하면 업무·하위 작업·히스토리 모두 DB에서 사라짐, 서버 로그에 1줄 |
| T18-2 | 스페이스 밖 회원이 삭제 API 호출 | 403 |

**데이터 이전**
| # | 시나리오 | 기대 결과 |
|---|---|---|
| T20 | 이전 후 기존 ECM1팀 회원 로그인 | "ECM1팀" 스페이스가 보이고 기존 업무가 그대로 |
| T21 | 이전에 ECM1 → DB1로 팀을 옮긴 회원 | ECM1팀·DB1팀 스페이스 둘 다 멤버, 자기 옛 업무가 보임 |
| T22 | 이전 후 진행도 | 완료 업무 100, 나머지 `-` |

**하위 작업**
| # | 시나리오 | 기대 결과 |
|---|---|---|
| T30 | 대기중 업무에 하위 작업 3개 추가 | 0% (0/3), 대기중 그대로 |
| T31 | 1개 완료 | 33% (1/3), 진행중, 히스토리 SUBTASK_DONE·PROGRESS·STATUS |
| T32 | 나머지 2개 완료 | 100%, 완료 |
| T33 | 완료 업무에 하위 작업 추가 | 75% (3/4), 진행중 |
| T34 | 하위 작업 모두 삭제 | 진행도 `-` (완료 상태였으면 100) |
| T35 | 하위 작업 2/5인 진행중 업무를 완료로 변경 | 확인창 후 완료, 진행도 100, 남은 하위 작업 3개는 체크 안 된 채 남음 |
| T36 | 다른 업무의 하위 작업 id로 수정 | 404 `SUBTASK_NOT_FOUND` |
| T37 | 마감일을 사유 없이 변경 | `REASON_REQUIRED` (새 메시지) |

**보드·요약**
| # | 시나리오 | 기대 결과 |
|---|---|---|
| T40 | 보드 접속 | 현재 스페이스 업무만, 3칸, 개수 맞음, 카드에 에픽·담당자 |
| T60 | 에픽 없이 업무 등록 API 호출 | `VALIDATION_FAILED` |
| T61 | 담당자를 건드리지 않고 업무 등록 | 작성자가 담당자. 업무 담당자가 김철수인 업무에 내가 하위 작업을 추가하면 하위 작업 담당자는 나 |
| T68 | 담당자 칸 클릭 → "김" 입력 | 이름이나 이메일에 "김"이 들어간 현재 멤버만 보임. 고르면 칸에 "김철수" 들어가고 목록 닫힘 |
| T69 | 담당자 검색 결과 없음 | "일치하는 멤버가 없습니다." |
| T70 | 에픽 칸 클릭 | 에픽 선택창이 열리고 전체 에픽 목록(이름순)이 보임 |
| T71 | 선택창에 "검색" 입력 후 [검색] | "검색"이 들어간 에픽만 보임. 하나 누르면 칸에 들어가고 창 닫힘 |
| T72 | 선택창에 "새 기능" 입력 후 [등록] | "새 기능" 에픽이 만들어지고 칸에 선택된 채로 창 닫힘. 에픽 화면에도 보임 |
| T73 | 이미 있는 이름으로 [등록] | 새로 만들지 않고 그 에픽을 선택 |
| T74 | 검색어가 비어 있을 때 [등록] | 버튼 비활성화 |
| T62 | 업무 담당자를 홍길동 → 김철수로 변경 | 히스토리 "담당자: 홍길동 → 김철수", 팀 업무량이 김철수로 옮겨감 |
| T63 | 담당자 김철수를 스페이스에서 내보냄 | 업무·하위 작업에 "김철수(나감)", 담당자 선택 목록에는 김철수 없음 |
| T64 | 업무 3건이 있는 에픽 삭제 | `EPIC_NOT_EMPTY`. 업무를 다른 에픽으로 옮긴 뒤 삭제 성공, 삭제 기록 1건 |
| T65 | 같은 스페이스에 같은 이름 에픽 등록 | `DUPLICATE_EPIC_NAME` |
| T66 | 에픽 화면 | 에픽별 업무 수·진행률, 이름 검색 동작 |
| T67 | 이전 후 기존 업무 | 모두 "기존 업무" 에픽, 담당자 = 작성자 |
| T41 | 하위 작업 없는 진행중 업무를 완료로 끌기 | 완료 칸, 100%, 히스토리 2건 |
| T42 | 하위 작업 2/5 업무를 완료로 끌기 | 확인창. 취소하면 원래 칸, 확인하면 완료·100% |
| T43 | 하위 작업 없는 완료 업무를 진행중으로 끌기 | 진행중, 진행도 `-` |
| T44 | 15일 전에 완료된 업무 | 완료 칸에 없음, 업무 목록에는 있음 |
| T45 | 업무 삭제 후 보드·요약 | 건수·지연 목록·최근 활동 어디에도 없음 |
| T46 | 업무 0건 스페이스 요약 | 모든 위젯 "업무가 없습니다.", 오류 없음 |
| T47 | 최근 7일 카드 | 5.6 계산식대로 센 값과 같음 |
| T47-1 | 최근 활동이 45건인 스페이스 | 처음 20건, 스크롤하면 40건, 45건에서 끝. 날짜 머리(오늘/어제/날짜)와 상대 시간 표시 |
| T50 | 이번 주 화요일에 완료한, 내가 담당자인 업무 2건, 지난주 완료 1건 | 주간보고 카드 "완료 2건", 보고서에 2건만 |
| T50-1 | 김철수 담당 업무(진행중) 안에서 내가 맡은 하위 작업 "버튼 디자인"을 이번 주에 완료 | 보고서에 "N. 화면 개편 /    - 버튼 디자인" (그 업무의 다른 하위 작업은 안 나옴) |
| T50-2 | 내가 썼지만 담당자가 김철수인 완료 업무 | 내 보고서에 없음, 김철수 보고서에 있음 |
| T51 | 이번 주에 완료했다가 다시 진행중으로 돌린 업무 | 보고서에 없음 |
| T52 | 하위 작업 3개 중 A, B만 끝내고 완료한 업무 | 업무 아래 "   - A, B"만, 미완료 하위 작업은 안 나옴 |
| T52-1 | 보고서 글자 | 5.6 형식과 한 글자도 다르지 않음 (첫 줄 기간, `1. 제목`, `   - 하위1, 하위2`) |
| T53 | 범위를 스페이스 전체로 | 담당자별로 묶여 나옴 |
| T54 | 보고서 내용을 고친 뒤 [복사] | 고친 내용이 클립보드에 들어감, "복사했습니다." |
| T55 | HTTP(보안 연결 아님)로 접속해 [복사] | 대체 방식으로 복사 성공 |
| T56 | [이전 주] 두 번 → [다음 주] | 해당 주 보고서, 이번 주에서 [다음 주] 비활성화 |
| T57 | 이번 주 완료 업무 0건 | "이번 주에 완료한 업무가 없습니다." |
| T48 | 제목에 `<script>`가 들어간 업무 | 모든 화면에서 글자로만 표시 |
| T49 | 내 업무 화면 | 여러 스페이스에서 내가 담당자인 업무(하위 작업 담당 포함)가 스페이스 이름과 함께 보임 |
| T80 | A와 B가 같은 업무 수정 화면을 연 뒤 A 저장, 이어서 B 저장 | A는 성공, B는 `TASK_CONFLICT` 메시지 후 최신 내용으로 다시 불러옴 |
| T81 | B가 오래된 보드 화면에서 카드 이동 (A가 그 사이 수정) | `TASK_CONFLICT`, 카드 원래 칸으로, 보드 다시 불러옴 |
| T82 | 주인이 스페이스 삭제, 이름을 다르게 입력 | [삭제] 비활성화 |
| T83 | 주인이 스페이스 삭제, 이름 맞게 입력 | 에픽·업무·하위 작업·히스토리·삭제 기록·멤버 모두 DB에서 사라짐, 모든 멤버 목록에서 사라짐, 서버 로그 1줄 |
| T84 | 멤버(주인 아님)가 스페이스 삭제 API 호출 | 403 |
| T85 | 9.3 이전 후 기존 업무의 수정일 | 이전 전과 같음 (`updated_at`이 바뀌지 않음) |
