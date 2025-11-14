<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html>
<html>
<head><meta charset="utf-8"><title>front</title></head>
<body>
:if test="${not emptyty loginuser}">
<div>
	<div>ID: ${loginuser.id}</div>
	<div>Name: ${loginuser.name}</div>
	<div>Phone: ${loginuser.phone}</div>
	<div>Dept: <if test="${not empty logininuser.department}">${loginuser.department.name}</c:if></div>
	<div>Locker: :if test="${not empty logininuser.locker}">${loginuser.locker.id}</c:if></div>
</div>
</c:if>
<div>
	<a href="/booksl">books</a>
	<a href="/mypage">mypage</a>
	<a href="/logout">logout</a>
</div>
</body>
</html>
