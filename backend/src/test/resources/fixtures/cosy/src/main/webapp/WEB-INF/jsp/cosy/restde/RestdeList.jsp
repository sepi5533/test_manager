<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<html>
<head><title>휴일관리 목록</title>
<script type="text/javascript">
function fn_regist() {
    location.href = "${ctx}/cosy/restde/regist.do";
}
function fn_view(id) {
    location.href = "${ctx}/cosy/restde/view.do?restdeId=" + id;
}
</script>
</head>
<body>
<h2>휴일관리</h2>
<form id="searchForm" name="searchForm" method="get" action="${ctx}/cosy/restde/list.do">
  <label for="searchWrd">검색어</label>
  <input type="text" id="searchWrd" name="searchWrd"/>
  <button type="submit" id="btnSearch">조회</button>
</form>
<table id="restdeGrid">
<c:forEach var="row" items="${result}">
  <tr><td><a href="#" onclick="fn_view('${row.restdeId}'); return false;">${row.restdeNm}</a></td></tr>
</c:forEach>
</table>
<button type="button" id="btnRegist" onclick="fn_regist()">등록</button>
</body>
</html>
