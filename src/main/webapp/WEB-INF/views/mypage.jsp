<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>마이페이지</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2>마이페이지</h2>

<h3>내 정보</h3>
<form id="profileForm">
    <p>이름 <input name="name" required maxlength="50"></p>
    <p>이메일 <input name="email" type="email" required maxlength="255"> (로그인 아이디)</p>
    <%-- 이메일을 바꿀 때만 보인다 --%>
    <p id="currentPasswordRow" style="display:none">
        현재 비밀번호 <input name="currentPassword" type="password"> (이메일을 바꾸려면 필요합니다)
    </p>
    <button>정보 저장</button>
</form>

<h3>비밀번호 변경</h3>
<form id="passwordForm">
    <p>현재 비밀번호 <input name="currentPassword" type="password" required></p>
    <p>새 비밀번호 <input name="newPassword" type="password" required> (8자 이상, 영문·숫자·특수문자 포함)</p>
    <button>비밀번호 변경</button>
</form>

<script src="${pageContext.request.contextPath}/static/js/mypage.js"></script>
</body>
</html>
