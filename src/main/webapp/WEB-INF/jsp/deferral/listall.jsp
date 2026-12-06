<%@ include file="/WEB-INF/jsp/include.jsp"%>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:if test="${not empty message and not fn:startsWith(message, 'List of')}">
	<div class="notice" role="status"><c:out value="${message}"/></div>
</c:if>

<div class="toolbar">
	<h2>Deferral applications</h2>
	<div class="action-pills">
		<c:choose>
			<c:when test="${showArchived}"><a class="pill pill-neutral" href="${ctx}/admin/deferral/listall">Hide archived</a></c:when>
			<c:otherwise><a class="pill pill-neutral" href="${ctx}/admin/deferral/listall?archived=true">Show archived</a></c:otherwise>
		</c:choose>
		<button type="button" class="button" data-dialog="addDeferral">Add New Deferral</button>
	</div>
</div>

<c:choose>
	<c:when test="${not empty deferrals}">
		<div class="table-wrap">
			<table id="myTable">
				<thead>
					<tr>
						<th>Application</th>
						<th>Student</th>
						<th>Programme</th>
						<th>Module</th>
						<th>Type</th>
						<th>Assigned lecturer</th>
						<th>Status</th>
						<th>Submitted</th>
						<th>Actions</th>
					</tr>
				</thead>
				<tbody>
					<c:forEach var="deferral" items="${deferrals}">
						<c:set var="studentLabel" value="${empty deferral.studentName ? deferral.studentId : deferral.studentName}"/>
						<c:set var="moduleLabel" value="${empty deferral.moduleName ? deferral.moduleId : deferral.moduleName}"/>
						<c:set var="lecturerLabel" value="${empty deferral.lecturerName ? deferral.lectId : deferral.lecturerName}"/>
						<tr>
							<td><c:out value="${deferral.defId}"/></td>
							<td><c:out value="${studentLabel}"/></td>
							<td><c:out value="${deferral.programmeId}"/></td>
							<td><c:out value="${moduleLabel}"/></td>
							<td><c:choose>
								<c:when test="${deferral.programmeApplication}">
									<a href="${ctx}/admin/deferral/group/${deferral.groupId}">Programme</a>
								</c:when>
								<c:otherwise>Module</c:otherwise>
							</c:choose></td>
							<td><c:out value="${lecturerLabel}"/></td>
							<td><span class="status status-${fn:toLowerCase(deferral.statusLabel)}"><c:out value="${deferral.statusLabel}"/></span>
								<c:if test="${not empty deferral.decisionAt or deferral.approved or deferral.rejected}">
									<c:if test="${not empty deferral.decisionLecturerName}"><br><small class="muted">by <c:out value="${deferral.decisionLecturerName}"/></small></c:if>
								</c:if></td>
							<td><c:choose>
								<c:when test="${not empty deferral.submittedAt}"><fmt:formatDate value="${deferral.submittedAt}" pattern="dd MMM yyyy HH:mm"/></c:when>
								<c:otherwise><span class="muted">Not recorded</span></c:otherwise>
							</c:choose></td>
							<td>
								<div class="action-pills">
									<button type="button" class="pill pill-view" data-dialog="viewDeferral"
										data-fetch-url="${ctx}/admin/deferral/detail/id/${deferral.defId}">View</button>
									<c:choose>
										<c:when test="${deferral.archived}">
											<form class="inline" method="post" action="${ctx}/admin/deferral/restore/id/${deferral.defId}">
												<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
												<button type="submit" class="pill pill-neutral">Restore</button>
											</form>
										</c:when>
										<c:otherwise>
											<button type="button" class="pill pill-edit" data-dialog="editDeferral"
												data-id="${deferral.defId}"
												data-reason="<c:out value='${deferral.reason}'/>"
												data-approval="<c:out value='${deferral.approval}'/>"
												data-rejection-reason="<c:out value='${deferral.rejectionReason}'/>"
												data-student-name="<c:out value='${studentLabel}'/>"
												data-module-name="<c:out value='${moduleLabel}'/>">Edit</button>
											<c:if test="${not deferral.withdrawn}">
												<button type="button" class="pill pill-neutral" data-dialog="reassignDeferral"
													data-id="${deferral.defId}"
													data-student-name="<c:out value='${studentLabel}'/>"
													data-module-name="<c:out value='${moduleLabel}'/>"
													data-lecturer-name="<c:out value='${lecturerLabel}'/>">Reassign</button>
											</c:if>
											<button type="button" class="pill pill-delete" data-dialog="deleteDeferral"
												data-id="${deferral.defId}"
												data-student-name="<c:out value='${studentLabel}'/>"
												data-module-name="<c:out value='${moduleLabel}'/>">Delete</button>
										</c:otherwise>
									</c:choose>
								</div>
							</td>
						</tr>
					</c:forEach>
				</tbody>
			</table>
		</div>
	</c:when>
	<c:otherwise>
		<div class="notification warning">No deferrals found.</div>
	</c:otherwise>
</c:choose>

<dialog id="viewDeferral" class="modal" aria-labelledby="viewDeferralTitle">
	<div class="modal-head"><h2 id="viewDeferralTitle">Application details and history</h2></div>
	<div class="modal-body"><div data-fragment>Loading...</div></div>
	<div class="modal-actions">
		<button type="button" class="button button-secondary" data-close-dialog>Close</button>
	</div>
</dialog>

<dialog id="addDeferral" class="modal" aria-labelledby="addDeferralTitle">
	<form method="post" action="${ctx}/admin/deferral/create">
		<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
		<div class="modal-head"><h2 id="addDeferralTitle">Create a deferral administratively</h2></div>
		<div class="modal-body">
			<p class="hint">The application is routed automatically to the lecturer currently assigned to the module.
				Use this only when a student cannot submit the application themselves.</p>
			<div class="form-field"><label for="addDeferralType">Type</label>
				<select id="addDeferralType" name="type">
					<option value="module">Module deferral</option>
					<option value="programme">Programme deferral (all registered modules)</option>
				</select></div>
			<div class="form-field"><label for="addDeferralRegistration">Student and module (module deferral)</label>
				<input type="search" class="search-input" placeholder="Search by name" data-filter-select="addDeferralRegistration" aria-label="Search students and modules">
				<select id="addDeferralRegistration" name="registration">
					<option value="">Select student and module</option>
					<c:forEach var="registration" items="${registrations}">
						<option value="<c:out value='${registration.choiceValue}'/>"><c:out value="${registration.studentName} - ${registration.moduleName}"/></option>
					</c:forEach>
				</select></div>
			<div class="form-field"><label for="addDeferralStudent">Student (programme deferral)</label>
				<select id="addDeferralStudent" name="studentId">
					<option value="">Select student</option>
					<c:forEach var="student" items="${students}">
						<option value="<c:out value='${student.studentId}'/>"><c:out value="${student.firstName} ${student.lastName}"/></option>
					</c:forEach>
				</select></div>
			<div class="form-field"><label for="addDeferralReason">Reason for deferral</label>
				<textarea id="addDeferralReason" name="reason" required maxlength="1000"></textarea></div>
		</div>
		<div class="modal-actions">
			<button type="button" class="button button-secondary" data-close-dialog>Cancel</button>
			<button type="submit" class="button">Create</button>
		</div>
	</form>
</dialog>

<dialog id="editDeferral" class="modal" aria-labelledby="editDeferralTitle">
	<form method="post" action="${ctx}/admin/deferral/listall" data-action-template="${ctx}/admin/deferral/correct/id/{id}">
		<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
		<div class="modal-head"><h2 id="editDeferralTitle">Edit application <span data-text="id"></span></h2></div>
		<div class="modal-body">
			<p><strong data-text="studentName"></strong> &ndash; <span data-text="moduleName"></span></p>
			<div class="notice notice-warning">Corrections never erase an academic decision: the previous value, the new value,
				who changed it and why are kept in the application history.</div>
			<div class="form-field"><label for="editDeferralReason">Student's reason</label>
				<textarea id="editDeferralReason" name="reason" maxlength="1000"></textarea></div>
			<div class="form-field"><label for="editDeferralApproval">Status</label>
				<select id="editDeferralApproval" name="approval">
					<option value="False">Pending</option>
					<option value="True">Approved</option>
					<option value="Rejected">Rejected</option>
					<option value="Withdrawn">Withdrawn</option>
				</select></div>
			<div class="form-field"><label for="editDeferralRejection">Rejection reason</label>
				<textarea id="editDeferralRejection" name="rejectionReason" maxlength="1000"></textarea></div>
			<div class="form-field"><label for="editDeferralCorrection">Reason for correcting the decision</label>
				<textarea id="editDeferralCorrection" name="correctionReason" maxlength="1000"></textarea>
				<span class="hint">Required when the status or rejection reason is changed.</span></div>
		</div>
		<div class="modal-actions">
			<button type="button" class="button button-secondary" data-close-dialog>Cancel</button>
			<button type="submit" class="button">Save changes</button>
		</div>
	</form>
</dialog>

<dialog id="reassignDeferral" class="modal" aria-labelledby="reassignDeferralTitle">
	<form method="post" action="${ctx}/admin/deferral/listall" data-action-template="${ctx}/admin/deferral/reassign/id/{id}">
		<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
		<div class="modal-head"><h2 id="reassignDeferralTitle">Reassign application <span data-text="id"></span></h2></div>
		<div class="modal-body">
			<p><strong data-text="studentName"></strong> &ndash; <span data-text="moduleName"></span><br>
				Currently assigned to <strong data-text="lecturerName"></strong></p>
			<div class="form-field"><label for="reassignLecturer">New lecturer</label>
				<input type="search" class="search-input" placeholder="Search lecturers by name" data-filter-select="reassignLecturer" aria-label="Search lecturers">
				<select id="reassignLecturer" name="lecturerId" required>
					<option value="">Select lecturer</option>
					<c:forEach var="lecturer" items="${lecturers}">
						<option value="<c:out value='${lecturer.lectId}'/>"><c:out value="${lecturer.firstName} ${lecturer.lastName}"/></option>
					</c:forEach>
				</select></div>
			<div class="form-field"><label for="reassignReason">Reason for reassignment</label>
				<textarea id="reassignReason" name="reason" required maxlength="1000"></textarea></div>
			<p class="hint">The previous lecturer, new lecturer, date and time, administrator and reason are recorded. Any existing decision is kept.</p>
		</div>
		<div class="modal-actions">
			<button type="button" class="button button-secondary" data-close-dialog>Cancel</button>
			<button type="submit" class="button">Reassign</button>
		</div>
	</form>
</dialog>

<dialog id="deleteDeferral" class="modal" aria-labelledby="deleteDeferralTitle">
	<form method="post" action="${ctx}/admin/deferral/listall" data-action-template="${ctx}/admin/deferral/delete/id/{id}">
		<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
		<div class="modal-head"><h2 id="deleteDeferralTitle">Delete application</h2></div>
		<div class="modal-body">
			<p>Delete application <strong data-text="id"></strong> for <strong data-text="studentName"></strong>
				(<span data-text="moduleName"></span>)?</p>
			<p class="hint">To preserve academic history the record is archived rather than physically deleted. It is hidden from
				students and lecturers and can be restored from the archived list.</p>
			<div class="form-field"><label for="deleteDeferralReason">Reason (optional)</label>
				<textarea id="deleteDeferralReason" name="reason" maxlength="1000"></textarea></div>
		</div>
		<div class="modal-actions">
			<button type="button" class="button button-secondary" data-close-dialog>Cancel</button>
			<button type="submit" class="button button-danger">Delete</button>
		</div>
	</form>
</dialog>
