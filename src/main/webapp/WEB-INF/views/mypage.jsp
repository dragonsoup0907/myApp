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
<p>사원번호: <span id="employeeNo"></span> / 팀: <span id="currentTeam"></span></p>
<form id="profileForm">
    <p>이름 <input name="name" required maxlength="50"></p>
    <p>이메일 <input name="email" type="email" required></p>
    <button>정보 저장</button>
</form>

<h3>비밀번호 변경</h3>
<form id="passwordForm">
    <p>현재 비밀번호 <input name="currentPassword" type="password" required></p>
    <p>새 비밀번호 <input name="newPassword" type="password" required> (8자 이상, 영문·숫자·특수문자 포함)</p>
    <button>비밀번호 변경</button>
</form>

<h3 id="roleRequestTitle">관리자 권한 요청</h3>
<form id="roleForm">
    <p>사유 <input name="reason" required maxlength="500" size="50"></p>
    <button>요청</button>
</form>

<h3>팀 변경 요청</h3>
<form id="teamForm">
    <p>변경할 팀 <select name="team" id="team" required></select></p>
    <p>사유 <input name="reason" required maxlength="500" size="50"></p>
    <button>요청</button>
</form>

<h3>내 요청 내역</h3>
<table>
    <thead>
    <tr><th>요청타입</th><th>요청날짜</th><th>요청현황</th><th>최종결정자</th><th>최종결정시간</th><th>거절 사유</th></tr>
    </thead>
    <tbody id="requestRows"></tbody>
</table>
<div id="requestPaging"></div>

<script src="${pageContext.request.contextPath}/static/js/mypage.js"></script>
</body>
</html>