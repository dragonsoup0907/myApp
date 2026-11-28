<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>하위 작업 상세</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
    <script>
        const TASK_ID = Number('${taskId}');
        const SUBTASK_ID = Number('${subtaskId}');
    </script>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2>하위 작업 상세</h2>

<h3>상위 업무</h3>
<table id="parent"></table>

<h3>하위 작업</h3>
<%-- 보기 --%>
<div id="viewMode">
    <table id="info"></table>
    <p>
        <button type="button" id="editButton">수정</button>
        <button type="button" id="deleteButton">삭제</button>
        <a href="${pageContext.request.contextPath}/tasks/${taskId}">상위 업무로</a>
    </p>
</div>

<%-- 수정: 한 번에 고쳐서 저장 --%>
<form id="editForm" class="hidden">
    <table>
        <tr><th>제목</th><td><input name="title" required maxlength="200" size="50"></td></tr>
        <tr><th>담당자</th><td><input id="assignee" size="20"></td></tr>
        <tr><th>완료</th><td><label><input type="checkbox" name="done"> 완료</label></td></tr>
        <tr><th>내용</th><td><textarea name="content" rows="8" cols="60"></textarea></td></tr>
    </table>
    <p>
        <button>저장</button>
        <button type="button" id="cancelButton">취소</button>
    </p>
</form>
<script src="${pageContext.request.contextPath}/static/js/subtask-detail.js"></script>
</body>
</html>
