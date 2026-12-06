package com.defermentsystem.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.defermentsystem.domain.Deferral;
import com.defermentsystem.domain.DeferralHistory;
import com.defermentsystem.domain.Lecturer;
import com.defermentsystem.domain.LecturerNotification;
import com.defermentsystem.domain.ProgrammeApplication;
import com.defermentsystem.exceptions.InvalidDeferralStateException;
import com.defermentsystem.repository.DeferralDAO;
import com.defermentsystem.repository.LecturerDAO;

@Service
@Transactional(readOnly = true)
public class DeferralServiceImpl implements DeferralService {

	private static final Logger logger = LoggerFactory.getLogger(DeferralServiceImpl.class);
	static final int MAX_MODULE_DEFERRALS = 3;
	static final int MAX_PROGRAMME_DEFERRALS = 1;
	@Autowired
	private DeferralDAO deferralDAO;
	@Autowired(required = false)
	private LecturerDAO lecturerDAO;
	@Autowired
	private GoogleDriveDocumentStorage driveStorage;
	
	@Override
	public void setDeferralDAO(DeferralDAO deferralDAO) {
		this.deferralDAO = deferralDAO;

	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int createDeferralGetId(String studentID, String lectID,
			String progID, String moduleID) {
		return deferralDAO.createDeferralGetId(studentID, lectID, progID, moduleID);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void createModuleDeferral(String studentId, String moduleId,
			int crnNumber) {
		deferralDAO.createModuleDeferral(studentId, moduleId, crnNumber);

	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void createProgrammeDeferral(String studentId, String programmeId) {
		deferralDAO.createProgrammeDeferral(studentId, programmeId);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteDeferralById(int id) {
		requireAdministrator();
		deferralDAO.deleteDeferralById(id);

	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteDeferralsByStudentID(String studentId) {
		requireAdministrator();
		deferralDAO.deleteDeferralsByStudentID(studentId);

	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteDeferralsByModuleID(String moduleId) {
		requireAdministrator();
		deferralDAO.deleteDeferralsByModuleID(moduleId);
	}

	@Override
	public Deferral getDeferral(int id) {
		return deferralDAO.getDeferral(id);
	}

	@Override
	public String getDriveFileId(int id) {
		return deferralDAO.getDriveFileId(id);
	}

	@Override
	public List<Deferral> listDeferrals() {
		return deferralDAO.listDeferrals();
	}

	@Override
	public List<Deferral> listDeferralsByStudent(String studentID) {
		return deferralDAO.listDeferralsByStudent(studentID);
	}

	@Override
	public List<Deferral> listDeferralsByProgramme(String programmeID) {
		return deferralDAO.listDeferralsByProgramme(programmeID);
	}

	@Override
	public List<Deferral> listUnapprovedDeferrals(String unapproved) {
		return deferralDAO.listUnapprovedDeferrals(unapproved);
	}

	@Override
	public List<Deferral> listUnapprovedDeferralsByProgramme(String unapproved,
			String programmeID) {
		return deferralDAO.listUnapprovedDeferralsByProgramme(unapproved, programmeID);
	}

	@Override
	public List<Deferral> listUnapprovedDeferralsByProgrammeCoordinatorName(
			String unapproved, String firstname) {
		return deferralDAO.listUnapprovedDeferralsByProgrammeCoordinatorName(unapproved, firstname);
	}

	@Override
	public List<Deferral> listApprovedDeferralsByStudent(String approved,
			String studentID) {
		return deferralDAO.listApprovedDeferralsByStudent(approved, studentID);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void decideDeferral(int id, String lecturerId, String decision) {
		decideDeferral(id, lecturerId, decision, null);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void decideDeferral(int id, String lecturerId, String decision, String rejectionReason) {
		if (!"True".equalsIgnoreCase(decision) && !"Rejected".equalsIgnoreCase(decision)) {
			throw new InvalidDeferralStateException("A deferral can only be approved or rejected.");
		}

		String reason = rejectionReason == null ? null : rejectionReason.trim();
		if (reason != null && reason.isEmpty()) {
			reason = null;
		}
		if (reason != null && reason.length() > 1000) {
			throw new InvalidDeferralStateException("The rejection reason must not exceed 1000 characters.");
		}
		if (reason != null && !"Rejected".equalsIgnoreCase(decision)) {
			throw new InvalidDeferralStateException("A rejection reason can only be supplied when rejecting a deferral.");
		}

		Deferral deferral;
		try {
			deferral = deferralDAO.getDeferral(id);
		} catch (EmptyResultDataAccessException e) {
			throw new InvalidDeferralStateException("Deferral does not exist.");
		}
		if (deferral == null) {
			throw new InvalidDeferralStateException("Deferral does not exist.");
		}
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		boolean administrator = hasAuthority(authentication, "ROLE_ADMIN");
		if (authentication == null || !authentication.isAuthenticated()
				|| !lecturerId.equals(authentication.getName())) {
			throw new InvalidDeferralStateException("The authenticated account does not match the decision maker.");
		}
		if (!administrator && (!hasAuthority(authentication, "ROLE_LECTURER")
				|| !lecturerId.equals(deferral.getLectId()))) {
			throw new InvalidDeferralStateException("Lecturer is not authorised to decide this deferral.");
		}
		if (deferral.isArchived() || !"False".equalsIgnoreCase(deferral.getApproval())) {
			throw new InvalidDeferralStateException("Deferral is no longer pending.");
		}
		if (reason == null && "Rejected".equalsIgnoreCase(decision)) {
			throw new InvalidDeferralStateException("A reason is required when rejecting a deferral.");
		}

		String normalisedDecision = "True".equalsIgnoreCase(decision) ? "True" : "Rejected";
		int updated = deferralDAO.updateDeferralStatusIfPending(id, normalisedDecision, lecturerId, reason);
		if (updated != 1) {
			throw new InvalidDeferralStateException("Deferral changed before the decision could be recorded.");
		}
		deferralDAO.addHistory(id, DeferralHistory.DECIDED, lecturerId, "Pending",
				"True".equals(normalisedDecision) ? "Approved" : "Rejected", reason);
	}

	private boolean hasAuthority(Authentication authentication, String authority) {
		if (authentication == null || authentication.getAuthorities() == null) {
			return false;
		}
		for (GrantedAuthority granted : authentication.getAuthorities()) {
			if (authority.equals(granted.getAuthority())) {
				return true;
			}
		}
		return false;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int submitModuleDeferral(String studentId, String moduleId, int crnNumber,
			byte[] document, Path uploadDirectory) throws IOException {
		return submitModule(studentId, moduleId, crnNumber, null, document, uploadDirectory);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int submitModuleDeferral(String studentId, String moduleId, int crnNumber, String reason,
			byte[] document, Path uploadDirectory) throws IOException {
		return submitModule(studentId, moduleId, crnNumber, requireReason(reason), document, uploadDirectory);
	}

	private int submitModule(String studentId, String moduleId, int crnNumber, String reason,
			byte[] document, Path uploadDirectory) throws IOException {
		validateSubmissionDocument(document, uploadDirectory);
		rejectDuplicatePendingSubmission(studentId, moduleId, null);
		if (deferralDAO.countActiveModuleDeferrals(studentId) >= MAX_MODULE_DEFERRALS) {
			throw new IllegalArgumentException("A maximum of " + MAX_MODULE_DEFERRALS
					+ " module deferrals is allowed.");
		}
		int id = deferralDAO.createModuleDeferralGetId(studentId, moduleId, crnNumber, reason, null);
		ArrayList<Integer> ids = new ArrayList<Integer>();
		ids.add(id);
		recordSubmission(ids, studentId, reason);
		writeDocuments(ids, document, uploadDirectory);
		deferralDAO.markDocumentReceived(ids, null);
		recordDocumentReceived(ids, studentId);
		return id;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ArrayList<Integer> submitProgrammeDeferral(String studentId, String programmeId,
			byte[] document, Path uploadDirectory) throws IOException {
		return submitProgramme(studentId, programmeId, null, document, uploadDirectory);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ArrayList<Integer> submitProgrammeDeferral(String studentId, String programmeId, String reason,
			byte[] document, Path uploadDirectory) throws IOException {
		return submitProgramme(studentId, programmeId, requireReason(reason), document, uploadDirectory);
	}

	private ArrayList<Integer> submitProgramme(String studentId, String programmeId, String reason,
			byte[] document, Path uploadDirectory) throws IOException {
		validateSubmissionDocument(document, uploadDirectory);
		rejectDuplicatePendingSubmission(studentId, null, programmeId);
		if (deferralDAO.countActiveProgrammeApplications(studentId) >= MAX_PROGRAMME_DEFERRALS) {
			throw new IllegalArgumentException("Only " + MAX_PROGRAMME_DEFERRALS
					+ " programme deferral is allowed.");
		}
		ArrayList<Integer> ids = deferralDAO.createProgrammeDeferralGetId(studentId, programmeId, reason);
		if (ids.isEmpty()) {
			throw new IllegalArgumentException("No modules are registered for this student and programme.");
		}
		recordSubmission(ids, studentId, reason);
		writeDocuments(ids, document, uploadDirectory);
		Integer groupId = deferralDAO.getDeferral(ids.get(0)).getGroupId();
		deferralDAO.markDocumentReceived(ids, groupId);
		recordDocumentReceived(ids, studentId);
		return ids;
	}

	private String requireReason(String reason) {
		String trimmed = reason == null ? "" : reason.trim();
		if (trimmed.isEmpty()) {
			throw new IllegalArgumentException("The reason for the deferral is required.");
		}
		if (trimmed.length() > 1000) {
			throw new IllegalArgumentException("The reason must not exceed 1000 characters.");
		}
		return trimmed;
	}

	private void recordSubmission(List<Integer> ids, String actor, String reason) {
		for (Integer id : ids) {
			Deferral created = deferralDAO.getDeferral(id);
			deferralDAO.addHistory(id, DeferralHistory.SUBMITTED, actor, null,
					"Assigned to " + lecturerLabel(created.getLectId()), reason);
		}
	}

	private void recordDocumentReceived(List<Integer> ids, String actor) {
		for (Integer id : ids) {
			deferralDAO.addHistory(id, DeferralHistory.DOCUMENT_RECEIVED, actor, null, null, null);
		}
	}

	@Override
	public List<LecturerNotification> listLecturerNotifications(java.util.Collection<Integer> deferralIds) {
		java.util.Map<String, LecturerNotification> byLecturer = new java.util.LinkedHashMap<String, LecturerNotification>();
		if (lecturerDAO == null) {
			return new ArrayList<LecturerNotification>();
		}
		for (Integer id : deferralIds) {
			Deferral deferral = deferralDAO.getDeferralDetail(id);
			if (deferral.getLectId() == null) {
				continue;
			}
			LecturerNotification notification = byLecturer.get(deferral.getLectId());
			if (notification == null) {
				Lecturer lecturer;
				try {
					lecturer = lecturerDAO.getLecturer(deferral.getLectId());
				} catch (EmptyResultDataAccessException e) {
					continue; // an unknown lecturer simply cannot be notified
				}
				notification = new LecturerNotification(lecturer, deferral.getStudentId(),
						deferral.getStudentName() == null ? deferral.getStudentId() : deferral.getStudentName(),
						deferral.getApplicationType(), deferral.getProgrammeId(), deferral.getSubmittedAt());
				byLecturer.put(deferral.getLectId(), notification);
			}
			notification.getModuleNames().add(deferral.getModuleName() == null
					? deferral.getModuleId() : deferral.getModuleName());
		}
		return new ArrayList<LecturerNotification>(byLecturer.values());
	}

	private String lecturerLabel(String lecturerId) {
		if (lecturerId == null) {
			return "(none)";
		}
		if (lecturerDAO != null) {
			try {
				Lecturer lecturer = lecturerDAO.getLecturer(lecturerId);
				return lecturer.getFirstName() + " " + lecturer.getLastName() + " (" + lecturerId + ")";
			} catch (EmptyResultDataAccessException e) {
				return lecturerId;
			}
		}
		return lecturerId;
	}

	private void rejectDuplicatePendingSubmission(String studentId, String moduleId, String programmeId) {
		for (Deferral existing : deferralDAO.listDeferralsByStudent(studentId)) {
			if (!"False".equalsIgnoreCase(existing.getApproval()) || existing.isArchived()) {
				continue;
			}
			if (moduleId != null && moduleId.equals(existing.getModuleId())) {
				throw new IllegalArgumentException("A pending module deferral already exists.");
			}
			if (programmeId != null && programmeId.equals(existing.getProgrammeId())) {
				throw new IllegalArgumentException("A pending programme deferral already exists.");
			}
		}
	}

	private void validateSubmissionDocument(byte[] document, Path uploadDirectory) {
		if (document == null || document.length == 0 || (uploadDirectory == null && !driveStorage.isEnabled())) {
			throw new IllegalArgumentException("A supporting document and upload directory are required.");
		}
	}

	private void writeDocuments(List<Integer> ids, byte[] document, Path uploadDirectory) throws IOException {
		if (driveStorage.isEnabled()) {
			writeDriveDocuments(ids, document);
			return;
		}
		final List<Path> createdFiles = new ArrayList<Path>();
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
					for (Path file : createdFiles) {
						try {
							Files.deleteIfExists(file);
						} catch (IOException e) {
							logger.error("Could not remove a document after deferral rollback: " + file, e);
						}
					}
				} else if (status != TransactionSynchronization.STATUS_COMMITTED) {
					logger.error("Deferral transaction outcome is unknown; inspect uploaded documents: " + createdFiles);
				}
			}
		});
		Files.createDirectories(uploadDirectory);
		for (Integer id : ids) {
			Path file = uploadDirectory.resolve(id + ".pdf");
			Files.createFile(file);
			createdFiles.add(file);
			Files.write(file, document, StandardOpenOption.WRITE);
		}
	}

	private void writeDriveDocuments(List<Integer> ids, byte[] document) throws IOException {
		final List<String> createdFiles = new ArrayList<String>();
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
					for (String fileId : createdFiles) {
						try {
							driveStorage.delete(fileId);
						} catch (IOException e) {
							logger.error("Could not remove a Google Drive document after deferral rollback", e);
						}
					}
				} else if (status != TransactionSynchronization.STATUS_COMMITTED) {
					logger.error("Deferral transaction outcome is unknown; inspect uploaded Google Drive documents");
				}
			}
		});
		for (Integer id : ids) {
			String fileId = driveStorage.upload(id, document);
			createdFiles.add(fileId);
			deferralDAO.setDriveFileId(id, fileId);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int createModuleDeferralGetId(String studentId, String moduleId,
			int crnNumber) {
		return deferralDAO.createModuleDeferralGetId(studentId, moduleId, crnNumber);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ArrayList<Integer> createProgrammeDeferralGetId(String studentId,
			String programmeId) {
		return deferralDAO.createProgrammeDeferralGetId(studentId, programmeId);
	}

	@Override
	public List<Deferral> listDeferralsByModule(String moduleID) {
		
		return deferralDAO.listDeferralsByModule(moduleID);
	}

	@Override
	public List<Deferral> listDeferralsByCoordinatorId(String coordinatorId) {
		return deferralDAO.listDeferralsByCoordinatorId(coordinatorId);
	}

	@Override
	public List<Deferral> listUnapprovedDeferralsByCoordinatorId(
			String coordinatorId) {
		return deferralDAO.listUnapprovedDeferralsByCoordinatorId(coordinatorId);
	}

	// ----- Authorisation helpers -----

	private Authentication requireAuthentication() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
			throw new AccessDeniedException("An authenticated account is required.");
		}
		return authentication;
	}

	private Authentication requireAdministrator() {
		Authentication authentication = requireAuthentication();
		if (!hasAuthority(authentication, "ROLE_ADMIN")) {
			throw new AccessDeniedException("Administrator access is required.");
		}
		return authentication;
	}

	private void requireSelfOrAdministrator(String accountName) {
		Authentication authentication = requireAuthentication();
		if (!hasAuthority(authentication, "ROLE_ADMIN") && !authentication.getName().equals(accountName)) {
			throw new AccessDeniedException("You may only view your own applications.");
		}
	}

	private boolean canView(Authentication authentication, Deferral deferral) {
		String name = authentication.getName();
		if (hasAuthority(authentication, "ROLE_ADMIN")) {
			return true;
		}
		if (hasAuthority(authentication, "ROLE_USER") && name.equals(deferral.getStudentId())) {
			return true;
		}
		if (hasAuthority(authentication, "ROLE_LECTURER")) {
			if (name.equals(deferral.getLectId()) || name.equals(deferral.getDecisionLecturerId())) {
				return true;
			}
			if (deferral.getGroupId() != null) {
				ProgrammeApplication application = deferralDAO.getProgrammeApplication(deferral.getGroupId());
				return application != null && name.equals(application.getCoordinatorId());
			}
		}
		return false;
	}

	// ----- Queries -----

	@Override
	public Deferral getDeferralDetail(int id) {
		return deferralDAO.getDeferralDetail(id);
	}

	@Override
	public Deferral getDeferralForViewer(int id) {
		Authentication authentication = requireAuthentication();
		Deferral deferral = deferralDAO.getDeferralDetail(id);
		if (deferral == null || deferral.isArchived() && !hasAuthority(authentication, "ROLE_ADMIN")
				|| !canView(authentication, deferral)) {
			throw new AccessDeniedException("You are not authorised to access this deferral.");
		}
		return deferral;
	}

	@Override
	public List<Deferral> listDeferralDetails(boolean includeArchived) {
		requireAdministrator();
		return deferralDAO.listDeferralDetails(includeArchived);
	}

	@Override
	public List<Deferral> listDeferralDetailsByStudent(String studentId) {
		requireSelfOrAdministrator(studentId);
		return deferralDAO.listDeferralDetailsByStudent(studentId);
	}

	@Override
	public List<Deferral> listPendingDeferralDetailsByLecturer(String lecturerId) {
		requireSelfOrAdministrator(lecturerId);
		return deferralDAO.listPendingDeferralDetailsByLecturer(lecturerId);
	}

	@Override
	public List<Deferral> listProcessedDeferralDetailsByLecturer(String lecturerId) {
		requireSelfOrAdministrator(lecturerId);
		return deferralDAO.listProcessedDeferralDetailsByLecturer(lecturerId);
	}

	@Override
	public ProgrammeApplication getProgrammeApplication(int groupId) {
		return deferralDAO.getProgrammeApplication(groupId);
	}

	@Override
	public ProgrammeApplication getProgrammeApplicationForViewer(int groupId) {
		Authentication authentication = requireAuthentication();
		ProgrammeApplication application = deferralDAO.getProgrammeApplication(groupId);
		boolean allowed = application != null && (hasAuthority(authentication, "ROLE_ADMIN")
				|| hasAuthority(authentication, "ROLE_USER")
						&& authentication.getName().equals(application.getStudentId())
				|| hasAuthority(authentication, "ROLE_LECTURER")
						&& authentication.getName().equals(application.getCoordinatorId()));
		if (!allowed) {
			throw new AccessDeniedException("You are not authorised to access this programme application.");
		}
		return application;
	}

	@Override
	public List<ProgrammeApplication> listProgrammeApplicationsByStudent(String studentId) {
		requireSelfOrAdministrator(studentId);
		return deferralDAO.listProgrammeApplicationsByStudent(studentId);
	}

	@Override
	public List<ProgrammeApplication> listProgrammeApplicationsByCoordinator(String coordinatorId) {
		requireSelfOrAdministrator(coordinatorId);
		return deferralDAO.listProgrammeApplicationsByCoordinator(coordinatorId);
	}

	@Override
	public List<DeferralHistory> listHistory(int deferralId) {
		getDeferralForViewer(deferralId);
		return deferralDAO.listHistory(deferralId);
	}

	// ----- Student withdrawal -----

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void withdrawDeferral(int id) {
		Authentication authentication = requireAuthentication();
		if (!hasAuthority(authentication, "ROLE_USER")) {
			throw new AccessDeniedException("Only students may withdraw their applications.");
		}
		Deferral deferral = deferralDAO.getDeferral(id);
		if (deferral == null || !authentication.getName().equals(deferral.getStudentId())) {
			throw new AccessDeniedException("You may only withdraw your own applications.");
		}
		if (deferral.getGroupId() != null) {
			throw new InvalidDeferralStateException(
					"Module records of a programme application are withdrawn through the programme application.");
		}
		withdraw(id, authentication.getName());
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void withdrawProgrammeApplication(int groupId) {
		Authentication authentication = requireAuthentication();
		if (!hasAuthority(authentication, "ROLE_USER")) {
			throw new AccessDeniedException("Only students may withdraw their applications.");
		}
		ProgrammeApplication application = deferralDAO.getProgrammeApplication(groupId);
		if (application == null || !authentication.getName().equals(application.getStudentId())) {
			throw new AccessDeniedException("You may only withdraw your own applications.");
		}
		boolean any = false;
		for (Deferral module : application.getModules()) {
			if (module.isPending()) {
				withdraw(module.getDefId(), authentication.getName());
				any = true;
			}
		}
		if (!any) {
			throw new InvalidDeferralStateException("No pending module applications remain to be withdrawn.");
		}
	}

	private void withdraw(int id, String studentId) {
		if (deferralDAO.withdrawIfPending(id, studentId) != 1) {
			throw new InvalidDeferralStateException("Only pending applications can be withdrawn.");
		}
		deferralDAO.addHistory(id, DeferralHistory.WITHDRAWN, studentId, "Pending", "Withdrawn", null);
	}

	// ----- Administration -----

	@Override
	@Transactional(rollbackFor = Exception.class)
	public ArrayList<Integer> createAdministrativeDeferral(String studentId, String moduleId, int crnNumber,
			boolean programmeDeferral, String programmeId, String reason) {
		Authentication administrator = requireAdministrator();
		String trimmed = requireReason(reason);
		ArrayList<Integer> ids = new ArrayList<Integer>();
		if (programmeDeferral) {
			ids = deferralDAO.createProgrammeDeferralGetId(studentId, programmeId, trimmed);
		} else {
			ids.add(deferralDAO.createModuleDeferralGetId(studentId, moduleId, crnNumber, trimmed, null));
		}
		for (Integer id : ids) {
			Deferral created = deferralDAO.getDeferral(id);
			deferralDAO.addHistory(id, DeferralHistory.CREATED_BY_ADMIN, administrator.getName(), null,
					"Assigned to " + lecturerLabel(created.getLectId()), trimmed);
		}
		return ids;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void reassignDeferral(int id, String newLecturerId, String reason) {
		Authentication administrator = requireAdministrator();
		String trimmed = reason == null ? "" : reason.trim();
		if (trimmed.isEmpty()) {
			throw new IllegalArgumentException("A reason for the reassignment is required.");
		}
		if (trimmed.length() > 1000) {
			throw new IllegalArgumentException("The reason must not exceed 1000 characters.");
		}
		Deferral deferral = deferralDAO.getDeferral(id);
		if (deferral == null || deferral.isArchived()) {
			throw new InvalidDeferralStateException("Deferral does not exist.");
		}
		if (newLecturerId == null || newLecturerId.trim().isEmpty()) {
			throw new IllegalArgumentException("Select the lecturer to reassign the application to.");
		}
		try {
			lecturerDAO.getLecturer(newLecturerId);
		} catch (EmptyResultDataAccessException e) {
			throw new IllegalArgumentException("The selected lecturer does not exist.");
		}
		if (newLecturerId.equals(deferral.getLectId())) {
			throw new IllegalArgumentException("The application is already assigned to that lecturer.");
		}
		String previous = lecturerLabel(deferral.getLectId());
		deferralDAO.reassignDeferral(id, newLecturerId);
		deferralDAO.addHistory(id, DeferralHistory.REASSIGNED, administrator.getName(), previous,
				lecturerLabel(newLecturerId), trimmed);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void correctDeferral(int id, String reason, String approval, String rejectionReason,
			String correctionReason) {
		Authentication administrator = requireAdministrator();
		Deferral deferral = deferralDAO.getDeferral(id);
		if (deferral == null) {
			throw new InvalidDeferralStateException("Deferral does not exist.");
		}
		String newReason = reason == null ? null : reason.trim();
		if (newReason != null && newReason.length() > 1000) {
			throw new IllegalArgumentException("The reason must not exceed 1000 characters.");
		}
		if (newReason != null && !newReason.equals(deferral.getReason() == null ? "" : deferral.getReason())) {
			deferralDAO.updateDeferralReason(id, newReason.isEmpty() ? null : newReason);
			deferralDAO.addHistory(id, DeferralHistory.CORRECTED, administrator.getName(),
					"Student reason: " + abbreviate(deferral.getReason()),
					"Student reason: " + abbreviate(newReason), correctionReason);
		}
		if (approval != null && !approval.trim().isEmpty()) {
			String requested = normaliseApproval(approval);
			String newRejection = rejectionReason == null || rejectionReason.trim().isEmpty() ? null
					: rejectionReason.trim();
			if (newRejection != null && newRejection.length() > 1000) {
				throw new IllegalArgumentException("The rejection reason must not exceed 1000 characters.");
			}
			boolean decisionChanged = !requested.equalsIgnoreCase(deferral.getApproval())
					|| (newRejection == null ? deferral.getRejectionReason() != null
							: !newRejection.equals(deferral.getRejectionReason()));
			if (decisionChanged) {
				if (correctionReason == null || correctionReason.trim().isEmpty()) {
					throw new IllegalArgumentException("A reason is required to correct a decision.");
				}
				if (!Deferral.REJECTED.equals(requested)) {
					newRejection = null;
				} else if (newRejection == null) {
					throw new IllegalArgumentException("A rejection reason is required when the status is Rejected.");
				}
				deferralDAO.updateDecisionDetails(id, requested, administrator.getName(), newRejection);
				deferralDAO.addHistory(id, DeferralHistory.CORRECTED, administrator.getName(),
						statusText(deferral.getApproval()) + decisionDetail(deferral.getRejectionReason()),
						statusText(requested) + decisionDetail(newRejection), correctionReason.trim());
			}
		}
	}

	private String normaliseApproval(String approval) {
		for (String valid : new String[] { Deferral.PENDING, Deferral.APPROVED, Deferral.REJECTED,
				Deferral.WITHDRAWN }) {
			if (valid.equalsIgnoreCase(approval.trim())) {
				return valid;
			}
		}
		throw new IllegalArgumentException("Unknown deferral status.");
	}

	private String statusText(String approval) {
		if (Deferral.APPROVED.equalsIgnoreCase(approval)) {
			return "Approved";
		}
		if (Deferral.PENDING.equalsIgnoreCase(approval)) {
			return "Pending";
		}
		return approval;
	}

	private String decisionDetail(String rejectionReason) {
		return rejectionReason == null ? "" : " (" + abbreviate(rejectionReason) + ")";
	}

	private String abbreviate(String text) {
		if (text == null) {
			return "(none)";
		}
		return text.length() > 120 ? text.substring(0, 117) + "..." : text;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void archiveDeferral(int id, String reason) {
		Authentication administrator = requireAdministrator();
		if (deferralDAO.archiveDeferral(id, administrator.getName()) != 1) {
			throw new InvalidDeferralStateException("Deferral does not exist or is already archived.");
		}
		deferralDAO.addHistory(id, DeferralHistory.ARCHIVED, administrator.getName(), null, null,
				reason == null || reason.trim().isEmpty() ? null : reason.trim());
	}

	@Override
	public List<com.defermentsystem.domain.RegistrationChoice> listRegistrationChoices() {
		requireAdministrator();
		return deferralDAO.listRegistrationChoices();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void reassignProgrammeCoordinator(int groupId, String newCoordinatorId, String reason) {
		Authentication administrator = requireAdministrator();
		String trimmed = reason == null ? "" : reason.trim();
		if (trimmed.isEmpty()) {
			throw new IllegalArgumentException("A reason for the reassignment is required.");
		}
		if (trimmed.length() > 1000) {
			throw new IllegalArgumentException("The reason must not exceed 1000 characters.");
		}
		ProgrammeApplication application = deferralDAO.getProgrammeApplication(groupId);
		if (application == null) {
			throw new InvalidDeferralStateException("Programme application does not exist.");
		}
		if (newCoordinatorId == null || newCoordinatorId.trim().isEmpty()) {
			throw new IllegalArgumentException("Select the lecturer to give oversight to.");
		}
		try {
			lecturerDAO.getLecturer(newCoordinatorId);
		} catch (EmptyResultDataAccessException e) {
			throw new IllegalArgumentException("The selected lecturer does not exist.");
		}
		if (newCoordinatorId.equals(application.getCoordinatorId())) {
			throw new IllegalArgumentException("That lecturer already has oversight of this application.");
		}
		String previous = "Programme coordinator " + lecturerLabel(application.getCoordinatorId());
		deferralDAO.updateProgrammeApplicationCoordinator(groupId, newCoordinatorId);
		for (Deferral module : application.getModules()) {
			deferralDAO.addHistory(module.getDefId(), DeferralHistory.REASSIGNED, administrator.getName(), previous,
					"Programme coordinator " + lecturerLabel(newCoordinatorId), trimmed);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void restoreDeferral(int id) {
		Authentication administrator = requireAdministrator();
		if (deferralDAO.restoreDeferral(id) != 1) {
			throw new InvalidDeferralStateException("Deferral does not exist or is not archived.");
		}
		deferralDAO.addHistory(id, DeferralHistory.RESTORED, administrator.getName(), null, null, null);
	}

}

