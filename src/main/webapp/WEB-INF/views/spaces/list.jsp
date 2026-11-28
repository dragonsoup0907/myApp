<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html>
<head>
    <title>내 스페이스</title>
    <%@ include file="/WEB-INF/views/common/head.jsp" %>
    <style>
        .space-cards { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 10px; }
        .space-card { position: relative; cursor: pointer; }
        .space-card .menu-button { position: absolute; top: 8px; right: 8px; }
        .space-card .menu { position: absolute; top: 34px; right: 8px; background: #fff; border: 1px solid #ccc; z-index: 10; }
        .space-card .menu button { display: block; width: 100%; border: none; background: none; padding: 6px 14px; text-align: left; cursor: pointer; }
    </style>
</head>
<body>
<%@ include file="/WEB-INF/views/common/nav.jsp" %>
<h2>내 스페이스 <button type="button" id="createButton">+ 새 스페이스</button></h2>
<div id="spaces" class="space-cards"></div>

<%-- 스페이스 삭제 확인: 이름을 똑같이 입력해야 삭제 버튼이 눌린다 --%>
<dialog id="deleteDialog">
    <h3 style="margin-top:0">스페이스 삭제</h3>
    <p id="deleteMessage"></p>
    <p><input id="deleteConfirm" size="30" autocomplete="off"></p>
    <button type="button" id="deleteButton" disabled>삭제</button>
    <button type="button" onclick="document.getElementById('deleteDialog').close()">취소</button>
</dialog>

<script src="${pageContext.request.contextPath}/static/js/space-list.js"></script>
</body>
</html>
