<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>요청 상세</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
    <script>const REQUEST_ID = Number('${requestId}');</script>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2>요청 상세</h2>
<table id="info"></table>

<%-- 처리 대기(PENDING)일 때만 보인다 --%>
<div id="decision" style="display:none">
    <button type="button" onclick="approve()">승인</button>
    <p>거절 사유 <input id="rejectReason" maxlength="500" size="50">
        <button type="button" onclick="reject()">거절</button></p>
</div>
<p><a href="${pageContext.request.contextPath}/admin/requests">목록</a></p>
<script src="${pageContext.request.contextPath}/static/js/admin-request-detail.js"></script>
</body>
</html>