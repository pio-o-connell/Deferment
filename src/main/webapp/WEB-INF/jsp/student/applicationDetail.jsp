<%@ include file="/WEB-INF/jsp/include.jsp"%>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<p><a href="${ctx}/student/applications">&larr; Back to my applications</a></p>

<h2>Module deferral application</h2>
<div class="panel">
	<dl class="detail-list">
		<dt>Programme</dt><dd><c:out value="${deferral.programmeId}"/></dd>
		<dt>Module</dt><dd><c:out value="${empty deferral.moduleName ? deferral.moduleId : deferral.moduleName}"/></dd>
		<dt>Assigned lecturer</dt><dd><c:out value="${empty deferral.lecturerName ? 'Not recorded' : deferral.lecturerName}"/></dd>
		<dt>Status</dt><dd><span class="status status-${fn:toLowerCase(deferral.statusLabel)}"><c:out value="${deferral.statusLabel}"/></span></dd>
		<dt>Your reason</dt><dd><c:out value="${empty deferral.reason ? 'Not recorded' : deferral.reason}"/></dd>
		<c:if test="${deferral.approved or deferral.rejected}">
			<dt>Lecturer's decision</dt><dd><c:out value="${deferral.statusLabel}"/></dd>
			<c:if test="${not empty deferral.rejectionReason}"><dt>Lecturer's comments</dt><dd><c:out value="${deferral.rejectionReason}"/></dd></c:if>
		</c:if>
		<dt>Supporting document</dt><dd><a href="${ctx}/admin/deferral/downloadForm/id/${deferral.defId}" target="_blank">Download</a></dd>
	</dl>
</div>

<div class="panel">
	<h3>Progress</h3>
	<%@ include file="/WEB-INF/jsp/deferral/moduleProgress.jsp"%>
</div>

<c:if test="${deferral.pending}">
	<button type="button" class="button button-danger" data-dialog="withdrawThis"
		data-id="${deferral.defId}">Withdraw this application</button>
	<dialog id="withdrawThis" class="modal" aria-labelledby="withdrawThisTitle">
		<form method="post" action="${ctx}/student/applications" data-action-template="${ctx}/student/applications/withdraw/id/{id}">
			<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
			<div class="modal-head"><h2 id="withdrawThisTitle">Withdraw application</h2></div>
			<div class="modal-body"><p>Withdraw this pending application? The record is kept for your history.</p></div>
			<div class="modal-actions">
				<button type="button" class="button button-secondary" data-close-dialog>Keep application</button>
				<button type="submit" class="button button-danger">Withdraw</button>
			</div>
		</form>
	</dialog>
</c:if>
