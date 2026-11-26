<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>요청 관리</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2>요청 관리</h2>
<form id="filterForm">
    <select name="status">
        <option value="">요청현황 전체</option>
        <option value="PENDING">대기</option>
        <option value="APPROVED">승인</option>
        <option value="REJECTED">거절</option>
    </select>
    <select name="type">
        <option value="">요청타입 전체</option>
        <option value="ROLE_GRANT">관리자 권한 부여</option>
        <option value="ROLE_REVOKE">관리자 권한 해제</option>
        <option value="TEAM_CHANGE">팀 변경</option>
        <option value="HISTORY_DELETE">히스토리 삭제</option>
    </select>
    <button>검색</button>
</form>
<table>
    <thead>
    <tr><th>번호</th><th>요청자</th><th>요청타입</th><th>요청현황</th><th>요청날짜</th><th>최종결정자</th><th>최종결정시간</th></tr>
    </thead>
    <tbody id="rows"></tbody>
</table>
<div id="paging"></div>
<script src="${pageContext.request.contextPath}/static/js/admin-requests.js"></script>
</body>
</html>