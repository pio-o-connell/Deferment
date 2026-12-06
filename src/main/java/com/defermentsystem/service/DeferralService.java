package com.defermentsystem.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.defermentsystem.domain.Deferral;
import com.defermentsystem.domain.DeferralHistory;
import com.defermentsystem.domain.ProgrammeApplication;
import com.defermentsystem.repository.DeferralDAO;

public interface DeferralService {
	/**
	 * This is the method to be used to connect up with the DeferralDAO
	 */
	public void setDeferralDAO(DeferralDAO deferralDAO);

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

	String getDriveFileId(int id);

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
	 * module.
	 */
	public List<Deferral> listDeferralsByModule(String moduleID);
	
	/**
	 * This is the method to be used to list all deferrals of a particular
	 * programme.
	 */
	public List<Deferral> listDeferralsByProgramme(String programmeID);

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
	 * Approve or reject a pending deferral as its assigned lecturer or an administrator.
	 */
	public void decideDeferral(int id, String lecturerId, String decision);

	public void decideDeferral(int id, String lecturerId, String decision, String rejectionReason);

	int submitModuleDeferral(String studentId, String moduleId, int crnNumber, byte[] document, Path uploadDirectory) throws IOException;

	ArrayList<Integer> submitProgrammeDeferral(String studentId, String programmeId, byte[] document, Path uploadDirectory) throws IOException;
	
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
	 * Student submissions: the reason is mandatory, the lecturer is derived from the module assignment and
	 * the application limits (three module deferrals, one programme deferral) are enforced.
	 */
	int submitModuleDeferral(String studentId, String moduleId, int crnNumber, String reason, byte[] document,
			Path uploadDirectory) throws IOException;

	ArrayList<Integer> submitProgrammeDeferral(String studentId, String programmeId, String reason,
			byte[] document, Path uploadDirectory) throws IOException;

	/**
	 * One notification per lecturer assigned to a module of the given just-submitted applications, listing only
	 * that lecturer's modules. Programme coordinators and other lecturers are not included.
	 */
	List<com.defermentsystem.domain.LecturerNotification> listLecturerNotifications(
			java.util.Collection<Integer> deferralIds);

	/** Administrative creation: routed automatically; no document is uploaded and limits are not applied. */
	ArrayList<Integer> createAdministrativeDeferral(String studentId, String moduleId, int crnNumber,
			boolean programmeDeferral, String programmeId, String reason);

	Deferral getDeferralDetail(int id);

	/** Returns the deferral only when the authenticated user may view it; otherwise AccessDeniedException. */
	Deferral getDeferralForViewer(int id);

	List<Deferral> listDeferralDetails(boolean includeArchived);

	List<Deferral> listDeferralDetailsByStudent(String studentId);

	List<Deferral> listPendingDeferralDetailsByLecturer(String lecturerId);

	List<Deferral> listProcessedDeferralDetailsByLecturer(String lecturerId);

	ProgrammeApplication getProgrammeApplication(int groupId);

	/** Returns the grouped application only to its student, its programme coordinator or an administrator. */
	ProgrammeApplication getProgrammeApplicationForViewer(int groupId);

	List<ProgrammeApplication> listProgrammeApplicationsByStudent(String studentId);

	List<ProgrammeApplication> listProgrammeApplicationsByCoordinator(String coordinatorId);

	List<DeferralHistory> listHistory(int deferralId);

	/** A student withdraws one of their own pending module applications. */
	void withdrawDeferral(int id);

	/** A student withdraws the still-pending module records of their own programme application. */
	void withdrawProgrammeApplication(int groupId);

	/** Administrator only. The pending or decided status is unchanged; the change is recorded in the history. */
	void reassignDeferral(int id, String newLecturerId, String reason);

	/**
	 * Administrator only. Corrects the reason and/or the recorded decision. A correction reason is
	 * mandatory when the decision is changed and the previous decision is preserved in the history.
	 */
	void correctDeferral(int id, String reason, String approval, String rejectionReason, String correctionReason);

	/** Administrator only. Controlled deletion: the record is archived, never physically deleted. */
	void archiveDeferral(int id, String reason);

	void restoreDeferral(int id);

	/** Administrator only: changes the programme coordinator who has oversight of a grouped application. */
	void reassignProgrammeCoordinator(int groupId, String newCoordinatorId, String reason);

	List<com.defermentsystem.domain.RegistrationChoice> listRegistrationChoices();

}

