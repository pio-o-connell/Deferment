package com.defermentsystem.domain;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * A programme deferral: one parent record that groups the module-level deferrals created for the
 * student's registered modules. Each module-level record keeps its own lecturer and decision.
 */
public class ProgrammeApplication {

	private int groupId;
	private String studentId;
	private String studentName;
	private String programmeId;
	private String coordinatorId;
	private String coordinatorName;
	private String reason;
	private Date submittedAt;
	private Date documentReceivedAt;
	private List<Deferral> modules = new ArrayList<Deferral>();

	public int getGroupId() {
		return groupId;
	}

	public void setGroupId(int groupId) {
		this.groupId = groupId;
	}

	public String getStudentId() {
		return studentId;
	}

	public void setStudentId(String studentId) {
		this.studentId = studentId;
	}

	public String getStudentName() {
		return studentName;
	}

	public void setStudentName(String studentName) {
		this.studentName = studentName;
	}

	public String getProgrammeId() {
		return programmeId;
	}

	public void setProgrammeId(String programmeId) {
		this.programmeId = programmeId;
	}

	public String getCoordinatorId() {
		return coordinatorId;
	}

	public void setCoordinatorId(String coordinatorId) {
		this.coordinatorId = coordinatorId;
	}

	public String getCoordinatorName() {
		return coordinatorName;
	}

	public void setCoordinatorName(String coordinatorName) {
		this.coordinatorName = coordinatorName;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}

	public Date getSubmittedAt() {
		return submittedAt;
	}

	public void setSubmittedAt(Date submittedAt) {
		this.submittedAt = submittedAt;
	}

	public Date getDocumentReceivedAt() {
		return documentReceivedAt;
	}

	public void setDocumentReceivedAt(Date documentReceivedAt) {
		this.documentReceivedAt = documentReceivedAt;
	}

	public List<Deferral> getModules() {
		return modules;
	}

	public void setModules(List<Deferral> modules) {
		this.modules = modules;
	}

	private int count(String state) {
		int total = 0;
		for (Deferral module : modules) {
			if (state.equalsIgnoreCase(module.getApproval())) {
				total++;
			}
		}
		return total;
	}

	public int getApprovedCount() {
		return count(Deferral.APPROVED);
	}

	public int getRejectedCount() {
		return count(Deferral.REJECTED);
	}

	public int getPendingCount() {
		return count(Deferral.PENDING);
	}

	public int getWithdrawnCount() {
		return count(Deferral.WITHDRAWN);
	}

	public boolean isFullyWithdrawn() {
		return !modules.isEmpty() && getWithdrawnCount() == modules.size();
	}

	/** Reflects the real module decisions: never "Approved" while any decision is outstanding. */
	public String getOverallStatus() {
		if (modules.isEmpty()) {
			return "Pending";
		}
		if (isFullyWithdrawn()) {
			return "Withdrawn";
		}
		int active = modules.size() - getWithdrawnCount();
		int pending = getPendingCount();
		if (pending == active) {
			return "Pending";
		}
		if (pending > 0) {
			return "In progress";
		}
		if (getApprovedCount() == active) {
			return "Approved";
		}
		if (getRejectedCount() == active) {
			return "Rejected";
		}
		return "Decided (partly approved)";
	}

	/** The pending module records may be withdrawn only while at least one is still pending. */
	public boolean isWithdrawable() {
		return getPendingCount() > 0;
	}

	/** The identifier under which the single uploaded document is available for the whole application. */
	public int getDocumentDefId() {
		return modules.isEmpty() ? 0 : modules.get(0).getDefId();
	}
}
