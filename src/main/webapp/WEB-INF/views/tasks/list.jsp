<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>업무 목록</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2>업무 목록</h2>
<form id="searchForm">
    <select name="searchType">
        <option value="TITLE">제목</option>
        <option value="WRITER">작성자</option>
    </select>
    <input name="keyword" placeholder="검색어">
    <select name="status">
        <option value="">진행상태 전체</option>
        <option value="WAITING">대기중</option>
        <option value="IN_PROGRESS">진행중</option>
        <option value="DONE">완료</option>
        <option value="ON_HOLD">보류</option>
        <option value="CANCELED">취소</option>
    </select>
    <select name="importance">
        <option value="">중요도 전체</option>
        <option value="HIGH">상</option>
        <option value="MEDIUM">중</option>
        <option value="LOW">하</option>
    </select>
    <button>검색</button>
</form>
<table>
    <thead>
    <tr><th>제목</th><th>진행도</th><th>진행상태</th><th>중요도</th><th>작성자</th><th>수정일</th><th>D-day</th></tr>
    </thead>
    <tbody id="rows"></tbody>
</table>
<div id="paging"></div>
<script src="${pageContext.request.contextPath}/static/js/task-list.js"></script>
</body>
</html>