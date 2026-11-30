<%@ include file="/WEB-INF/jsp/include.jsp"%>

<header class="site-header">
	<div class="brand">
		<a class="brand-link" href="<c:url value='/home'/>">
			<img src="<c:url value='/resources/images/cit-logo.png'/>" alt="Cork Institute of Technology">
			<span>
				<strong>Deferment</strong>
				<small>Student application system</small>
			</span>
		</a>
	</div>

	<nav class="site-nav" aria-label="Main navigation">
		<a href="<c:url value='/home'/>">Home</a>
		<sec:authorize access="hasRole('ROLE_USER')">
			<a href="<c:url value='/student/dashboard'/>">Dashboard</a>
			<a href="<c:url value='/admin/deferral/addModuleDeferralPage1'/>">Module deferral</a>
			<a href="<c:url value='/admin/deferral/addProgrammeDeferralPage1'/>">Programme deferral</a>
			<a href="<c:url value='/student/applications'/>">My applications</a>
		</sec:authorize>
		<sec:authorize access="hasRole('ROLE_LECTURER')">
			<a href="<c:url value='/lecturer/dashboard'/>">Dashboard</a>
			<a href="<c:url value='/lecturer/pending'/>">Pending applications</a>
			<a href="<c:url value='/lecturer/processed'/>">Processed applications</a>
		</sec:authorize>
		<sec:authorize access="hasRole('ROLE_ADMIN')">
			<a href="<c:url value='/admin/dashboard'/>">Dashboard</a>
			<a href="<c:url value='/admin/student/listall'/>">Students</a>
			<a href="<c:url value='/admin/lecturer/listall'/>">Lecturers</a>
			<a href="<c:url value='/admin/module/listall'/>">Modules</a>
			<a href="<c:url value='/admin/programme/listall'/>">Programmes</a>
			<a href="<c:url value='/admin/deferral/listall'/>">Deferrals</a>
		</sec:authorize>
	</nav>

	<div class="account-bar">
		<sec:authorize access="isAuthenticated()">
			<span class="account-name">Signed in as <strong><sec:authentication property="name" /></strong></span>
			<sec:authorize access="hasRole('ROLE_ADMIN')"><span class="role-badge">Administrator</span></sec:authorize>
			<sec:authorize access="hasRole('ROLE_LECTURER')"><span class="role-badge">Lecturer</span></sec:authorize>
			<sec:authorize access="hasRole('ROLE_USER')"><span class="role-badge">Student</span></sec:authorize>
			<form:form action="${pageContext.request.contextPath}/j_spring_security_logout" method="post">
				<button type="submit" class="button button-secondary">Log out</button>
			</form:form>
		</sec:authorize>
		<sec:authorize access="isAnonymous()">
			<a class="button button-secondary" href="<c:url value='/login'/>">Log in</a>
		</sec:authorize>
	</div>
</header>
