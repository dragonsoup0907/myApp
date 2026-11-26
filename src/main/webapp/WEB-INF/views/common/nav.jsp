<%@ page pageEncoding="UTF-8" %>
<nav>
    <a href="${pageContext.request.contextPath}/tasks">업무 목록</a> |
    <a href="${pageContext.request.contextPath}/tasks/new">업무 등록</a> |
    <a href="${pageContext.request.contextPath}/mypage">마이페이지</a>
    <span id="adminMenu" style="display:none"> |
        <a href="${pageContext.request.contextPath}/admin/requests">요청 관리</a> |
        <a href="${pageContext.request.contextPath}/admin/unlock">계정 잠금 해제</a>
    </span>
    | <span id="loginName"></span>
    <button type="button" onclick="logout()">로그아웃</button>
</nav>
<hr>
<script>
    // 로그인한 사람의 이름과, 관리자면 관리자 메뉴를 보여 준다
    api('GET', '/members/me').then(me => {
        document.getElementById('loginName').textContent = me.name + '님';
        if (me.isAdmin) {
            document.getElementById('adminMenu').style.display = '';
        }
    }).catch(() => {});
</script>