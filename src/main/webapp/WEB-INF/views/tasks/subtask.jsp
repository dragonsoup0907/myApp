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
<table>
    <tr><th>제목</th><td><span id="title"></span> <button type="button" id="renameButton">제목 수정</button></td></tr>
    <tr><th>담당자</th><td><input id="assignee" size="20"><span id="assigneeLeft"></span></td></tr>
    <tr><th>완료</th><td><label><input type="checkbox" id="done"> 완료</label> <span id="doneAt" class="muted"></span></td></tr>
    <tr><th>등록일</th><td id="createdAt"></td></tr>
    <tr><th>내용</th>
        <td>
            <div id="contentView">
                <pre id="content" style="white-space:pre-wrap;margin:0"></pre>
                <button type="button" id="editContent">내용 수정</button>
            </div>
            <div id="contentEdit" class="hidden">
                <textarea id="contentInput" rows="8" cols="60"></textarea><br>
                <button type="button" id="saveContent">저장</button>
                <button type="button" id="cancelContent">취소</button>
            </div>
        </td>
    </tr>
</table>
<p>
    <button type="button" id="deleteButton">삭제</button>
    <a href="${pageContext.request.contextPath}/tasks/${taskId}">상위 업무로</a>
</p>
<script src="${pageContext.request.contextPath}/static/js/subtask-detail.js"></script>
</body>
</html>
