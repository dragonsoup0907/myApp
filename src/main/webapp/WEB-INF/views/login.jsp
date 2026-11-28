<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>로그인</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
</head>
<body>
<h1>업무 히스토리 게시판</h1>
<form id="loginForm">
    <p><input name="email" type="email" placeholder="이메일" required></p>
    <p><input name="password" type="password" placeholder="비밀번호" required></p>
    <button>로그인</button>
    <a href="${pageContext.request.contextPath}/signup">회원가입</a>
</form>
<script src="${pageContext.request.contextPath}/static/js/login.js"></script>
</body>
</html>