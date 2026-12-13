<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<html>
<head><title>코드관리</title>
<script type="text/javascript">
var CTX = "${pageContext.request.contextPath}";
$(document).ready(function () {
    fn_search();
});
function fn_search() {
    $.post(CTX + "/cosy/codegroup/selectList.do", { searchWrd: $("#searchWrd").val() }, function (res) {});
    $.post(CTX + "/cosy/codegroup/selectCodeList.do", { codeId: $("#codeId").val() }, function (res) {});
}
function fn_codeList(groupId) {
    location.href = CTX + "/cosy/code/list.do?codeId=" + groupId;
}
</script>
</head>
<body>
<input type="text" id="searchWrd" name="searchWrd"/>
<input type="hidden" id="codeId" name="codeId"/>
<button type="button" id="btnSearch" onclick="fn_search()">조회</button>
<button type="button" id="btnCode" onclick="fn_codeList('A')">코드</button>
</body>
</html>
