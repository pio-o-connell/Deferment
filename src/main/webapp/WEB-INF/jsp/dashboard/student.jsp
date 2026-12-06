<%@ include file="/WEB-INF/jsp/include.jsp"%>

<section class="welcome-panel" aria-labelledby="student-welcome">
	<h2 id="student-welcome">Welcome, <sec:authentication property="name" /></h2>
	<p>
		Submit a deferral application, track its progress and see the decisions made by your lecturers.
		A completed official deferral form is required with every application.
	</p>
	<p>
		<a class="button" href="<c:url value='/home/downloadForm'/>" download target="_blank">Download the official deferral form</a>
		<a class="button button-secondary" href="<c:url value='/student/submit'/>">Submit a deferral</a>
	</p>
</section>
