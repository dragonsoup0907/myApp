# "왜 이렇게 했어요?" 예상 질문과 답

지금 코드(브랜치 `claude/friendly-planck-wazusb`) 기준. 답 뒤의 `파일`은 그 내용이 있는 곳.

---

## 1. 전체 구조

**Q. Spring Boot를 안 쓰고 Spring MVC + Java Config로 만든 이유는?**
A. 처음 앱이 WAR를 외부 Tomcat에 올리는 구조였고, 설정을 직접 보면서 이해하려고 그대로 유지했다. Boot BOM은 라이브러리 버전 관리에만 쓴다. (`pom.xml`, `config/*`)

**Q. 설정 클래스를 RootConfig / JpaConfig / WebConfig로 나눈 이유는?**
A. 웹과 상관없는 것(서비스, DB, 트랜잭션)은 Root, 웹(컨트롤러, 인터셉터, JSP)은 Servlet 설정으로 나눴다. 서비스가 웹 설정에 기대지 않게 하려고. (`WebAppInitializer`)

**Q. web.xml이 없는데?**
A. `AbstractAnnotationConfigDispatcherServletInitializer`를 상속하면 Tomcat이 시작할 때 이 클래스를 찾아 실행한다. (`WebAppInitializer`)

**Q. 패키지를 domain / repository / service / dto / controller(api, page)로 나눈 이유는?**
A. 역할별로 나눴다. 업무 규칙은 domain, DB 조회는 repository, 트랜잭션과 흐름은 service, 요청·응답 모양은 dto, 주소 연결은 controller. 화면 주소(page)와 JSON API(api)는 응답 방식이 달라서 따로 둔다.

**Q. 화면을 JSP + 순수 JS로 만든 이유는?**
A. 처음 앱의 방식(JSP는 틀만, 데이터는 fetch로 API 호출)을 그대로 따랐다. 라이브러리를 추가하지 않는 것도 원칙으로 정했다.

---

## 2. 설정

**Q. `hbm2ddl.auto=validate`인 이유는?**
A. 테이블은 `docs/schema.sql`로 직접 만들고, 엔티티와 테이블이 다르면 서버가 시작할 때 바로 실패하게 해서 실수를 빨리 찾으려고. `create`/`update`는 운영 DB를 자동으로 바꿀 위험이 있다. (`JpaConfig`)

**Q. `CamelCaseToUnderscoresNamingStrategy`는?**
A. 필드 `loginFailCount` → 칼럼 `login_fail_count`로 자동 변환한다. Spring Boot 기본값과 같다. (`JpaConfig`)

**Q. DB 접속 정보는 어디 있나?**
A. `jdbc-${spring.profiles.active}.properties`. 소스에 넣지 않고 환경별 파일로 두고, git에도 올리지 않는다(`.gitignore`). (`JpaConfig`)

**Q. HikariCP를 쓰는 이유는?**
A. 연결을 미리 만들어 두고 다시 쓰는 커넥션 풀. 요청마다 새로 연결하면 느리다. (`JpaConfig`)

**Q. 정적 파일(JS)에 `CacheControl.noCache()`를 건 이유는?**
A. 배포 뒤 브라우저가 예전 `common.js`를 써서 오류가 난 적이 있다. 매번 바뀌었는지 서버에 확인하고, 안 바뀌었으면 304만 받으므로 느려지지 않는다. (`WebConfig`)

**Q. CharacterEncodingFilter의 `true`는?**
A. 요청·응답 모두 UTF-8로 강제. 한글 깨짐 방지. (`WebAppInitializer`)

**Q. 로그 설정에서 SQL과 바인딩 값까지 찍는 이유는?**
A. 개발 중 쿼리 확인용. 운영에서는 개인정보가 로그에 남으므로 끈다. (`logback.xml`)

---

## 3. 로그인·보안

**Q. Spring Security를 안 쓰고 인터셉터로 로그인을 확인한 이유는?**
A. 필요한 기능이 "로그인했는가" 하나라서, 처음 앱의 `LoginCheckInterceptor` 방식을 유지했다. 비밀번호 해시만 `spring-security-crypto`(BCrypt)를 쓴다. (`LoginCheckInterceptor`)

**Q. 세션에 회원 객체가 아니라 id만 넣는 이유는?**
A. 매 요청 DB에서 다시 읽으면 이름·이메일 변경이 바로 반영되고 세션이 가볍다. (`LoginCheckInterceptor`)

**Q. 로그인할 때 기존 세션을 버리고 새로 만드는 이유는?**
A. 세션 고정 공격 방지. 로그인 전 세션 id를 공격자가 알고 있어도 로그인 후에는 쓸 수 없다. (`AuthApiController`)

**Q. 비밀번호를 BCrypt로 저장하는 이유는?**
A. 단방향이라 DB가 새어도 원래 비밀번호를 되돌릴 수 없고, 같은 비밀번호도 매번 다른 값으로 저장된다(솔트). (`RootConfig`)

**Q. 비밀번호 최대 72자는?**
A. BCrypt가 읽는 최대 길이. 넘는 부분은 무시되므로 막는다. (`PasswordPolicy`)

**Q. 5번 틀리면 15분 잠그는 이유는?**
A. 비밀번호를 계속 대입하는 공격 방지. 관리자가 없으므로 15분 뒤 자동으로 풀린다. (`Member`)

**Q. 로그인 실패인데 왜 롤백하지 않나(`noRollbackFor`)?**
A. 실패 횟수와 잠금 시각은 저장돼야 해서 `BusinessException`이 나도 커밋한다. (`AuthService`)

**Q. 이메일을 소문자로 저장하는 이유는?**
A. `Hong@a.com`과 `hong@a.com`이 따로 가입되지 않게. 실제 메일 서비스도 대소문자를 구분하지 않는다. 가입·로그인·변경·초대 4곳에서 같은 규칙을 쓰도록 `EmailNormalizer`에 모았다. (`EmailNormalizer`)

**Q. `EmailNormalizer.normalize`에 null 검사가 있는 이유는?**
A. 마이페이지 수정(PATCH)은 이메일을 안 보낼 수 있다. 없으면 이름만 바꿀 때 NullPointerException이 난다.

**Q. 이메일을 바꿀 때 현재 비밀번호를 받는 이유는?**
A. 이메일이 로그인 아이디라서, 남이 잠깐 내 화면으로 아이디를 바꾸지 못하게. (`MemberService.updateProfile`)

**Q. 화면에서 `esc()`를 쓰는 이유는?**
A. 사용자 입력을 HTML에 그대로 넣으면 `<script>`가 실행될 수 있다(XSS). 모든 사용자 값은 `esc()`를 거친다. (`common.js`)

---

## 4. 엔티티·JPA

**Q. `@NoArgsConstructor(access = PROTECTED)`는?**
A. JPA가 객체를 만들 때 기본 생성자가 필요하다. 코드에서 빈 객체를 못 만들게 protected.

**Q. setter가 없는 이유는?**
A. 값은 `update()` 같은 메서드로만 바꾼다. 마감일 사유 필수, 진행도 계산 같은 규칙을 빠뜨리지 않게 한 곳에 모은다. (`Task`)

**Q. 모든 연관관계가 `FetchType.LAZY`인 이유는?**
A. 기본값 EAGER면 엔티티를 읽을 때마다 연관 객체도 같이 조회돼서 쿼리가 무거워진다. 필요한 곳에서만 `join fetch`로 함께 가져온다.

**Q. `@Enumerated(EnumType.STRING)`인 이유는?**
A. 순서 번호(ORDINAL)로 저장하면 enum 순서를 바꿀 때 데이터 뜻이 바뀐다.

**Q. `progress`가 `int`가 아니라 `Integer`인 이유는?**
A. "진행도 없음"(하위 작업이 없고 완료도 아님)을 null로 담으려고. (`Task`)

**Q. `@JdbcTypeCode(SqlTypes.TINYINT)`는?**
A. DB 칼럼이 TINYINT라서 맞춘다. 없으면 validate에서 타입이 달라 실패한다.

**Q. `YesNoConverter`는?**
A. DB의 `'Y'/'N'`을 boolean으로 바꾼다. 처음 앱(`is_admin`, `is_hidden`) 방식을 따랐다. (`Subtask.done`)

**Q. `TaskHistory`가 생성자 대신 `created()`, `updated()`인 이유는?**
A. 등록인지 수정인지가 이름으로 드러나고, 각자 필요한 값만 받는다. 히스토리는 수정하지 않으므로 생성자는 private.

**Q. `Space.isOwner()`에서 회원을 따로 조회하지 않는 이유는?**
A. LAZY 프록시도 id는 바로 알 수 있어서 쿼리 없이 비교한다.

**Q. 엔티티에 컬렉션(`@OneToMany`)이 없는 이유는?**
A. 처음 앱처럼 연관관계는 `ManyToOne` 한쪽만 둔다. 양방향은 맞춰야 할 것이 많아지고, 필요한 목록은 저장소 쿼리로 가져온다.

**Q. `Epic`과 `Subtask`에 `blankToNull()`이 똑같이 있는데?**
A. 빈 글자를 `""` 대신 null로 저장하려고. 엔티티가 다른 클래스에 기대지 않게 각자 두었다.

---

## 5. 업무 규칙 (진행도·상태)

**Q. 진행도를 직접 입력하지 않는 이유는?**
A. Jira처럼 하위 작업 완료 비율로 계산한다. 하위 작업이 없으면 진행도 없음, 완료면 100. 사람이 넣는 숫자보다 일관된다. (`Task.progressOf`)

**Q. 하위 작업이 모두 끝나면 업무가 자동 완료되는 이유는?**
A. 처음 앱의 "진행도 100이면 완료" 규칙을 이어 갔다. (Jira는 자동 완료 안 함) (`Task.applySubtaskChange`)

**Q. 미완료 하위 작업이 있어도 완료로 바꿀 수 있는 이유는?**
A. 진행하다 접는 업무도 완료로 처리하기로 했다. 남은 하위 작업은 체크 안 된 채 남아 "하지 않은 일"이 기록된다. 화면에서 확인창을 띄운다.

**Q. 진행도 변경은 히스토리에 안 남기는 이유는?**
A. 자동 계산 값이라, 무엇 때문에 바뀌었는지는 원인(하위 작업 완료, 상태 변경) 히스토리에 이미 남는다. (`Task.changeStatusAndProgress`)

**Q. 변경 사유가 마감일 히스토리에만 붙는 이유는?**
A. 사유는 마감일을 바꿀 때만 받는다. 같은 저장에서 제목도 바꿨다면 제목 히스토리에 사유가 붙으면 어색하다. (`TaskService.saveHistories`)

**Q. 보류·취소 상태가 없는 이유는?**
A. 보드를 Scrum처럼 3칸(대기·진행 중·완료)으로 하면서 칸과 상태를 1:1로 맞췄다. 쓰지 않는 상태를 남길 이유가 없었다.

**Q. 업무 변경 규칙을 왜 엔티티(`Task`)에 두었나?**
A. 업무 수정, 보드 이동, 하위 작업 변경이 모두 같은 규칙을 거치게. 보드 이동용 API를 따로 만들지 않고 업무 수정 API를 쓴다.

---

## 6. 권한 (스페이스)

**Q. 팀 대신 스페이스로 바꾼 이유는?**
A. 여러 팀이 함께 하는 일도 묶을 수 있고, 만든 사람이 초대하면 되니 관리자가 권한을 줄 필요가 없다.

**Q. 시스템 관리자가 없는 이유는?**
A. 스페이스 주인이 초대·내보내기·삭제를 하니 별도 관리자가 할 일이 거의 없다. 잠금은 15분 뒤 자동 해제.

**Q. 멤버 누구나 수정·삭제할 수 있는 이유는?**
A. 주인이 직접 초대한, 서로 믿고 쓰는 사람들로 봤다. 수정은 히스토리에 남고, 삭제는 경고창으로 실수를 막는다.

**Q. 권한 검사를 `SpaceAccess`에 모은 이유는?**
A. 멤버·주인 확인을 서비스마다 따로 쓰면 빠뜨리기 쉽다. 서비스에서만 쓰고, RootConfig가 service 패키지를 읽어서 service 패키지에 `@Component`로 둔다.

**Q. 나간 사람을 "(나감)"으로 보여 주는 방법은?**
A. 지금 스페이스 멤버 id 목록을 한 번 받아(`SpaceAccess.memberIds`) 작성자·담당자가 그 안에 없으면 나감으로 표시한다. (`PersonResponse`)

**Q. 담당자로 나간 사람을 고를 수 없는 이유는?**
A. 일을 맡길 수 없는 사람이라서. `requireCurrentMember`가 막는다.

**Q. 주인은 왜 바로 나갈 수 없나?**
A. 주인이 없는 스페이스가 생기면 초대·삭제를 할 사람이 없다. 주인을 넘긴 뒤에만 나갈 수 있다.

---

## 7. 삭제

**Q. 소프트 삭제가 아니라 영구 삭제인 이유는?**
A. 삭제된 업무를 다시 볼 화면이 없고, 모든 조회에 "삭제 제외" 조건을 붙이지 않아도 된다. Jira도 영구 삭제한다.

**Q. 삭제 기록(누가 지웠는지)을 안 남기는 이유는?**
A. 서로 믿는 멤버끼리 쓰는 공간이고, 실수는 경고창(히스토리·하위 작업 건수 표시)으로 막는다. 기록 테이블이 없어서 최근 활동 코드도 단순해졌다.

**Q. FK `ON DELETE CASCADE`를 안 쓰고 서비스에서 순서대로 지우는 이유는?**
A. 무엇이 함께 지워지는지 코드에서 보이게. (`TaskService.delete`, `SpaceService.delete`)

**Q. `@Modifying` delete 쿼리를 쓰는 이유는?**
A. 하위 작업·히스토리를 한 건씩 조회해서 지우지 않고 쿼리 한 번으로 지운다.

**Q. 에픽은 왜 업무가 있으면 못 지우나?**
A. 업무는 에픽이 필수라서, 에픽 없는 업무가 생기면 안 된다. 업무를 옮긴 뒤 지운다.

**Q. 스페이스 삭제는 왜 이름을 입력해야 하나?**
A. 스페이스 안의 모든 것이 영구 삭제되는 큰 작업이라, 실수로 누르는 것을 막는다.

---

## 8. 동시 수정

**Q. `@Version`은 왜 넣었나?**
A. 누구나 같은 업무를 고칠 수 있어서, 두 사람이 동시에 고치면 뒤 사람이 앞 사람 수정을 덮어쓸 수 있다. 먼저 저장한 쪽만 반영되고 나중 쪽은 "다른 사람이 먼저 수정했습니다"를 받는다.

**Q. `@Version`이 있는데 서비스에서 버전을 또 비교하는 이유는?**
A. 화면을 오래 열어 둔 경우는 화면이 보낸 버전과 직접 비교해서 막고, 정확히 같은 순간에 저장한 경우는 `@Version`이 막는다. (`TaskService.update`)

**Q. 수정 뒤 `taskRepository.flush()`를 부르는 이유는?**
A. 버전과 수정일은 DB에 쓸 때 바뀐다. 먼저 써야 응답에 새 버전이 담기고, 화면이 다음 저장 때 맞는 버전을 보낸다.

**Q. 하위 작업 건수를 세기 전에는 왜 flush를 안 하나?**
A. Hibernate가 JPQL 쿼리를 실행하기 전에 바뀐 내용을 자동으로 DB에 반영한다.

**Q. 낙관적 잠금 예외를 왜 따로 처리하나?**
A. 500 오류가 아니라 409와 안내 메시지로 돌려주려고. (`GlobalExceptionHandler`)

---

## 9. 쿼리·성능

**Q. `join fetch`를 쓰는 이유는?**
A. 목록에서 업무마다 담당자·에픽을 따로 조회하면 쿼리가 업무 수만큼 나간다(N+1). 한 번에 가져온다.

**Q. 목록 쿼리에 `countQuery`를 따로 둔 이유는?**
A. `join fetch`가 들어간 쿼리는 건수 세기에 쓸 수 없다.

**Q. `(:값 is null or ...)` 조건은?**
A. 값이 비면 그 조건을 건너뛴다. 필터가 많아도 쿼리 하나로 처리한다. 처음 앱 방식.

**Q. 하위 작업 건수를 `group by`로 한 번에 세는 이유는?**
A. 업무마다 세면 쿼리가 업무 수만큼 나간다. (`TaskService.countSubtasks`)

**Q. `IdCount`, `StatusCount`, `TaskTime` record는?**
A. `group by` 결과를 `Object[]` 대신 이름 있는 값으로 받으려고.

**Q. 보드 정렬을 DB가 아니라 자바에서 하는 이유는?**
A. 중요도를 DB에서 문자열로 정렬하면 HIGH, LOW, MEDIUM 순이 된다. enum 순서(상→중→하)로 정렬한다. (`BoardService`)

**Q. 보드 완료 칸이 14일치만 나오는 이유는?**
A. Jira Kanban처럼 오래된 완료 업무가 쌓여 칸이 길어지지 않게. 그 이전은 목록에서 본다.

**Q. 최근 활동을 id로 이어서 읽는 이유는?**
A. 히스토리 id는 저장 순서대로 커지므로 "마지막 id보다 작은 것 20건"으로 정확히 이어진다. 시각은 같은 초에 여러 건이 있을 수 있다.

**Q. 조회 서비스에 `@Transactional(readOnly = true)`를 붙이는 이유는?**
A. 변경 감지를 하지 않아 가볍고, 조회만 한다는 뜻이 드러난다.

---

## 10. DTO·API

**Q. DTO를 record로 만든 이유는?**
A. 요청·응답은 값만 담고 바뀌지 않는다. getter·생성자·equals를 자동으로 만들어 준다.

**Q. 엔티티를 그대로 응답하지 않는 이유는?**
A. 비밀번호 같은 필드가 나가거나, LAZY 연관관계를 JSON으로 바꾸다 오류가 날 수 있다. 화면에 필요한 값만 DTO로 보낸다.

**Q. 응답 DTO가 `of()`/`from()`을 가진 이유는?**
A. 엔티티 → DTO 변환을 DTO 안에 두면 서비스가 짧아지고 변환 규칙이 한 곳에 있다. 처음 앱 방식.

**Q. `TaskDetailResponse` 안의 `SubtaskItem.of()`, `History.from()`이 private인 이유는?**
A. 그 DTO 안(`TaskDetailResponse.of`)에서만 쓰는 변환이라 바깥에 열지 않았다. 다른 `of`/`from`은 서비스에서 부르므로 public.

**Q. 수정 API가 PUT이 아니라 PATCH인 이유는?**
A. 보낸 항목만 바꾼다. null인 항목은 그대로 둔다.

**Q. 로그인 API가 본문 없이 204인 이유는?**
A. 화면은 성공 여부만 보고, 회원 번호는 서버가 세션에 넣는다.

**Q. `/tasks/{taskId:\d+}`처럼 정규식을 쓴 이유는?**
A. `/tasks/mine`이 업무 번호 주소로 잘못 들어오지 않게.

**Q. 하위 작업 API가 업무 상세 전체를 돌려주는 이유는?**
A. 하위 작업이 바뀌면 업무의 진행도·상태·히스토리도 같이 바뀐다. 화면이 한 번에 다시 그린다.

**Q. 오류를 `ErrorCode` enum에 모은 이유는?**
A. 상태 코드와 사용자용 메시지를 한 곳에서 관리한다. API는 JSON, 화면 주소는 오류 페이지로 같은 오류를 돌려준다. (`GlobalExceptionHandler`)

**Q. `ErrorResponse`의 `@JsonInclude(NON_NULL)`은?**
A. 값이 null인 항목은 JSON에 넣지 않는다. `errors`는 `@Valid` 검증 실패일 때만 나간다.

---

## 11. 화면 JS

**Q. 스페이스 화면이 JSP 한 장이고 탭을 JS로 바꾸는 이유는?**
A. Jira처럼 새로고침 없이 탭을 바꾸려고. 주소는 `history.pushState`로 바꿔서 새로고침·뒤로 가기·주소 공유를 해도 같은 탭이 열린다. (`space.js`)

**Q. 보드와 목록을 한 탭 안에서 바꾸는 이유는?**
A. 같은 업무를 카드로 보거나 표로 보는 차이라서. 필터를 그대로 이어 쓸 수 있다.

**Q. 보드에서 카드를 먼저 옮기고 나서 저장하는 이유는?**
A. 바로 반응하는 것처럼 보이게. 끝나면 서버 값으로 다시 그리고, 실패하면 원래 칸으로 돌아간다. (`board.js`)

**Q. 드래그 라이브러리 없이 HTML5 Drag and Drop을 쓴 이유는?**
A. 라이브러리를 추가하지 않는 원칙. 칸 사이 이동 정도는 기본 기능으로 충분하다.

**Q. 차트를 CSS로 그린 이유는?**
A. 도넛은 `conic-gradient`, 막대는 div 너비로 충분하다. 차트 라이브러리를 추가하지 않는다.

**Q. 담당자 선택에서 `mousedown`과 `setTimeout`을 쓴 이유는?**
A. 목록을 누르는 순간 입력칸에서 포커스가 빠져(blur) 목록이 먼저 닫히면 선택이 안 된다. 선택은 누르는 순간에 하고 닫기는 조금 늦춘다. (`common.js memberPicker`)

**Q. 내용을 비교하기 전에 `\r\n`을 `\n`으로 바꾸는 이유는?**
A. textarea는 줄바꿈을 `\r\n`으로 보내서, 그대로 비교하면 안 바꿔도 바뀐 것으로 보인다.

**Q. 클립보드 복사에 대체 방식이 있는 이유는?**
A. `navigator.clipboard`는 HTTPS나 localhost에서만 동작한다. HTTP 사내 서버에서는 입력칸을 선택해 복사한다. (`copyText`)

**Q. `localStorage`를 try-catch로 감싼 이유는?**
A. 사생활 보호 모드 등에서 저장이 막힐 수 있다. 실패해도 기본 보기(보드)로 동작한다.

**Q. `CTX` 변수는?**
A. 앱이 `/`가 아닌 주소(예: `/taskhistory`)에 배포돼도 JS의 주소가 맞도록 context path를 넘긴다. (`head.jsp`)

**Q. 마감일을 화면에서도, 서버에서도 검사하는 이유는?**
A. 화면 검사는 편의용이고, 서버 검사는 API를 직접 부르는 경우까지 막는다.

---

## 12. 기능 결정

**Q. 에픽을 필수로 한 이유는?**
A. 모든 업무가 어떤 주제(에픽) 아래에 있게 해서 묶어 보기 위해. 업무 등록 화면의 선택창에서 바로 만들 수 있어 부담이 적다.

**Q. 작성자와 담당자를 나눈 이유는?**
A. 업무를 만든 사람과 맡은 사람이 다를 수 있다. 작성자는 고정, 담당자는 바꿀 수 있다.

**Q. 주간보고에 남의 업무 안의 내 하위 작업도 넣는 이유는?**
A. 내가 한 일이라서. 그 업무가 아직 진행중이어도 내가 이번 주에 끝낸 하위 작업은 보고 대상이다.

**Q. 주간보고 글자를 서버가 아니라 화면에서 만드는 이유는?**
A. [하위 작업 포함]을 바꿀 때 다시 요청하지 않고 바로 고친다. 서버는 데이터(제목, 완료한 하위 작업)만 준다.

**Q. `subtasks.done_at`을 둔 이유는?**
A. "이번 주에 끝낸 하위 작업"을 찾으려면 완료 시각이 필요하다. 완료를 풀면 지운다.

**Q. 테스트 코드가 없는 이유는?**
A. 과제 범위에서 수동 확인 시나리오(`docs/requirements.md` 11장)로 확인하기로 정했다.
