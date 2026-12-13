<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<html>
<head><title>권한그룹관리</title>
<script type="text/javascript">
function fn_regist() { location.href = "${pageContext.request.contextPath}/cosy/auth/regist.do"; }
function fn_view(id) { location.href = "${pageContext.request.contextPath}/cosy/auth/view.do?authId=" + id; }
</script>
</head>
<body>
<button type="button" id="btnRegist" onclick="fn_regist()">등록</button>
<a href="javascript:fn_view('A01')">상세</a>
</body>
</html>
