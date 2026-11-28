<%@ page pageEncoding="UTF-8" %>
<nav>
    <a href="${pageContext.request.contextPath}/spaces">스페이스</a> |
    <a href="${pageContext.request.contextPath}/my-tasks">내 업무</a> |
    <a href="${pageContext.request.contextPath}/mypage">마이페이지</a>
    | <span id="loginName"></span>
    <button type="button" onclick="logout()">로그아웃</button>
</nav>
<hr>
<script>
    // 로그인한 사람의 이름을 보여 준다
    api('GET', '/members/me').then(me => {
        document.getElementById('loginName').textContent = me.name + '님';
    }).catch(() => {});
</script>
