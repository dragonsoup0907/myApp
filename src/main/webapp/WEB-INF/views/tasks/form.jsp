<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>업무 등록·수정</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
    <%-- 등록이면 스페이스 번호, 수정이면 업무 번호 --%>
    <script>
        const TASK_ID = '${taskId}' === '' ? null : Number('${taskId}');
        let SPACE_ID = '${spaceId}' === '' ? null : Number('${spaceId}');
    </script>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2 id="formTitle">업무 등록</h2>
<form id="taskForm">
    <p>에픽 * <input id="epic" size="30"></p>
    <p>제목 <input name="title" required maxlength="200" size="50"></p>
    <p>업무 내용<br><textarea name="content" required rows="8" cols="60"></textarea></p>
    <p>담당자 * <input id="assignee" size="30"></p>
    <p>중요도
        <select name="importance" required>
            <option value="HIGH">상</option>
            <option value="MEDIUM" selected>중</option>
            <option value="LOW">하</option>
        </select>
    </p>
    <p>마감일 <input name="dueDate" type="date" required></p>

    <%-- 등록할 때만: 하위 작업 함께 입력 --%>
    <div id="createOnly">
        <p>하위 작업 <button type="button" id="addSubtaskRow">+ 하위 작업</button></p>
        <div id="subtaskRows"></div>
    </div>

    <%-- 수정할 때만 보이는 항목 --%>
    <div id="editOnly" style="display:none">
        <p>진행상태
            <select name="status">
                <option value="WAITING">대기중</option>
                <option value="IN_PROGRESS">진행중</option>
                <option value="DONE">완료</option>
            </select>
        </p>
        <p>변경 사유 <input name="reason" maxlength="500" size="50">
            <span id="reasonHint" style="color:red;display:none">마감일을 바꾸면 사유를 입력해야 합니다.</span>
        </p>
    </div>

    <button>저장</button>
    <a id="cancelLink" href="#">취소</a>
</form>
<script src="${pageContext.request.contextPath}/static/js/task-form.js"></script>
</body>
</html>
