<%@ include file="/WEB-INF/jsp/include.jsp"%>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:if test="${not empty message}">
	<div class="notice" role="status"><c:out value="${message}"/></div>
</c:if>

<div class="toolbar">
	<h2>My deferral applications</h2>
	<a class="button" href="${ctx}/student/submit">Submit a deferral</a>
</div>

<h3>Programme applications</h3>
<c:choose>
	<c:when test="${not empty programmeApplications}">
		<div class="table-wrap">
			<table id="programmeApplicationsTable">
				<thead><tr><th>Type</th><th>Programme</th><th>Modules</th><th>Submitted</th><th>Status</th><th>Document</th><th>Actions</th></tr></thead>
				<tbody>
					<c:forEach var="application" items="${programmeApplications}">
						<tr>
							<td>Programme</td>
							<td><c:out value="${application.programmeId}"/></td>
							<td><c:out value="${fn:length(application.modules)}"/>:
								<c:out value="${application.approvedCount}"/> approved,
								<c:out value="${application.pendingCount}"/> pending,
								<c:out value="${application.rejectedCount}"/> rejected<c:if test="${application.withdrawnCount > 0}">,
								<c:out value="${application.withdrawnCount}"/> withdrawn</c:if></td>
							<td><c:choose>
								<c:when test="${not empty application.submittedAt}"><fmt:formatDate value="${application.submittedAt}" pattern="dd MMM yyyy"/></c:when>
								<c:otherwise><span class="muted">Not recorded</span></c:otherwise></c:choose></td>
							<td><span class="status status-${fn:toLowerCase(fn:substringBefore(application.overallStatus, ' '))}"><c:out value="${application.overallStatus}"/></span></td>
							<td><c:if test="${application.documentDefId > 0}"><a href="${ctx}/admin/deferral/downloadForm/id/${application.documentDefId}" target="_blank">Document</a></c:if></td>
							<td><div class="action-pills">
								<a class="pill pill-view" href="${ctx}/student/applications/group/${application.groupId}">View details</a>
								<c:if test="${application.withdrawable}">
									<button type="button" class="pill pill-delete" data-dialog="withdrawProgramme"
										data-group-id="${application.groupId}"
										data-programme-id="<c:out value='${application.programmeId}'/>">Withdraw</button>
								</c:if>
							</div></td>
						</tr>
					</c:forEach>
				</tbody>
			</table>
		</div>
	</c:when>
	<c:otherwise><p class="muted">You have not submitted a programme deferral.</p></c:otherwise>
</c:choose>

<h3>Module applications</h3>
<c:choose>
	<c:when test="${not empty moduleApplications}">
		<div class="table-wrap">
			<table id="moduleApplicationsTable">
				<thead><tr><th>Type</th><th>Programme</th><th>Module</th><th>Submitted</th><th>Status</th><th>Lecturer's decision</th><th>Document</th><th>Actions</th></tr></thead>
				<tbody>
					<c:forEach var="deferral" items="${moduleApplications}">
						<tr>
							<td>Module</td>
							<td><c:out value="${deferral.programmeId}"/></td>
							<td><c:out value="${empty deferral.moduleName ? deferral.moduleId : deferral.moduleName}"/></td>
							<td><c:choose>
								<c:when test="${not empty deferral.submittedAt}"><fmt:formatDate value="${deferral.submittedAt}" pattern="dd MMM yyyy"/></c:when>
								<c:otherwise><span class="muted">Not recorded</span></c:otherwise></c:choose></td>
							<td><span class="status status-${fn:toLowerCase(deferral.statusLabel)}"><c:out value="${deferral.statusLabel}"/></span></td>
							<td><c:choose>
								<c:when test="${deferral.approved}">Approved</c:when>
								<c:when test="${deferral.rejected}">Rejected<c:if test="${not empty deferral.rejectionReason}">: <c:out value="${deferral.rejectionReason}"/></c:if></c:when>
								<c:otherwise><span class="muted">&ndash;</span></c:otherwise></c:choose></td>
							<td><a href="${ctx}/admin/deferral/downloadForm/id/${deferral.defId}" target="_blank">Document</a></td>
							<td><div class="action-pills">
								<a class="pill pill-view" href="${ctx}/student/applications/id/${deferral.defId}">View details</a>
								<c:if test="${deferral.pending}">
									<button type="button" class="pill pill-delete" data-dialog="withdrawModule"
										data-id="${deferral.defId}"
										data-module-name="<c:out value='${empty deferral.moduleName ? deferral.moduleId : deferral.moduleName}'/>">Withdraw</button>
								</c:if>
							</div></td>
						</tr>
					</c:forEach>
				</tbody>
			</table>
		</div>
	</c:when>
	<c:otherwise><p class="muted">You have not submitted a module deferral.</p></c:otherwise>
</c:choose>

<dialog id="withdrawModule" class="modal" aria-labelledby="withdrawModuleTitle">
	<form method="post" action="${ctx}/student/applications" data-action-template="${ctx}/student/applications/withdraw/id/{id}">
		<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
		<div class="modal-head"><h2 id="withdrawModuleTitle">Withdraw application</h2></div>
		<div class="modal-body">
			<p>Withdraw your pending deferral application for <strong data-text="moduleName"></strong>?</p>
			<p class="hint">Only pending applications can be withdrawn. The record is kept for your history.</p>
		</div>
		<div class="modal-actions">
			<button type="button" class="button button-secondary" data-close-dialog>Keep application</button>
			<button type="submit" class="button button-danger">Withdraw</button>
		</div>
	</form>
</dialog>

<dialog id="withdrawProgramme" class="modal" aria-labelledby="withdrawProgrammeTitle">
	<form method="post" action="${ctx}/student/applications" data-action-template="${ctx}/student/applications/withdraw/group/{groupId}">
		<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
		<div class="modal-head"><h2 id="withdrawProgrammeTitle">Withdraw programme application</h2></div>
		<div class="modal-body">
			<p>Withdraw the modules of your <strong data-text="programmeId"></strong> programme application that are still pending?</p>
			<p class="hint">Modules that a lecturer has already decided are not changed.</p>
		</div>
		<div class="modal-actions">
			<button type="button" class="button button-secondary" data-close-dialog>Keep application</button>
			<button type="submit" class="button button-danger">Withdraw</button>
		</div>
	</form>
</dialog>
