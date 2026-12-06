<%@ include file="/WEB-INF/jsp/include.jsp"%>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:if test="${not empty message}">
	<div class="notice" role="status"><c:out value="${message}"/></div>
</c:if>

<h2>Review application</h2>
<div class="panel">
	<dl class="detail-list">
		<dt>Student</dt><dd><c:out value="${empty deferral.studentName ? deferral.studentId : deferral.studentName}"/> (<c:out value="${deferral.studentId}"/>)</dd>
		<dt>Student email</dt><dd><c:choose>
			<c:when test="${not empty deferral.studentEmail}"><a href="mailto:<c:out value='${deferral.studentEmail}'/>"><c:out value="${deferral.studentEmail}"/></a></c:when>
			<c:otherwise>Not recorded</c:otherwise></c:choose></dd>
		<dt>Programme</dt><dd><c:out value="${deferral.programmeId}"/></dd>
		<dt>Module</dt><dd><c:out value="${empty deferral.moduleName ? deferral.moduleId : deferral.moduleName}"/></dd>
		<dt>Type</dt><dd><c:out value="${deferral.programmeApplication ? 'Programme deferral (this module)' : 'Module deferral'}"/></dd>
		<dt>Assigned lecturer</dt><dd><c:out value="${empty deferral.lecturerName ? deferral.lectId : deferral.lecturerName}"/></dd>
		<dt>Submitted</dt><dd><c:choose>
			<c:when test="${not empty deferral.submittedAt}"><fmt:formatDate value="${deferral.submittedAt}" pattern="dd MMM yyyy HH:mm"/></c:when>
			<c:otherwise>Not recorded</c:otherwise></c:choose></dd>
		<dt>Status</dt><dd><span class="status status-${fn:toLowerCase(deferral.statusLabel)}"><c:out value="${deferral.statusLabel}"/></span></dd>
		<dt>Student's reason</dt><dd><c:out value="${empty deferral.reason ? 'Not recorded' : deferral.reason}"/></dd>
		<dt>Supporting document</dt><dd><a href="${ctx}/admin/deferral/downloadForm/id/${deferral.defId}" target="_blank">Download supporting document</a></dd>
		<c:if test="${deferral.approved or deferral.rejected}">
			<dt>Decided by</dt><dd><c:out value="${empty deferral.decisionLecturerName ? deferral.decisionLecturerId : deferral.decisionLecturerName}"/>
				<c:if test="${not empty deferral.decisionAt}"> on <fmt:formatDate value="${deferral.decisionAt}" pattern="dd MMM yyyy HH:mm"/></c:if></dd>
			<c:if test="${not empty deferral.rejectionReason}"><dt>Rejection reason</dt><dd><c:out value="${deferral.rejectionReason}"/></dd></c:if>
		</c:if>
	</dl>
</div>

<c:choose>
	<c:when test="${canDecide}">
		<div class="panel">
			<h3>Your decision</h3>
			<form method="post" action="${ctx}/admin/deferral/modify/id/${deferral.defId}/decision" class="stacked-form">
				<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
				<div class="form-field">
					<label for="approval">Decision</label>
					<select id="approval" name="approval" data-reject-toggle="rejectionReason">
						<option value="True">Approve</option>
						<option value="Rejected">Reject</option>
					</select>
				</div>
				<div class="form-field">
					<label for="rejectionReason">Reason (required when rejecting)</label>
					<textarea id="rejectionReason" name="rejectionReason" maxlength="1000"></textarea>
				</div>
				<div>
					<button type="submit" class="button">Submit decision</button>
					<a class="button button-secondary" href="${ctx}/lecturer/pending">Cancel</a>
				</div>
			</form>
		</div>
	</c:when>
	<c:otherwise>
		<div class="notice notice-warning">
			<c:choose>
				<c:when test="${deferral.pending}">You can view this application but it is not assigned to you for decision.</c:when>
				<c:otherwise>This application has already been processed and cannot be decided again.</c:otherwise>
			</c:choose>
		</div>
	</c:otherwise>
</c:choose>

<div class="panel">
	<h3>History</h3>
	<c:choose>
		<c:when test="${not empty history}">
			<div class="table-wrap">
				<table>
					<thead><tr><th>When</th><th>Event</th><th>By</th><th>Change</th><th>Reason</th></tr></thead>
					<tbody>
						<c:forEach var="entry" items="${history}">
							<tr>
								<td><fmt:formatDate value="${entry.createdAt}" pattern="dd MMM yyyy HH:mm"/></td>
								<td><c:out value="${fn:replace(fn:toLowerCase(entry.eventType), '_', ' ')}"/></td>
								<td><c:out value="${entry.actor}"/></td>
								<td><c:if test="${not empty entry.previousValue}"><c:out value="${entry.previousValue}"/> &rarr; </c:if><c:out value="${entry.newValue}"/></td>
								<td><c:out value="${entry.reason}"/></td>
							</tr>
						</c:forEach>
					</tbody>
				</table>
			</div>
		</c:when>
		<c:otherwise><p class="muted">No history has been recorded for this application.</p></c:otherwise>
	</c:choose>
</div>
