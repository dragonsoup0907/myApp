<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>내 업무</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2>내 업무</h2>
<p class="muted">내가 멤버인 모든 스페이스에서 내가 담당자이거나 하위 작업을 맡은 업무입니다. (마감일 순)</p>
<label><input type="checkbox" id="includeDone"> 완료한 업무도 보기</label>
<table>
    <thead>
    <tr><th>스페이스</th><th>에픽</th><th>제목</th><th>진행도</th><th>진행상태</th><th>중요도</th><th>마감일</th><th>D-day</th></tr>
    </thead>
    <tbody id="rows"></tbody>
</table>
<div id="paging"></div>
<script src="${pageContext.request.contextPath}/static/js/my-tasks.js"></script>
</body>
</html>
