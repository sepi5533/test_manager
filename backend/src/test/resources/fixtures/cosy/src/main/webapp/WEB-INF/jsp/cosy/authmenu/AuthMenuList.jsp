<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<html>
<head><title>권한그룹메뉴관리</title>
<script type="text/javascript">
function fn_rsc(menuId) {
    $.ajax({
        url: "${pageContext.request.contextPath}/cosy/authmenursc/selectList.do",
        method: "POST",
        data: { menuId: menuId, authId: $("#authId").val() }
    });
}
</script>
</head>
<body>
<input type="hidden" id="authId" name="authId"/>
<button type="button" id="btnRsc" onclick="fn_rsc('M01')">자원</button>
</body>
</html>
