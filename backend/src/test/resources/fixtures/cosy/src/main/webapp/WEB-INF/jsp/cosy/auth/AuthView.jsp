<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<html>
<head><title>권한그룹 상세</title>
<script type="text/javascript">
function fn_users() {
    $.post("${pageContext.request.contextPath}/cosy/auth/selectUserList.do", { authId: $("#authId").val() });
}
</script>
</head>
<body>
<input type="hidden" id="authId" name="authId" value="${result.authId}"/>
<button type="button" id="btnUsers" onclick="fn_users()">사용자</button>
</body>
</html>
