<%@ include file="/WEB-INF/jsp/include.jsp"%>


<script type="text/javascript">
document.addEventListener("DOMContentLoaded", function() {
	var button = document.getElementById("search");
	if (!button) { return; }
	button.addEventListener("click", function() {
		var lecturerId = document.getElementById("lecturerId").value;
		var url = "/admin/advancedlist/lectId/" + lecturerId;
		location.href = "<%= request.getContextPath() %>" + url;
	});
});
</script>



<form action="" method="GET">
	Please Enter Lecturer Id: <input type="text" id="lectId" name="lectId"
		maxlength="10"> <br /> <input data-theme="b" type="button"
		data-icon="check" value="Search" id="search" />
</form>
