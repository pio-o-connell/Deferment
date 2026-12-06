package com.defermentsystem.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.sql.DataSource;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;

import com.defermentsystem.domain.Deferral;
import com.defermentsystem.domain.DeferralHistory;
import com.defermentsystem.domain.ProgrammeApplication;
import com.defermentsystem.exceptions.AssignmentMissingException;
import com.defermentsystem.exceptions.InvalidDeferralStateException;
import com.defermentsystem.exceptions.RecordInUseException;
import com.defermentsystem.service.AssignmentService;
import com.defermentsystem.service.DeferralService;
import com.defermentsystem.service.LecturerService;
import com.defermentsystem.service.StudentService;
import com.defermentsystem.service.UserAccountService;
import com.github.springtestdbunit.DbUnitTestExecutionListener;
import com.github.springtestdbunit.annotation.DatabaseOperation;
import com.github.springtestdbunit.annotation.DatabaseSetup;

/**
 * Lecturer assignment routing, programme application grouping, application tracking, administrative
 * reassignment/archival and the server-side permission checks of the service layer.
 *
 * Seed data: student R0020934 (Jean) is registered for COMP8038 (CRN 23317, lecturer L001) and
 * COMP8016 (CRN 22780, lecturer L002) on programme KCLDC_Y4, whose coordinator is L002.
 */
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration({ "classpath:test-repository-context.xml" })
@TestExecutionListeners({ DependencyInjectionTestExecutionListener.class, DbUnitTestExecutionListener.class })
@DatabaseSetup(value = "classpath:databaseEntries.xml", type = DatabaseOperation.CLEAN_INSERT)
public class AssignmentRoutingTest {

	private static final String JEAN = "R0020934";
	private static final String BILL = "R0004444";
	private static final byte[] DOCUMENT = "%PDF-1.4\n%%EOF".getBytes();

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	@Autowired
	private DataSource dataSource;
	@Autowired
	private DeferralService deferrals;
	@Autowired
	private AssignmentService assignments;
	@Autowired
	private StudentService students;
	@Autowired
	private LecturerService lecturers;
	@Autowired
	private com.defermentsystem.service.ModuleService modules;
	@Autowired
	private com.defermentsystem.service.ProgrammeService programmes;
	@Autowired
	private UserAccountService users;

	private JdbcTemplate jdbc;

	@Before
	public void cleanTrackingTables() {
		jdbc = new JdbcTemplate(dataSource);
		jdbc.update("delete from deferral_history");
		jdbc.update("delete from programme_application");
		jdbc.update("delete from deferrals");
		login(JEAN, "ROLE_USER");
	}

	@After
	public void clearAuthentication() {
		SecurityContextHolder.clearContext();
	}

	private void login(String name, String... roles) {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken(name, "n/a", AuthorityUtils.createAuthorityList(roles)));
	}

	private Path uploads() throws Exception {
		return temporaryFolder.newFolder().toPath();
	}

	// ----- Automatic routing -----

	@Test
	public void moduleDeferralIsRoutedToTheModuleLecturerAndPersistsTheReason() throws Exception {
		int id = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Family illness", DOCUMENT, uploads());

		Deferral deferral = deferrals.getDeferralForViewer(id);
		assertEquals("L001", deferral.getLectId());
		assertEquals("Family illness", deferral.getReason());
		assertEquals("KCLDC_Y4", deferral.getProgrammeId());
		assertEquals("MODULE", deferral.getApplicationType());
		assertNull(deferral.getGroupId());
		assertNotNull(deferral.getSubmittedAt());
		assertNotNull("The document receipt is recorded only after the upload succeeded",
				deferral.getDocumentReceivedAt());
		assertNull(deferral.getDecisionAt());
	}

	@Test
	public void programmeDeferralIsGroupedAndEachModuleGoesToItsOwnLecturer() throws Exception {
		Path directory = uploads();
		ArrayList<Integer> ids = deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Moving abroad",
				DOCUMENT, directory);

		assertEquals(2, ids.size());
		Set<String> lecturersUsed = new HashSet<String>();
		Set<Integer> groups = new HashSet<Integer>();
		for (Integer id : ids) {
			Deferral deferral = deferrals.getDeferralForViewer(id);
			lecturersUsed.add(deferral.getLectId());
			groups.add(deferral.getGroupId());
			assertEquals("PROGRAMME", deferral.getApplicationType());
			assertTrue(Files.exists(directory.resolve(id + ".pdf")));
		}
		assertEquals(new HashSet<String>(Arrays.asList("L001", "L002")), lecturersUsed);
		assertEquals("All module records belong to one programme application", 1, groups.size());

		ProgrammeApplication application = deferrals.getProgrammeApplicationForViewer(groups.iterator().next());
		assertEquals("L002", application.getCoordinatorId());
		assertEquals(2, application.getModules().size());
		assertEquals("Pending", application.getOverallStatus());
		assertNotNull(application.getDocumentReceivedAt());
		assertEquals(1, deferrals.listProgrammeApplicationsByStudent(JEAN).size());
	}

	@Test
	public void missingModuleAssignmentPreventsSubmissionAndCreatesNothing() throws Exception {
		jdbc.update("update modules set Lect_ID = null where CRN = 23317");
		Path directory = uploads();
		try {
			deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Reason", DOCUMENT, directory);
			fail("A programme deferral with an unassigned module must not be submitted");
		} catch (AssignmentMissingException expected) {
			assertTrue(expected.getMessage().contains("administrator"));
		}
		assertEquals(0, (int) jdbc.queryForObject("select count(*) from deferrals", Integer.class));
		assertEquals(0, (int) jdbc.queryForObject("select count(*) from programme_application", Integer.class));
		try (java.util.stream.Stream<Path> files = Files.list(directory)) {
			assertEquals("No orphan documents", 0, files.count());
		}
		try {
			deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, directory);
			fail("A module deferral without an assigned lecturer must not be submitted");
		} catch (AssignmentMissingException expected) {
			// expected
		}
	}

	@Test
	public void missingProgrammeCoordinatorPreventsProgrammeDeferral() throws Exception {
		jdbc.update("update programme set Coord_ID = null where Programme_ID = 'KCLDC_Y4'");
		try {
			deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Reason", DOCUMENT, uploads());
			fail("A programme without a coordinator must not accept a programme deferral");
		} catch (AssignmentMissingException expected) {
			// expected
		}
		assertEquals(0, (int) jdbc.queryForObject("select count(*) from programme_application", Integer.class));
	}

	@Test
	public void reasonIsRequiredForStudentSubmissions() throws Exception {
		try {
			deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "   ", DOCUMENT, uploads());
			fail("A blank reason must be rejected");
		} catch (IllegalArgumentException expected) {
			assertTrue(expected.getMessage().contains("reason"));
		}
	}

	@Test
	public void applicationLimitsAreEnforced() throws Exception {
		for (int i = 0; i < 3; i++) {
			jdbc.update("insert into deferrals (Student_ID, Lect_ID, Programme_ID, Module_ID, Application_Type) "
					+ "values (?, 'L001', 'KCLDC_Y4', ?, 'MODULE')", JEAN, "OTHER" + i);
		}
		try {
			deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
			fail("A fourth module deferral must be rejected");
		} catch (IllegalArgumentException expected) {
			assertTrue(expected.getMessage().contains("maximum of 3"));
		}

		jdbc.update("delete from deferrals");
		deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Reason", DOCUMENT, uploads());
		jdbc.update("update deferrals set Approved = 'True'");
		try {
			deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Reason", DOCUMENT, uploads());
			fail("A second programme deferral must be rejected");
		} catch (IllegalArgumentException expected) {
			assertTrue(expected.getMessage().contains("Only 1 programme deferral"));
		}
	}

	@Test
	public void studentCanOnlyRegisterModulesHeIsRegisteredFor() throws Exception {
		try {
			deferrals.submitModuleDeferral(BILL, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
			fail("A module the student is not registered for must be rejected");
		} catch (IllegalArgumentException expected) {
			assertTrue(expected.getMessage().contains("not registered"));
		}
	}

	// ----- Assignments do not silently move existing applications -----

	@Test
	public void changingAnAssignmentDoesNotChangeExistingApplications() throws Exception {
		int existing = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());

		login("ADMIN", "ROLE_ADMIN");
		assignments.assignModuleLecturer(23317, "L003");

		assertEquals("L001", deferrals.getDeferralForViewer(existing).getLectId());
		assertEquals("L003", assignments.getModuleAssignment(23317).getLecturerId());

		login(JEAN, "ROLE_USER");
		deferrals.withdrawDeferral(existing);
		int fresh = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Again", DOCUMENT, uploads());
		assertEquals("New applications use the current assignment", "L003",
				deferrals.getDeferralForViewer(fresh).getLectId());
	}

	@Test
	public void assignmentsCanBeCreatedChangedAndRemovedByAnAdministratorOnly() {
		login("ADMIN", "ROLE_ADMIN");
		assignments.removeProgrammeAssignment("KCLDC");
		assertFalse(assignments.getProgrammeAssignment("KCLDC").isAssigned());
		assignments.assignProgrammeCoordinator("KCLDC", "L003");
		assertEquals("David Johnson", assignments.getProgrammeAssignment("KCLDC").getCoordinatorName());
		assertEquals(1, assignments.listModuleAssignments("KCLDC").stream()
				.filter(a -> a.getCrnNumber() == 22780).count());
		assignments.removeModuleAssignment(22780);
		assertFalse(assignments.getModuleAssignment(22780).isAssigned());
		try {
			assignments.assignModuleLecturer(22780, "NOPE");
			fail("An unknown lecturer must be rejected");
		} catch (IllegalArgumentException expected) {
			// expected
		}

		login("L001", "ROLE_LECTURER");
		try {
			assignments.assignModuleLecturer(22780, "L001");
			fail("Lecturers cannot modify assignments");
		} catch (AccessDeniedException expected) {
			// expected
		}
		login(JEAN, "ROLE_USER");
		try {
			assignments.listProgrammeAssignments();
			fail("Students cannot view assignment settings");
		} catch (AccessDeniedException expected) {
			// expected
		}
	}

	// ----- Decisions, tracking and history -----

	@Test
	public void decisionRecordsLecturerDateAndCannotBeRepeated() throws Exception {
		int id = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());

		login("L001", "ROLE_LECTURER");
		assertEquals(1, deferrals.listPendingDeferralDetailsByLecturer("L001").size());
		deferrals.decideDeferral(id, "L001", "Rejected", "Evidence missing");

		Deferral decided = deferrals.getDeferralForViewer(id);
		assertEquals("Rejected", decided.getApproval());
		assertEquals("L001", decided.getDecisionLecturerId());
		assertNotNull(decided.getDecisionAt());
		assertEquals("Evidence missing", decided.getRejectionReason());
		assertEquals(0, deferrals.listPendingDeferralDetailsByLecturer("L001").size());
		assertEquals(1, deferrals.listProcessedDeferralDetailsByLecturer("L001").size());
		try {
			deferrals.decideDeferral(id, "L001", "True");
			fail("A processed application cannot be decided again");
		} catch (InvalidDeferralStateException expected) {
			// expected
		}
		List<DeferralHistory> history = deferrals.listHistory(id);
		assertEquals(Arrays.asList(DeferralHistory.SUBMITTED, DeferralHistory.DOCUMENT_RECEIVED,
				DeferralHistory.DECIDED), eventTypes(history));
	}

	@Test
	public void coordinatorSeesTheGroupButCannotDecideOtherLecturersModules() throws Exception {
		ArrayList<Integer> ids = deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Reason", DOCUMENT, uploads());
		int groupId = deferrals.getDeferralForViewer(ids.get(0)).getGroupId();

		login("L002", "ROLE_LECTURER"); // programme coordinator and lecturer of CRN 22780 only
		assertEquals(1, deferrals.listProgrammeApplicationsByCoordinator("L002").size());
		assertEquals(2, deferrals.getProgrammeApplicationForViewer(groupId).getModules().size());
		assertEquals("Only the module assigned to the coordinator is routed to them", 1,
				deferrals.listPendingDeferralDetailsByLecturer("L002").size());
		int otherLecturersModule = 0;
		for (Integer id : ids) {
			if ("L001".equals(deferrals.getDeferralForViewer(id).getLectId())) {
				otherLecturersModule = id;
			}
		}
		try {
			deferrals.decideDeferral(otherLecturersModule, "L002", "True");
			fail("The coordinator may not decide another lecturer's module");
		} catch (InvalidDeferralStateException expected) {
			// expected
		}

		login("L003", "ROLE_LECTURER");
		try {
			deferrals.getProgrammeApplicationForViewer(groupId);
			fail("A lecturer who is not the coordinator cannot see the grouped application");
		} catch (AccessDeniedException expected) {
			// expected
		}
		try {
			deferrals.getDeferralForViewer(otherLecturersModule);
			fail("Lecturers cannot open applications assigned to someone else");
		} catch (AccessDeniedException expected) {
			// expected
		}
		try {
			deferrals.listPendingDeferralDetailsByLecturer("L001");
			fail("Lecturers cannot list another lecturer's applications");
		} catch (AccessDeniedException expected) {
			// expected
		}
	}

	@Test
	public void programmeStatusReflectsTheActualModuleDecisions() throws Exception {
		ArrayList<Integer> ids = deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Reason", DOCUMENT, uploads());
		int groupId = deferrals.getDeferralForViewer(ids.get(0)).getGroupId();

		login("L001", "ROLE_LECTURER");
		deferrals.decideDeferral(deferrals.listPendingDeferralDetailsByLecturer("L001").get(0).getDefId(),
				"L001", "True");
		login(JEAN, "ROLE_USER");
		ProgrammeApplication partial = deferrals.getProgrammeApplicationForViewer(groupId);
		assertEquals("In progress", partial.getOverallStatus());
		assertEquals(1, partial.getApprovedCount());
		assertEquals(1, partial.getPendingCount());

		login("L002", "ROLE_LECTURER");
		deferrals.decideDeferral(deferrals.listPendingDeferralDetailsByLecturer("L002").get(0).getDefId(),
				"L002", "Rejected", "No evidence");
		login(JEAN, "ROLE_USER");
		assertEquals("Decided (partly approved)", deferrals.getProgrammeApplicationForViewer(groupId).getOverallStatus());
	}

	// ----- Student permissions -----

	@Test
	public void studentsSeeAndWithdrawOnlyTheirOwnPendingApplications() throws Exception {
		int id = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());

		login(BILL, "ROLE_USER");
		assertEquals(0, deferrals.listDeferralDetailsByStudent(BILL).size());
		try {
			deferrals.listDeferralDetailsByStudent(JEAN);
			fail("Students cannot list another student's applications");
		} catch (AccessDeniedException expected) {
			// expected
		}
		try {
			deferrals.getDeferralForViewer(id);
			fail("Students cannot open another student's application");
		} catch (AccessDeniedException expected) {
			// expected
		}
		try {
			deferrals.withdrawDeferral(id);
			fail("Students cannot withdraw another student's application");
		} catch (AccessDeniedException expected) {
			// expected
		}

		login("L001", "ROLE_LECTURER");
		deferrals.decideDeferral(id, "L001", "True");
		login(JEAN, "ROLE_USER");
		try {
			deferrals.withdrawDeferral(id);
			fail("A decided application cannot be withdrawn");
		} catch (InvalidDeferralStateException expected) {
			// expected
		}
	}

	@Test
	public void withdrawingAProgrammeApplicationKeepsDecidedModulesAndHistory() throws Exception {
		ArrayList<Integer> ids = deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Reason", DOCUMENT, uploads());
		int groupId = deferrals.getDeferralForViewer(ids.get(0)).getGroupId();
		login("L001", "ROLE_LECTURER");
		deferrals.decideDeferral(deferrals.listPendingDeferralDetailsByLecturer("L001").get(0).getDefId(),
				"L001", "True");

		login(JEAN, "ROLE_USER");
		deferrals.withdrawProgrammeApplication(groupId);
		ProgrammeApplication application = deferrals.getProgrammeApplicationForViewer(groupId);
		assertEquals(1, application.getApprovedCount());
		assertEquals(1, application.getWithdrawnCount());
		assertEquals(0, application.getPendingCount());
	}

	// ----- Administrator management -----

	@Test
	public void reassignmentRecordsHistoryAndNeverErasesTheDecision() throws Exception {
		int id = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
		login("L001", "ROLE_LECTURER");
		deferrals.decideDeferral(id, "L001", "True");

		login("L001", "ROLE_LECTURER");
		try {
			deferrals.reassignDeferral(id, "L003", "Not allowed");
			fail("Lecturers cannot reassign applications");
		} catch (AccessDeniedException expected) {
			// expected
		}

		login("ADMIN", "ROLE_ADMIN");
		try {
			deferrals.reassignDeferral(id, "L003", " ");
			fail("A reason is mandatory");
		} catch (IllegalArgumentException expected) {
			// expected
		}
		deferrals.reassignDeferral(id, "L003", "Lecturer on leave");

		Deferral after = deferrals.getDeferralForViewer(id);
		assertEquals("L003", after.getLectId());
		assertEquals("True", after.getApproval());
		assertEquals("L001", after.getDecisionLecturerId());
		assertNotNull(after.getDecisionAt());

		DeferralHistory entry = deferrals.listHistory(id).get(deferrals.listHistory(id).size() - 1);
		assertEquals(DeferralHistory.REASSIGNED, entry.getEventType());
		assertEquals("ADMIN", entry.getActor());
		assertTrue(entry.getPreviousValue().contains("L001"));
		assertTrue(entry.getNewValue().contains("L003"));
		assertEquals("Lecturer on leave", entry.getReason());
		assertNotNull(entry.getCreatedAt());
	}

	@Test
	public void correctingADecisionRequiresAReasonAndKeepsThePreviousDecisionInHistory() throws Exception {
		int id = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
		login("L001", "ROLE_LECTURER");
		deferrals.decideDeferral(id, "L001", "Rejected", "Wrong form");

		login("ADMIN", "ROLE_ADMIN");
		try {
			deferrals.correctDeferral(id, "Reason", "True", null, "");
			fail("Changing a decision needs a correction reason");
		} catch (IllegalArgumentException expected) {
			// expected
		}
		deferrals.correctDeferral(id, "Reason", "True", null, "Form re-submitted in person");

		assertEquals("True", deferrals.getDeferralForViewer(id).getApproval());
		DeferralHistory entry = deferrals.listHistory(id).get(deferrals.listHistory(id).size() - 1);
		assertEquals(DeferralHistory.CORRECTED, entry.getEventType());
		assertTrue(entry.getPreviousValue().startsWith("Rejected"));
		assertTrue(entry.getNewValue().startsWith("Approved"));
		assertEquals("Form re-submitted in person", entry.getReason());
	}

	@Test
	public void deletingADeferralArchivesItAndPreservesHistory() throws Exception {
		int id = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
		login("L001", "ROLE_LECTURER");
		deferrals.decideDeferral(id, "L001", "True");

		login("ADMIN", "ROLE_ADMIN");
		deferrals.archiveDeferral(id, "Duplicate record");
		assertEquals(1, (int) jdbc.queryForObject("select count(*) from deferrals where Def_ID = ?", Integer.class, id));
		assertEquals(0, deferrals.listDeferralDetails(false).size());
		assertEquals(1, deferrals.listDeferralDetails(true).size());
		assertTrue(deferrals.getDeferralDetail(id).isArchived());

		login(JEAN, "ROLE_USER");
		assertEquals(0, deferrals.listDeferralDetailsByStudent(JEAN).size());
		login("L001", "ROLE_LECTURER");
		assertEquals(0, deferrals.listProcessedDeferralDetailsByLecturer("L001").size());

		login("ADMIN", "ROLE_ADMIN");
		deferrals.restoreDeferral(id);
		assertEquals(1, deferrals.listDeferralDetails(false).size());
		List<String> events = eventTypes(deferrals.listHistory(id));
		assertTrue(events.contains(DeferralHistory.ARCHIVED));
		assertTrue(events.contains(DeferralHistory.RESTORED));
		assertTrue(events.contains(DeferralHistory.DECIDED));
	}

	@Test
	public void lecturersAndStudentsCannotManageDeferralRecords() throws Exception {
		int id = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
		for (String role : new String[] { "ROLE_USER", "ROLE_LECTURER" }) {
			login("L001", role);
			try {
				deferrals.archiveDeferral(id, "x");
				fail("Only administrators may delete deferrals");
			} catch (AccessDeniedException expected) {
				// expected
			}
			try {
				deferrals.correctDeferral(id, "Changed", null, null, null);
				fail("Only administrators may edit deferrals");
			} catch (AccessDeniedException expected) {
				// expected
			}
			try {
				deferrals.createAdministrativeDeferral(JEAN, null, 23317, false, null, "x");
				fail("Only administrators may create deferrals administratively");
			} catch (AccessDeniedException expected) {
				// expected
			}
			try {
				deferrals.listDeferralDetails(true);
				fail("Only administrators may list all deferrals");
			} catch (AccessDeniedException expected) {
				// expected
			}
		}
	}

	@Test
	public void administratorCanCreateAnAdministrativeDeferralThatIsRoutedAutomatically() {
		login("ADMIN", "ROLE_ADMIN");
		ArrayList<Integer> ids = deferrals.createAdministrativeDeferral(JEAN, null, 22780, false, null, "Phone request");
		assertEquals(1, ids.size());
		assertEquals("L002", deferrals.getDeferralDetail(ids.get(0)).getLectId());
		assertEquals(DeferralHistory.CREATED_BY_ADMIN,
				deferrals.listHistory(ids.get(0)).get(deferrals.listHistory(ids.get(0)).size() - 1).getEventType());
	}

	// ----- Records referenced by deferrals cannot be hard deleted -----

	@Test
	public void recordsWithDeferralHistoryCannotBeDeleted() throws Exception {
		deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
		login("ADMIN", "ROLE_ADMIN");
		try {
			students.deleteStudent(JEAN);
			fail("A student with deferrals must not be deleted");
		} catch (RecordInUseException expected) {
			// expected
		}
		try {
			lecturers.deleteLecturer("L001");
			fail("A lecturer referenced by deferrals must not be deleted");
		} catch (RecordInUseException expected) {
			// expected
		}
		students.deleteStudent(BILL);
		lecturers.deleteLecturer("L003");
		assertEquals(1, (int) jdbc.queryForObject("select count(*) from deferrals", Integer.class));
	}

	@Test
	public void recordsReferencedByDeferralsAreArchivedAndCanBeRestored() throws Exception {
		deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
		login("ADMIN", "ROLE_ADMIN");

		assertTrue(students.removeStudent(JEAN));
		assertEquals(1, students.listArchivedStudents().size());
		assertFalse(students.listStudents().stream().anyMatch(s -> JEAN.equals(s.getStudentId())));
		students.restoreStudent(JEAN);
		assertTrue(students.listStudents().stream().anyMatch(s -> JEAN.equals(s.getStudentId())));

		assertTrue(lecturers.removeLecturer("L001"));
		assertEquals(1, lecturers.listArchivedLecturers().size());
		assertEquals("An archived lecturer no longer holds assignments", 0,
				(int) jdbc.queryForObject("select count(*) from modules where Lect_ID = 'L001'", Integer.class));
		lecturers.restoreLecturer("L001");
		assertEquals(0, lecturers.listArchivedLecturers().size());

		assertTrue(modules.removeModule("COMP8038", 23317));
		assertEquals(1, modules.listArchivedModules().size());
		modules.restoreModule("COMP8038", 23317);
		assertEquals(0, modules.listArchivedModules().size());

		assertTrue(programmes.removeProgramme("KCLDC_Y4"));
		assertEquals(1, programmes.listArchivedProgrammes().size());
		programmes.restoreProgramme("KCLDC_Y4");
		assertEquals(0, programmes.listArchivedProgrammes().size());

		assertFalse("A record with no deferrals is deleted outright", students.removeStudent(BILL));
		assertEquals(0, students.listArchivedStudents().size());
	}

	@Test
	public void notificationsGoOnlyToModuleLecturersOnceEachWithTheirOwnModules() throws Exception {
		ArrayList<Integer> ids = deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Reason", DOCUMENT, uploads());
		List<com.defermentsystem.domain.LecturerNotification> notifications = deferrals.listLecturerNotifications(ids);
		assertEquals("One email per lecturer", 2, notifications.size());
		for (com.defermentsystem.domain.LecturerNotification notification : notifications) {
			assertEquals("PROGRAMME", notification.getApplicationType());
			assertEquals("KCLDC_Y4", notification.getProgrammeId());
			assertEquals(JEAN, notification.getStudentId());
			assertNotNull(notification.getSubmittedAt());
			assertEquals("Each lecturer is told only about their own module", 1, notification.getModuleNames().size());
		}

		// L003 coordinates nothing relevant here: only module lecturers are ever notified
		jdbc.update("update programme set Coord_ID = 'L003' where Programme_ID = 'KCLDC_Y4'");
		for (com.defermentsystem.domain.LecturerNotification notification : deferrals.listLecturerNotifications(ids)) {
			assertFalse("L003".equals(notification.getLecturer().getLectId()));
		}
	}

	@Test
	public void confirmingTheSameApplicationTwiceDoesNotCreateADuplicate() throws Exception {
		deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
		try {
			deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
			fail("A second confirmation of the same module must be refused");
		} catch (IllegalArgumentException expected) {
			assertTrue(expected.getMessage().contains("already exists"));
		}
		assertEquals(1, (int) jdbc.queryForObject("select count(*) from deferrals", Integer.class));
	}

	@Test
	public void rejectedAndWithdrawnApplicationsDoNotCountTowardsTheLimits() throws Exception {
		for (int i = 0; i < 3; i++) {
			jdbc.update("insert into deferrals (Student_ID, Lect_ID, Programme_ID, Module_ID, Application_Type, Approved) "
					+ "values (?, 'L001', 'KCLDC_Y4', ?, 'MODULE', ?)", JEAN, "OTHER" + i,
					i == 0 ? "Rejected" : "Withdrawn");
		}
		jdbc.update("insert into deferrals (Student_ID, Lect_ID, Programme_ID, Module_ID, Application_Type, Approved) "
				+ "values (?, 'L001', 'KCLDC_Y4', 'OTHER9', 'MODULE', 'Rejected')", JEAN);
		deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
	}

	@Test
	public void rejectionRequiresAReasonInTheServiceAndOnlyAdministratorsCanDeleteRawRecords() throws Exception {
		int id = deferrals.submitModuleDeferral(JEAN, "COMP8038", 23317, "Reason", DOCUMENT, uploads());
		login("L001", "ROLE_LECTURER");
		try {
			deferrals.decideDeferral(id, "L001", "Rejected", " ");
			fail("A rejection without a reason must be refused");
		} catch (InvalidDeferralStateException expected) {
			assertTrue(expected.getMessage().contains("reason"));
		}
		assertEquals("False", deferrals.getDeferralForViewer(id).getApproval());
		try {
			deferrals.deleteDeferralById(id);
			fail("Only administrators may hard delete deferrals");
		} catch (AccessDeniedException expected) {
			// expected
		}
	}

	@Test
	public void assignmentsApplyToTheWholeProgrammeFamily() {
		login("ADMIN", "ROLE_ADMIN");
		jdbc.update("insert into programme (Programme_ID, Num_Years, Coord_ID, Prog_Year) values ('KCLDC_Y5', 5, 'L001', 5)");
		assertTrue("Year rows with different coordinators are reported as mixed",
				assignments.getProgrammeAssignment("KCLDC").isMixed());
		assignments.assignProgrammeCoordinator("KCLDC", "L003");
		assertEquals(2, (int) jdbc.queryForObject(
				"select count(*) from programme where Programme_ID in ('KCLDC_Y4', 'KCLDC_Y5') and Coord_ID = 'L003'", Integer.class));
		assertFalse(assignments.getProgrammeAssignment("KCLDC").isMixed());
		assertEquals(2, assignments.getProgrammeAssignment("KCLDC").getYearCount());
	}

	@Test
	public void administratorCanReassignTheCoordinatorOfAGroupedApplication() throws Exception {
		ArrayList<Integer> ids = deferrals.submitProgrammeDeferral(JEAN, "KCLDC_Y4", "Reason", DOCUMENT, uploads());
		int groupId = deferrals.getDeferralForViewer(ids.get(0)).getGroupId();

		login("L002", "ROLE_LECTURER");
		try {
			deferrals.reassignProgrammeCoordinator(groupId, "L003", "x");
			fail("Only administrators may reassign oversight");
		} catch (AccessDeniedException expected) {
			// expected
		}
		login("ADMIN", "ROLE_ADMIN");
		try {
			deferrals.reassignProgrammeCoordinator(groupId, "L003", " ");
			fail("A reason is required");
		} catch (IllegalArgumentException expected) {
			// expected
		}
		deferrals.reassignProgrammeCoordinator(groupId, "L003", "Coordinator on leave");
		assertEquals("L003", deferrals.getProgrammeApplicationForViewer(groupId).getCoordinatorId());
		assertEquals("The module lecturers are unchanged", new HashSet<String>(Arrays.asList("L001", "L002")),
				new HashSet<String>(Arrays.asList(deferrals.getDeferralForViewer(ids.get(0)).getLectId(),
						deferrals.getDeferralForViewer(ids.get(1)).getLectId())));
		List<DeferralHistory> history = deferrals.listHistory(ids.get(0));
		assertEquals(DeferralHistory.REASSIGNED, history.get(history.size() - 1).getEventType());
	}

	@Test
	public void deletingALecturerUnassignsInsteadOfDeletingModulesAndProgrammes() {
		login("ADMIN", "ROLE_ADMIN");
		lecturers.deleteLecturer("L002");
		assertEquals(2, (int) jdbc.queryForObject("select count(*) from modules where Lect_ID is null", Integer.class));
		assertEquals(4, (int) jdbc.queryForObject("select count(*) from modules", Integer.class));
		assertNull(jdbc.queryForObject("select Coord_ID from programme where Programme_ID = 'KCLDC_Y4'", String.class));
	}

	// ----- User accounts -----

	@Test
	public void userAccountManagementIsRestrictedAndKeepsAnAdministrator() {
		login(JEAN, "ROLE_USER");
		try {
			users.listUsers();
			fail("Students cannot manage accounts");
		} catch (AccessDeniedException expected) {
			// expected
		}

		login("ADMIN", "ROLE_ADMIN");
		users.createUser("NEWUSER", "secret1", true, Arrays.asList("ROLE_LECTURER"));
		assertEquals("Lecturer", users.listUsers().stream().filter(u -> u.getUsername().equals("NEWUSER"))
				.findFirst().get().getRoleLabel());
		int newId = users.listUsers().stream().filter(u -> u.getUsername().equals("NEWUSER")).findFirst().get().getUserId();
		users.updateUser(newId, "NEWUSER", "", true, Arrays.asList("ROLE_USER", "ROLE_LECTURER"));
		assertEquals("Lecturer", users.getUser(newId).getRoleLabel());
		users.deleteUser(newId);

		int adminId = users.listUsers().stream().filter(u -> u.getUsername().equals("ADMIN")).findFirst().get().getUserId();
		try {
			users.deleteUser(adminId);
			fail("An administrator cannot delete their own account");
		} catch (IllegalArgumentException expected) {
			// expected
		}
		try {
			users.updateUser(adminId, "ADMIN", "", true, Arrays.asList("ROLE_USER"));
			fail("An administrator cannot remove their own administrator role");
		} catch (IllegalArgumentException expected) {
			// expected
		}
		try {
			users.createUser("BAD", "x", true, Arrays.asList("ROLE_USER"));
			fail("A short password must be rejected");
		} catch (IllegalArgumentException expected) {
			// expected
		}
		try {
			users.createUser("BAD2", "secret1", true, Arrays.asList("ROLE_SUPER"));
			fail("An unknown role must be rejected");
		} catch (IllegalArgumentException expected) {
			// expected
		}
	}

	private List<String> eventTypes(List<DeferralHistory> history) {
		List<String> types = new ArrayList<String>();
		for (DeferralHistory entry : history) {
			types.add(entry.getEventType());
		}
		return types;
	}
}
