<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>스페이스</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
    <script>
        const SPACE_ID = Number('${spaceId}');
        const INITIAL_TAB = '${tab}';
    </script>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>

<%-- 스페이스 이름 (누르면 다른 스페이스로) --%>
<div class="space-head">
    <button type="button" class="space-name" id="spaceName">스페이스 ▾</button>
    <div class="space-menu hidden" id="spaceMenu"></div>
</div>

<%-- 위쪽 탭: 누르면 새로고침 없이 바로 바뀐다 --%>
<div class="tabs" id="tabs">
    <a href="#" data-tab="tasks">업무</a>
    <a href="#" data-tab="summary">요약</a>
    <a href="#" data-tab="epics">에픽</a>
    <a href="#" data-tab="members">멤버</a>
</div>

<%-- 업무 탭: 보드 / 목록 보기 전환 + 공통 필터 --%>
<section id="tab-tasks" class="hidden">
    <div class="toolbar">
        <button type="button" class="toggle" data-view="board">보드</button>
        <button type="button" class="toggle" data-view="list">목록</button>
        |
        <select id="fSearchType" class="list-only">
            <option value="TITLE">제목</option>
            <option value="WRITER">작성자</option>
            <option value="ASSIGNEE">담당자</option>
        </select>
        <input id="fKeyword" placeholder="검색어">
        <button type="button" id="fSearch">검색</button>
        <select id="fEpic"><option value="">에픽 전체</option></select>
        <select id="fImportance">
            <option value="">중요도 전체</option>
            <option value="HIGH">상</option>
            <option value="MEDIUM">중</option>
            <option value="LOW">하</option>
        </select>
        <select id="fStatus" class="list-only">
            <option value="">진행상태 전체</option>
            <option value="WAITING">대기중</option>
            <option value="IN_PROGRESS">진행중</option>
            <option value="DONE">완료</option>
        </select>
        <label><input type="checkbox" id="fMine"> 내 업무</label>
        <button type="button" class="toggle board-only" data-due="SOON">마감 임박</button>
        <button type="button" class="toggle board-only" data-due="DELAY">지연</button>
        <select id="fSwimlane" class="board-only">
            <option value="">스윔레인 없음</option>
            <option value="epic">에픽별</option>
            <option value="assignee">담당자별</option>
            <option value="importance">중요도별</option>
        </select>
        <a id="newTaskLink" href="${pageContext.request.contextPath}/spaces/${spaceId}/tasks/new">+ 업무 등록</a>
    </div>
    <div id="boardView"></div>
    <div id="listView" class="hidden">
        <table>
            <thead>
            <tr><th>에픽</th><th>제목</th><th>진행도</th><th>진행상태</th><th>중요도</th><th>담당자</th><th>수정일</th><th>D-day</th></tr>
            </thead>
            <tbody id="rows"></tbody>
        </table>
        <div id="paging"></div>
    </div>
</section>

<%-- 요약 탭 --%>
<section id="tab-summary" class="hidden"></section>

<%-- 에픽 탭 --%>
<section id="tab-epics" class="hidden">
    <div class="toolbar">
        <input id="epicKeyword" placeholder="에픽 이름 검색">
        <button type="button" id="epicSearch">검색</button>
        <button type="button" id="epicCreate">+ 새 에픽</button>
    </div>
    <table>
        <thead><tr><th>이름</th><th>설명</th><th>업무</th><th>진행률</th><th></th></tr></thead>
        <tbody id="epicRows"></tbody>
    </table>
</section>

<%-- 멤버 탭 --%>
<section id="tab-members" class="hidden">
    <form id="inviteForm" class="toolbar hidden">
        <input name="email" type="email" placeholder="초대할 이메일" required size="30">
        <button>초대</button>
    </form>
    <table>
        <thead><tr><th>이름</th><th>이메일</th><th></th><th></th></tr></thead>
        <tbody id="memberRows"></tbody>
    </table>
    <p>
        <span id="ownerTools" class="hidden">
            주인 넘기기 <select id="newOwner"></select> <button type="button" id="ownerButton">넘기기</button> |
        </span>
        <button type="button" id="leaveButton">스페이스 나가기</button>
    </p>
</section>

<%-- 주간보고 창 --%>
<dialog id="weeklyDialog">
    <h3 style="margin-top:0">주간보고 작성
        <button type="button" style="float:right" onclick="document.getElementById('weeklyDialog').close()">×</button>
    </h3>
    <div class="toolbar">
        <button type="button" id="prevWeek">◀ 이전 주</button>
        <b id="weekRange"></b>
        <button type="button" id="nextWeek">다음 주 ▶</button>
    </div>
    <div class="toolbar">
        범위
        <label><input type="radio" name="weeklyScope" value="MINE" checked> 내 업무</label>
        <label><input type="radio" name="weeklyScope" value="ALL"> 스페이스 전체</label>
        <label><input type="checkbox" id="includeSubtasks" checked> 하위 작업 포함</label>
    </div>
    <textarea id="weeklyText" rows="14" cols="70" style="width:100%"></textarea>
    <p><button type="button" id="copyButton">복사</button> <span id="copied" class="muted"></span></p>
</dialog>

<script src="${pageContext.request.contextPath}/static/js/board.js"></script>
<script src="${pageContext.request.contextPath}/static/js/task-list.js"></script>
<script src="${pageContext.request.contextPath}/static/js/summary.js"></script>
<script src="${pageContext.request.contextPath}/static/js/epics.js"></script>
<script src="${pageContext.request.contextPath}/static/js/members.js"></script>
<script src="${pageContext.request.contextPath}/static/js/space.js"></script>
</body>
</html>
