<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>업무 상세</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
    <script>const TASK_ID = Number('${taskId}');</script>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2>업무 상세</h2>
<table id="info"></table>
<p>
    <a id="editButton" style="display:none" href="${pageContext.request.contextPath}/tasks/${taskId}/edit">수정</a>
    <button id="deleteButton" type="button" style="display:none" onclick="deleteTask()">삭제</button>
    <a href="${pageContext.request.contextPath}/tasks">목록</a>
</p>
<h3>업무 히스토리</h3>
<table>
    <thead>
    <tr><th>변경일시</th><th>변경자</th><th>변경 내용</th><th>사유</th><th></th></tr>
    </thead>
    <tbody id="histories"></tbody>
</table>
<script src="${pageContext.request.contextPath}/static/js/task-detail.js"></script>
</body>
</html>