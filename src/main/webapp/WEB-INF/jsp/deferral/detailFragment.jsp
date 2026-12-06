<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8"%>
<%@ include file="/WEB-INF/jsp/include.jsp"%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<dl class="detail-list">
	<dt>Application</dt><dd><c:out value="${deferral.defId}"/> (<c:out value="${deferral.programmeApplication ? 'Programme' : 'Module'}"/>)</dd>
	<dt>Student</dt><dd><c:out value="${empty deferral.studentName ? deferral.studentId : deferral.studentName}"/></dd>
	<dt>Programme</dt><dd><c:out value="${deferral.programmeId}"/></dd>
	<dt>Module</dt><dd><c:out value="${empty deferral.moduleName ? deferral.moduleId : deferral.moduleName}"/></dd>
	<dt>Assigned lecturer</dt><dd><c:out value="${empty deferral.lecturerName ? deferral.lectId : deferral.lecturerName}"/></dd>
	<dt>Status</dt><dd><span class="status status-${fn:toLowerCase(deferral.statusLabel)}"><c:out value="${deferral.statusLabel}"/></span></dd>
	<dt>Student's reason</dt><dd><c:out value="${empty deferral.reason ? 'Not recorded' : deferral.reason}"/></dd>
	<c:if test="${deferral.approved or deferral.rejected}">
		<dt>Decided by</dt><dd><c:out value="${empty deferral.decisionLecturerName ? deferral.decisionLecturerId : deferral.decisionLecturerName}"/>
			<c:if test="${not empty deferral.decisionAt}"> on <fmt:formatDate value="${deferral.decisionAt}" pattern="dd MMM yyyy HH:mm"/></c:if></dd>
		<c:if test="${not empty deferral.rejectionReason}"><dt>Rejection reason</dt><dd><c:out value="${deferral.rejectionReason}"/></dd></c:if>
	</c:if>
	<dt>Submitted</dt><dd><c:choose>
		<c:when test="${not empty deferral.submittedAt}"><fmt:formatDate value="${deferral.submittedAt}" pattern="dd MMM yyyy HH:mm"/></c:when>
		<c:otherwise>Not recorded</c:otherwise></c:choose></dd>
	<dt>Document</dt><dd><a href="${ctx}/admin/deferral/downloadForm/id/${deferral.defId}" target="_blank">Download supporting document</a></dd>
	<c:if test="${deferral.archived}">
		<dt>Archived</dt><dd><fmt:formatDate value="${deferral.archivedAt}" pattern="dd MMM yyyy HH:mm"/> by <c:out value="${deferral.archivedBy}"/></dd>
	</c:if>
</dl>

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
