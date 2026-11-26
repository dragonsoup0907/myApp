<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>계정 잠금 해제</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2>계정 잠금 해제</h2>
<form id="unlockForm">
    <p>사원번호 <input name="employeeNo" required maxlength="20">
        <button>잠금 해제</button></p>
</form>
<script src="${pageContext.request.contextPath}/static/js/admin-unlock.js"></script>
</body>
</html>