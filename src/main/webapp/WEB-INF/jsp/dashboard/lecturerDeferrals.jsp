<%@ include file="/WEB-INF/jsp/include.jsp"%>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:if test="${not empty message}">
	<div class="notice" role="status"><c:out value="${message}"/></div>
</c:if>

<h2><c:choose><c:when test="${processedView}">Processed applications</c:when><c:otherwise>Pending applications</c:otherwise></c:choose></h2>
<p class="hint">Only applications assigned to you are shown. For programme deferrals you see the individual module applications assigned to you.</p>

<c:choose>
	<c:when test="${not empty deferrals}">
		<div class="table-wrap">
			<table id="lecturerApplicationsTable">
				<thead>
					<tr>
						<th>Student</th>
						<th>Programme</th>
						<th>Module</th>
						<th>Type</th>
						<th>Submitted</th>
						<th>Status</th>
						<c:if test="${processedView}"><th>Decided</th></c:if>
						<th>Actions</th>
					</tr>
				</thead>
				<tbody>
					<c:forEach var="deferral" items="${deferrals}">
						<tr>
							<td><c:out value="${empty deferral.studentName ? deferral.studentId : deferral.studentName}"/></td>
							<td><c:out value="${deferral.programmeId}"/></td>
							<td><c:out value="${empty deferral.moduleName ? deferral.moduleId : deferral.moduleName}"/></td>
							<td><c:out value="${deferral.programmeApplication ? 'Programme (module)' : 'Module'}"/></td>
							<td><c:choose>
								<c:when test="${not empty deferral.submittedAt}"><fmt:formatDate value="${deferral.submittedAt}" pattern="dd MMM yyyy"/></c:when>
								<c:otherwise><span class="muted">Not recorded</span></c:otherwise></c:choose></td>
							<td><span class="status status-${fn:toLowerCase(deferral.statusLabel)}"><c:out value="${deferral.statusLabel}"/></span></td>
							<c:if test="${processedView}">
								<td><c:if test="${not empty deferral.decisionAt}"><fmt:formatDate value="${deferral.decisionAt}" pattern="dd MMM yyyy HH:mm"/></c:if></td>
							</c:if>
							<td><div class="action-pills">
								<a class="pill ${deferral.pending ? 'pill-edit' : 'pill-view'}" href="${ctx}/admin/deferral/modify/id/${deferral.defId}"><c:out value="${deferral.pending ? 'Review' : 'View'}"/></a>
							</div></td>
						</tr>
					</c:forEach>
				</tbody>
			</table>
		</div>
	</c:when>
	<c:otherwise>
		<p class="muted">No applications are available for this view.</p>
	</c:otherwise>
</c:choose>

<c:if test="${not processedView and not empty oversightApplications}">
	<h3>Programme applications you coordinate</h3>
	<p class="hint">Oversight only: you can see every module decision, but you can decide only the modules assigned to you.</p>
	<div class="table-wrap">
		<table id="oversightTable">
			<thead><tr><th>Student</th><th>Programme</th><th>Modules</th><th>Status</th><th>Actions</th></tr></thead>
			<tbody>
				<c:forEach var="application" items="${oversightApplications}">
					<tr>
						<td><c:out value="${application.studentName}"/></td>
						<td><c:out value="${application.programmeId}"/></td>
						<td><c:out value="${application.approvedCount}"/> approved, <c:out value="${application.pendingCount}"/> pending, <c:out value="${application.rejectedCount}"/> rejected</td>
						<td><span class="status status-${fn:toLowerCase(fn:substringBefore(application.overallStatus, ' '))}"><c:out value="${application.overallStatus}"/></span></td>
						<td><div class="action-pills"><a class="pill pill-view" href="${ctx}/lecturer/applications/group/${application.groupId}">View</a></div></td>
					</tr>
				</c:forEach>
			</tbody>
		</table>
	</div>
</c:if>
