<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html>
<head><meta charset="UTF-8"><title>오류</title></head>
<body>
<h1>오류</h1>
<p><c:out value="${message}"/></p>
<a href="<c:url value='/'/>">처음으로</a>
</body>
</html>