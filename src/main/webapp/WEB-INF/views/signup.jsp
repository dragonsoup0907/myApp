<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>회원가입</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
</head>
<body>
<h1>회원가입</h1>
<form id="signupForm">
    <p>사원번호 <input name="employeeNo" required maxlength="20"></p>
    <p>비밀번호 <input name="password" type="password" required> (8자 이상, 영문·숫자·특수문자 포함)</p>
    <p>이름 <input name="name" required maxlength="50"></p>
    <p>이메일 <input name="email" type="email" required></p>
    <p>팀 <select name="team" id="team" required></select></p>
    <button>가입</button>
    <a href="${pageContext.request.contextPath}/login">로그인으로</a>
</form>
<script src="${pageContext.request.contextPath}/static/js/signup.js"></script>
</body>
</html>