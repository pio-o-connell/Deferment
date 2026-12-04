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
		<sec:authorize access="isAnonymous()">
			<a href="<c:url value='/home'/>" ${activeNav eq 'home' ? 'class="active" aria-current="page"' : ''}>Home</a>
		</sec:authorize>
		<sec:authorize access="hasRole('ROLE_ADMIN')">
			<a href="<c:url value='/admin/dashboard'/>" ${activeNav eq 'admin-dashboard' ? 'class="active" aria-current="page"' : ''}>Home</a>
		</sec:authorize>
		<sec:authorize access="hasRole('ROLE_LECTURER') and !hasRole('ROLE_ADMIN')">
			<a href="<c:url value='/lecturer/dashboard'/>" ${activeNav eq 'lecturer-dashboard' ? 'class="active" aria-current="page"' : ''}>Home</a>
		</sec:authorize>
		<sec:authorize access="hasRole('ROLE_USER') and !hasRole('ROLE_ADMIN') and !hasRole('ROLE_LECTURER')">
			<a href="<c:url value='/student/dashboard'/>" ${activeNav eq 'student-dashboard' ? 'class="active" aria-current="page"' : ''}>Home</a>
		</sec:authorize>
		<sec:authorize access="hasRole('ROLE_USER')">
			<a href="<c:url value='/admin/deferral/addModuleDeferralPage1'/>" ${activeNav eq 'module-deferral' ? 'class="active" aria-current="page"' : ''}>Module deferral</a>
			<a href="<c:url value='/admin/deferral/addProgrammeDeferralPage1'/>" ${activeNav eq 'programme-deferral' ? 'class="active" aria-current="page"' : ''}>Programme deferral</a>
			<a href="<c:url value='/student/applications'/>" ${activeNav eq 'student-applications' ? 'class="active" aria-current="page"' : ''}>My applications</a>
		</sec:authorize>
		<sec:authorize access="hasRole('ROLE_LECTURER')">
			<a href="<c:url value='/lecturer/pending'/>" ${activeNav eq 'lecturer-pending' ? 'class="active" aria-current="page"' : ''}>Pending applications</a>
			<a href="<c:url value='/lecturer/processed'/>" ${activeNav eq 'lecturer-processed' ? 'class="active" aria-current="page"' : ''}>Processed applications</a>
		</sec:authorize>
		<sec:authorize access="hasRole('ROLE_ADMIN')">
			<a href="<c:url value='/admin/student/listall'/>" ${activeNav eq 'admin-students' ? 'class="active" aria-current="page"' : ''}>Students</a>
			<a href="<c:url value='/admin/lecturer/listall'/>" ${activeNav eq 'admin-lecturers' ? 'class="active" aria-current="page"' : ''}>Lecturers</a>
			<a href="<c:url value='/admin/module/listall'/>" ${activeNav eq 'admin-modules' ? 'class="active" aria-current="page"' : ''}>Modules</a>
			<a href="<c:url value='/admin/programme/listall'/>" ${activeNav eq 'admin-programmes' ? 'class="active" aria-current="page"' : ''}>Programmes</a>
			<a href="<c:url value='/admin/deferral/listall'/>" ${activeNav eq 'admin-deferrals' ? 'class="active" aria-current="page"' : ''}>Deferrals</a>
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
	</div>
</header>
