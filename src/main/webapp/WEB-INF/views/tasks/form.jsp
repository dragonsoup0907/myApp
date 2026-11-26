<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>업무 등록·수정</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
    <%-- 수정이면 업무 번호, 등록이면 null --%>
    <script>const TASK_ID = '${taskId}' === '' ? null : Number('${taskId}');</script>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2 id="formTitle">업무 등록</h2>
<form id="taskForm">
    <p>제목 <input name="title" required maxlength="200" size="50"></p>
    <p>업무 내용<br><textarea name="content" required rows="8" cols="60"></textarea></p>
    <p>중요도
        <select name="importance" required>
            <option value="HIGH">상</option>
            <option value="MEDIUM" selected>중</option>
            <option value="LOW">하</option>
        </select>
    </p>
    <p>마감일 <input name="dueDate" type="date" required></p>

    <%-- 수정할 때만 보이는 항목 --%>
    <div id="editOnly" style="display:none">
        <p>진행도 <input name="progress" type="number" min="0" max="100">%</p>
        <p>진행상태
            <select name="status">
                <option value="WAITING">대기중</option>
                <option value="IN_PROGRESS">진행중</option>
                <option value="DONE">완료</option>
                <option value="ON_HOLD">보류</option>
                <option value="CANCELED">취소</option>
            </select>
        </p>
        <p>변경 사유 <input name="reason" maxlength="500" size="50">
            <span id="reasonHint" style="color:red;display:none">진행도를 낮추거나 마감일을 바꾸면 사유를 입력해야 합니다.</span>
        </p>
    </div>

    <button>저장</button>
    <a id="cancelLink" href="${pageContext.request.contextPath}/tasks">취소</a>
</form>
<script src="${pageContext.request.contextPath}/static/js/task-form.js"></script>
</body>
</html>