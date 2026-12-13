<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<html>
<head><title>권한그룹 등록</title>
<script type="text/javascript">
function fn_findDept() {
    window.open("${pageContext.request.contextPath}/cocm/find/deptPopup.do", "deptPopup", "width=600,height=500");
}
function fn_findUser() {
    window.open("${pageContext.request.contextPath}/cocm/find/userPopup.do", "userPopup", "width=600,height=500");
}
function fn_save() {
    $.ajax({ url: "${pageContext.request.contextPath}/cosy/auth/save.do", type: "POST", data: { authNm: $("#authNm").val(), deptId: $("#deptId").val() } });
}
</script>
</head>
<body>
<form id="authForm" name="authForm">
  <label for="authNm">권한명</label><input type="text" id="authNm" name="authNm" required/>
  <input type="hidden" id="deptId" name="deptId"/>
  <button type="button" id="btnDept" onclick="fn_findDept()">부서찾기</button>
  <button type="button" id="btnUser" onclick="fn_findUser()">사용자찾기</button>
</form>
<jsp:include page="/WEB-INF/jsp/cocm/find/IncDeptTree.jsp"/>
<button type="button" id="btnSave" onclick="fn_save()">저장</button>
</body>
</html>
