import edu.icu.Main;
import edu.icu.data.DatabaseManager;
import edu.icu.model.Student;
import edu.icu.model.Submission;
import edu.icu.service.ImageMatchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class OverrideSessionLoggingTest {
    @TempDir
    Path tempDir;

    private DatabaseManager db;
    private ImageMatchService matchService;
    private Path refImage;
    private Path matchImage;
    private Path imposterImage;

    @BeforeEach
    void setUp() throws Exception {
        db = new DatabaseManager(tempDir.resolve("test.db").toString());
        matchService = new ImageMatchService();

        byte[] ref = new byte[200];
        byte[] imposter = new byte[200];
        for (int i = 0; i < 200; i++) {
            ref[i] = (byte) i;
            imposter[i] = (byte) (255 - i);
        }
        refImage = Files.write(tempDir.resolve("1001_ref.jpg"), ref);
        matchImage = Files.write(tempDir.resolve("1001_live_match.jpg"), ref);
        imposterImage = Files.write(tempDir.resolve("imposter.jpg"), imposter);

        db.upsertStudent(new Student("1001", "Alice", "Smith", "alice.smith@university.edu",
                "CS101-A", refImage.toAbsolutePath().toString()));
    }

    // ---------- helpers ----------

    /** Runs menu option 2 (Student Lookup & Exam Intake) with the given typed lines. Returns console output. */
    private String runIntake(String... lines) throws Exception {
        String input = String.join("\n", lines) + "\n";
        Scanner scanner = new Scanner(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
        Method m = Main.class.getDeclaredMethod("handleStudentIntake",
                Scanner.class, DatabaseManager.class, ImageMatchService.class);
        m.setAccessible(true);
        return captureOutput(() -> m.invoke(null, scanner, db, matchService));
    }

    /** Runs menu option 3 (View All Session Logs). Returns console output. */
    private String runViewLogs() throws Exception {
        Method m = Main.class.getDeclaredMethod("handleViewLogs", DatabaseManager.class);
        m.setAccessible(true);
        return captureOutput(() -> m.invoke(null, db));
    }

    private interface Action { void run() throws Exception; }

    private String captureOutput(Action action) throws Exception {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            action.run();
        } catch (InvocationTargetException e) {
            throw (e.getCause() instanceof Exception ex) ? ex : e;
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private String imposter() { return imposterImage.toAbsolutePath().toString(); }
    private String match() { return matchImage.toAbsolutePath().toString(); }

    // ---------- test cases ----------

    @Test
    @DisplayName("OSL-TC-001 Valid override reason is saved with the override")
    void validOverrideReasonSaved() throws Exception {
        runIntake("1001", imposter(), "y", "Checked student ID card in person");

        List<Submission> logs = db.getAllSubmissions();
        assertEquals(1, logs.size());
        assertEquals("ACCEPTED_WITH_OVERRIDE", logs.get(0).getStatus());
        assertEquals("Checked student ID card in person", logs.get(0).getOverrideReason());
        assertTrue(logs.get(0).getMatchScore() < ImageMatchService.MATCH_THRESHOLD);
    }

    @Test
    @DisplayName("OSL-TC-002 Empty override reason is rejected")
    void emptyOverrideReasonRejected() throws Exception {
        // operator presses Enter with no reason, then gives a real one when asked again
        runIntake("1001", imposter(), "y", "", "Checked student ID card in person");

        List<Submission> logs = db.getAllSubmissions();
        assertEquals(1, logs.size(), "only one submission should be logged");
        assertEquals("ACCEPTED_WITH_OVERRIDE", logs.get(0).getStatus());
        String reason = logs.get(0).getOverrideReason();
        assertNotNull(reason, "override was logged with no reason");
        assertFalse(reason.isBlank(), "override was logged with an empty reason");
    }

    @Test
    @DisplayName("OSL-TC-003 Whitespace-only override reason is rejected")
    void whitespaceOverrideReasonRejected() throws Exception {
        runIntake("1001", imposter(), "y", "     ", "Checked student ID card in person");

        List<Submission> logs = db.getAllSubmissions();
        assertEquals(1, logs.size());
        String reason = logs.get(0).getOverrideReason();
        assertNotNull(reason, "override was logged with no reason");
        assertFalse(reason.isBlank(), "override was logged with a blank reason");
    }

    @Test
    @DisplayName("OSL-TC-004 Declined override is logged as FLAGGED")
    void declinedOverrideLoggedAsFlagged() throws Exception {
        runIntake("1001", imposter(), "n");

        List<Submission> logs = db.getAllSubmissions();
        assertEquals(1, logs.size());
        assertEquals("FLAGGED", logs.get(0).getStatus());
        assertEquals("1001", logs.get(0).getStudentId());
    }

    @Test
    @DisplayName("OSL-TC-005 Declined override leaves the override reason empty")
    void declinedOverrideHasNoOverrideReason() throws Exception {
        runIntake("1001", imposter(), "n");

        Submission s = db.getAllSubmissions().get(0);
        assertEquals("FLAGGED", s.getStatus());
        assertTrue(s.getOverrideReason() == null || s.getOverrideReason().isBlank(),
                "no override happened, but override_reason = '" + s.getOverrideReason() + "'");
    }

    @Test
    @DisplayName("OSL-TC-006 Answer other than y/n at the override prompt is asked again")
    void unclearOverrideAnswerReprompts() throws Exception {
        // "sure" is not y/n, so the system should ask again instead of silently treating it as "no"
        runIntake("1001", imposter(), "sure", "y", "Checked student ID card in person");

        List<Submission> logs = db.getAllSubmissions();
        assertEquals(1, logs.size());
        assertEquals("ACCEPTED_WITH_OVERRIDE", logs.get(0).getStatus(),
                "operator typed 'sure' then 'y' but the exam was logged as " + logs.get(0).getStatus());
    }

    @Test
    @DisplayName("OSL-TC-007 Passed verification is logged as ACCEPTED with no reason")
    void passedVerificationLoggedAccepted() throws Exception {
        String out = runIntake("1001", match());

        List<Submission> logs = db.getAllSubmissions();
        assertEquals(1, logs.size());
        assertEquals("ACCEPTED", logs.get(0).getStatus());
        assertNull(logs.get(0).getOverrideReason());
        assertEquals(1.0, logs.get(0).getMatchScore(), 0.001);
        assertFalse(out.contains("Manual Override"), "override prompt should not show for a pass");
    }

    @Test
    @DisplayName("OSL-TC-008 Second accepted submission for the same student is flagged")
    void duplicateAcceptanceFlagged() throws Exception {
        runIntake("1001", match());
        runIntake("1001", match(), "n");   // "n" only matters if the system asks about an override

        List<Submission> logs = db.getAllSubmissions();
        assertEquals(2, logs.size());
        assertEquals("ACCEPTED", logs.get(0).getStatus());
        assertEquals("FLAGGED", logs.get(1).getStatus(),
                "student 1001 was already accepted, but the second exam was logged as " + logs.get(1).getStatus());
    }

    @Test
    @DisplayName("OSL-TC-009 View Session Logs lists every submission in order")
    void viewLogsListsAllInOrder() throws Exception {
        String ref = refImage.toAbsolutePath().toString();
        db.upsertStudent(new Student("1002", "Bob", "Smith", "bob.smith@university.edu", "CS101-B", ref));
        db.upsertStudent(new Student("1003", "Charlie", "Brown", "charlie.brown@university.edu", "CS101-A", ref));

        runIntake("1001", match());
        runIntake("1002", imposter(), "y", "Checked student ID card in person");
        runIntake("1003", imposter(), "n");

        String out = runViewLogs();
        assertTrue(out.contains("SESSION AUDIT LOGS"));
        int i1 = out.indexOf("Log #1");
        int i2 = out.indexOf("Log #2");
        int i3 = out.indexOf("Log #3");
        assertTrue(i1 >= 0 && i2 > i1 && i3 > i2, "logs should be shown in order:\n" + out);
        assertTrue(out.contains("Checked student ID card in person"), "override reason should be shown");
        assertTrue(out.contains("Student: 1001 | Status: ACCEPTED |"));
        assertTrue(out.contains("Student: 1002 | Status: ACCEPTED_WITH_OVERRIDE"));
        assertTrue(out.contains("Student: 1003 | Status: FLAGGED"));
        assertTrue(out.contains("Time: "));
    }

    @Test
    @DisplayName("OSL-TC-010 View Session Logs with no submissions shows a message")
    void viewLogsEmpty() throws Exception {
        String out = runViewLogs();
        assertTrue(out.contains("No submissions logged yet."));
    }

    @Test
    @DisplayName("OSL-TC-011 Log timestamps use one consistent format")
    void logTimestampsConsistent() throws Exception {
        for (int i = 0; i < 5; i++) {
            db.logSubmission("1001", "FLAGGED", 0.10, null, imposter());
        }
        for (Submission s : db.getAllSubmissions()) {
            assertTrue(s.getTimestamp().matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}"),
                    "timestamp should look like 2026-12-16T14:05:09 but was " + s.getTimestamp());
        }
    }
}
