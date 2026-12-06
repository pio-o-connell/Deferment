package com.defermentsystem.repository;

import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.stereotype.Repository;

import com.defermentsystem.domain.Deferral;

@Repository
public interface DeferralDAO {
	
	/**
	 * This is the method to be used to initialize database resources ie.
	 * connection.
	 */
	public void setDataSource(DataSource ds);
	
	/**
	 * This is the method to be used to create a Deferral entry and return the
	 * id generated.
	 */
	public int createDeferralGetId(String studentID, String lectID,
			String progID, String moduleID);

	/**
	 * This is the method to be used to create a Module Deferral.
	 */
	public void createModuleDeferral(String studentId, String moduleId,
			int crnNumber);

	/**
	 * This is the method to be used to create a Programme Deferral .
	 */
	public void createProgrammeDeferral(String studentId, String programmeId);

	/**
	 * This is the method to be used to delete a Deferral entry.
	 */
	public void deleteDeferralById(int id);

	/**
	 * This is the method to be used to delete a Deferral based on a student ID.
	 */
	void deleteDeferralsByStudentID(String studentId);

	/**
	 * This is the method to be used to delete a Deferral based on a module ID.
	 */
	void deleteDeferralsByModuleID(String moduleId);

	/**
	 * This is the method to be retrieve a Deferral based on the ID.
	 */
	public Deferral getDeferral(int id);

	/**
	 * This is the method to be used to list down all the records from the
	 * deferral table.
	 */
	public List<Deferral> listDeferrals();

	/**
	 * This is the method to be used to list all deferrals of a particular
	 * student.
	 */
	public List<Deferral> listDeferralsByStudent(String studentID);

	/**
	 * This is the method to be used to list all deferrals of a particular
	 * programme.
	 */
	public List<Deferral> listDeferralsByProgramme(String programmeID);
	
	/**
	 * This is the method to be used to list all deferrals of a particular
	 * module.
	 */
	public List<Deferral> listDeferralsByModule(String moduleID);

	/**
	 * This is the method to be used to list all unapproved deferrals.
	 */
	public List<Deferral> listUnapprovedDeferrals(String unapproved);

	/**
	 * This is the method to be used to list all unapproved deferrals of a
	 * particular programme.
	 */
	public List<Deferral> listUnapprovedDeferralsByProgramme(String unapproved,
			String programmeID);

	/**
	 * This is the method to be used to list all unapproved deferrals by
	 * coodinator.
	 */
	public List<Deferral> listUnapprovedDeferralsByProgrammeCoordinatorName(
			String unapproved, String firstname);

	/**
	 * This is the method to be used to list all unapproved deferrals of a
	 * particular programme.
	 */
	public List<Deferral> listApprovedDeferralsByStudent(String approved,
			String studentID);

	/**
	 * This is the method used to approve a module deferral.
	 */
	public int approveModuleDeferral(String studId, String moduleId);

	/**
	 * This is the method used to approve a programme deferral.
	 */
	public int approveProgrammeDeferral(String studId, String programmeId);
	/** 
	 * This is the method to be used to update
	 * a record into the deferral table.
	 */
	public void updateDeferral(int id, String approval);

	/**
	 * Atomically records a decision on a pending deferral.
	 */
	public int updateDeferralStatusIfPending(int id, String approval, String lectId, String rejectionReason);

	/**
	 * This is the method used to count the rows in the table.
	 */
	public int countRows();

	/**
	 * This is the method to be used to create a Module Deferral and return the id generated
	 */
	int createModuleDeferralGetId(String studentId, String moduleId,
			int crnNumber);
	/**
	 * This is the method to be used to create a Programme Deferral and return an ArrayList of id's generated
	 */
	ArrayList<Integer> createProgrammeDeferralGetId(String studentId,
			String programmeId);

	
	/**
	 *This is the method to list deferrals by coordinator
	 */
	public List<Deferral> listDeferralsByCoordinatorId(String coordinatorId);
	
	/**
	 *This is the method to list unapproved deferrals by coordinator
	 */
	public List<Deferral> listUnapprovedDeferralsByCoordinatorId(String coordinatorId);

	/**
	 * Creates a module deferral routed to the module's assigned lecturer. Throws
	 * AssignmentMissingException when the module has no lecturer.
	 */
	int createModuleDeferralGetId(String studentId, String moduleId, int crnNumber, String reason,
			Integer groupId);

	/**
	 * Creates one parent programme application and a routed module-level deferral for each
	 * registered module, returning the module-level identifiers.
	 */
	ArrayList<Integer> createProgrammeDeferralGetId(String studentId, String programmeId, String reason);

	/** Records that the supporting document was received for the given module-level deferrals. */
	void markDocumentReceived(List<Integer> deferralIds, Integer groupId);

	void setDriveFileId(int deferralId, String fileId);

	String getDriveFileId(int deferralId);

	int countActiveModuleDeferrals(String studentId);

	int countActiveProgrammeApplications(String studentId);

	/** Detail queries: rows include readable student, module and lecturer names. */
	Deferral getDeferralDetail(int id);

	List<Deferral> listDeferralDetails(boolean includeArchived);

	List<Deferral> listDeferralDetailsByStudent(String studentId);

	List<Deferral> listPendingDeferralDetailsByLecturer(String lecturerId);

	List<Deferral> listProcessedDeferralDetailsByLecturer(String lecturerId);

	List<Deferral> listDeferralDetailsByGroup(int groupId);

	com.defermentsystem.domain.ProgrammeApplication getProgrammeApplication(int groupId);

	List<com.defermentsystem.domain.ProgrammeApplication> listProgrammeApplicationsByStudent(String studentId);

	List<com.defermentsystem.domain.ProgrammeApplication> listProgrammeApplicationsByCoordinator(
			String coordinatorId);

	int withdrawIfPending(int id, String studentId);

	int reassignDeferral(int id, String newLecturerId);

	int updateDeferralReason(int id, String reason);

	int updateDecisionDetails(int id, String approval, String decisionLecturerId, String rejectionReason);

	int archiveDeferral(int id, String archivedBy);

	int restoreDeferral(int id);

	void addHistory(int defId, String eventType, String actor, String previousValue, String newValue,
			String reason);

	List<com.defermentsystem.domain.DeferralHistory> listHistory(int defId);

	/** Counts deferral records (any state) that reference the given student, module, programme or lecturer. */
	int countDeferralsReferencingStudent(String studentId);

	int countDeferralsReferencingModule(String moduleId);

	int countDeferralsReferencingProgramme(String programmeId);

	int countDeferralsReferencingLecturer(String lecturerId);

	int updateProgrammeApplicationCoordinator(int groupId, String coordinatorId);

	List<com.defermentsystem.domain.RegistrationChoice> listRegistrationChoices();
}

