<%@ include file="/WEB-INF/jsp/include.jsp"%>

<!DOCTYPE html>
<html>
<head>
<script type="text/javascript">
document.addEventListener("DOMContentLoaded", function() {
	var button = document.getElementById("search");
	if (!button) { return; }
	button.addEventListener("click", function() {
		var studentId = document.getElementById("studentId").value;
		var url = "/admin/module/advancedlist/studentId/" + studentId;
		location.href = "<%= request.getContextPath() %>" + url;
	});
});
</script>
</head>
<body>


	<form action="" method="GET">
		Please Enter Student Id: <input type="text" id="studentId"
			name="studentId" maxlength="10"> <br /> <input
			data-theme="b" type="button" data-icon="check" value="Search"
			id="search" />
	</form>


</body>
</html>
