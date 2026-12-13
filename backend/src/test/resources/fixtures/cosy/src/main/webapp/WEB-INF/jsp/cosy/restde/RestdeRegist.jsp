<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<html>
<head><title>휴일 등록</title>
<script src="<c:url value='/js/jquery-3.7.1.min.js'/>"></script>
<script type="text/javascript">
$(function () {
    $("#btnSave").on("click", function () {
        $.ajax({
            url: "<c:url value='/cosy/restde/save.do'/>",
            type: "POST",
            data: $("#registForm").serialize(),
            success: function () { location.href = "<c:url value='/cosy/restde/list.do'/>"; }
        });
    });
});
</script>
</head>
<body>
<form id="registForm" name="registForm">
  <label for="restdeDe">휴일일자</label>
  <input type="text" id="restdeDe" name="restdeDe" required maxlength="8"/>
  <label for="restdeNm">휴일명</label>
  <input type="text" id="restdeNm" name="restdeNm" required/>
  <select id="restdeSeCode" name="restdeSeCode"><option value="01">공휴일</option></select>
</form>
<button type="button" id="btnSave">저장</button>
</body>
</html>
