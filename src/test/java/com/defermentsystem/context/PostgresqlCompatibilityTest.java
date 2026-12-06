package com.defermentsystem.context;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Collections;

import org.junit.Assume;
import org.junit.Test;
import org.springframework.core.io.FileSystemResourceLoader;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.support.XmlWebApplicationContext;

import com.defermentsystem.domain.Deferral;
import com.defermentsystem.repository.DeferralDAO;
import com.defermentsystem.repository.ProgrammeDAO;
import com.defermentsystem.repository.UserAccountDAO;

public class PostgresqlCompatibilityTest {

    @Test
    public void applicationUsesPostgresqlForAccountsAndDeferrals() {
        String databaseUrl = System.getenv("DEFERMENT_POSTGRES_TEST_URL");
        Assume.assumeTrue("Set DEFERMENT_POSTGRES_TEST_URL only for a disposable PostgreSQL database",
                databaseUrl != null && !databaseUrl.isEmpty());

        XmlWebApplicationContext context = new XmlWebApplicationContext();
        context.setEnvironment(new MockEnvironment().withProperty("DATABASE_URL", databaseUrl));
        context.setServletContext(new MockServletContext(
                new File("src/main/webapp").getAbsolutePath(), new FileSystemResourceLoader()));
        context.setConfigLocations("/WEB-INF/root-context.xml", "/WEB-INF/spring-security.xml");
        try {
            context.refresh();
            JdbcTemplate jdbc = new JdbcTemplate(context.getBean("dataSource", javax.sql.DataSource.class));
            DeferralDAO deferrals = context.getBean(DeferralDAO.class);
            ProgrammeDAO programmes = context.getBean(ProgrammeDAO.class);
            UserAccountDAO accounts = context.getBean(UserAccountDAO.class);
            UserDetailsService users = context.getBean("jdbcUserDetailsService", UserDetailsService.class);
            TransactionTemplate transaction = new TransactionTemplate(
                    context.getBean("transactionManager", DataSourceTransactionManager.class));
            transaction.execute(status -> {
                status.setRollbackOnly();
                jdbc.update("insert into lecturer (Lect_ID, Firstname, Surname, Lecturer_Email) values (?, ?, ?, ?)",
                        "TESTL", "Test", "Lecturer", "lecturer@example.test");
                jdbc.update("insert into student (Student_ID, Firstname, Surname) values (?, ?, ?)",
                        "TESTS", "Test", "Student");
                jdbc.update("insert into programme (Programme_ID, Num_Years, Coord_ID, Prog_Year) values (?, ?, ?, ?)",
                        "TESTPROG", 1, "TESTL", 1);
                jdbc.update("insert into semester (Semester_ID, Programme_ID, StartDate, FinishDate) values (?, ?, ?, ?)",
                        "TESTSEM", "TESTPROG", "Sept", "Dec");
                jdbc.update("insert into modules (Module_ID, CRN, Name, Lect_ID, Semester_ID) values (?, ?, ?, ?, ?)",
                        "TESTMOD", 90001, "Test module", "TESTL", "TESTSEM");
                jdbc.update("insert into modules (Module_ID, CRN, Name, Lect_ID, Semester_ID) values (?, ?, ?, ?, ?)",
                        "TESTMOD", 90002, "Test module", "TESTL", "TESTSEM");
                jdbc.update("insert into registration (Student_ID, CRN, Programme_ID) values (?, ?, ?)",
                        "TESTS", 90001, "TESTPROG");

                int userId = accounts.createUser("TESTS", "{noop}test-only", true);
                accounts.replaceRoles(userId, Collections.singletonList("ROLE_USER"));
                assertTrue(accounts.getUser(userId).isEnabled());
                assertEquals("ROLE_USER", users.loadUserByUsername("tests").getAuthorities().iterator().next().getAuthority());
                assertEquals(userId, accounts.findByUsername("tests").getUserId());
                assertNull(accounts.findByUsername("different"));
                assertEquals(0, jdbc.queryForObject(
                        "select count(*) from users where USERNAME = ? and PASSWORD = ?",
                        Integer.class, "tests", "{NOOP}test-only").intValue());

                int id = deferrals.createModuleDeferralGetId("TESTS", "TESTMOD", 90001, "Test reason", null);
                Deferral stored = deferrals.getDeferral(id);
                assertTrue(id >= 782);
                assertEquals("TESTS", stored.getStudentId());
                assertEquals("TESTMOD", stored.getModuleId());
                assertEquals("Test reason", stored.getReason());
                assertNotNull(stored.getSubmittedAt());
                assertEquals(1, deferrals.listDeferralDetailsByStudent("tests").size());
                assertEquals(1, deferrals.listPendingDeferralDetailsByLecturer("testl").size());
                assertEquals("TESTPROG", programmes.getProgramme("testprog").getProgrammeId());

                int programmeDeferral = deferrals.createProgrammeDeferralGetId("TESTS", "TESTPROG", "Test").get(0);
                assertNotNull(deferrals.getProgrammeApplication(deferrals.getDeferral(programmeDeferral).getGroupId()));

                Object savepoint = status.createSavepoint();
                programmes.deleteProgramme("testprog");
                assertEquals(0, jdbc.queryForObject("select count(*) from programme", Integer.class).intValue());
                status.rollbackToSavepoint(savepoint);
                status.releaseSavepoint(savepoint);

                jdbc.update("insert into registration (Student_ID, CRN, Programme_ID) values (?, ?, ?)",
                        "tests", 90002, "testprog");
                int mixedCaseId = deferrals.createModuleDeferralGetId("tests", "testmod", 90002, "Mixed case", null);
                assertEquals("testmod", deferrals.getDeferral(mixedCaseId).getModuleId());

                savepoint = status.createSavepoint();
                assertThrows(DataIntegrityViolationException.class,
                        () -> jdbc.update("update deferrals set Module_ID = ? where Def_ID = ?", "MISSING", id));
                status.rollbackToSavepoint(savepoint);
                status.releaseSavepoint(savepoint);
                jdbc.update("update modules set Module_ID = ? where CRN = ?", "NEWTEST", 90001);
                assertEquals("NEWTEST", deferrals.getDeferral(id).getModuleId());
                jdbc.update("delete from modules where CRN = ?", 90001);
                assertEquals(0, jdbc.queryForObject("select count(*) from deferrals where Def_ID = ?", Integer.class, id).intValue());
                return null;
            });
        } finally {
            context.close();
        }
    }
}
