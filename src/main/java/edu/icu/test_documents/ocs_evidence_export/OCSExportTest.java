//
//package edu.icu.test_documents.ocs_evidence_export;
//
//import edu.icu.data.DatabaseManager;
//import edu.icu.service.ZipService;
//import org.junit.jupiter.api.*;
//import org.junit.jupiter.api.io.TempDir;
//
//import java.io.IOException;
//import java.nio.charset.StandardCharsets;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.util.ArrayList;
//import java.util.Collections;
//import java.util.List;
//import java.util.Locale;
//import java.util.stream.Collectors;
//import java.util.stream.Stream;
//import java.util.zip.ZipEntry;
//import java.util.zip.ZipFile;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//class OCSExportTest {
//    @TempDir
//    Path tempDir;
//
//    private DatabaseManager db;
//    private ZipService zipService;
//    private Path outDir;
//
//    @BeforeEach
//    void setUp() {
//        db = new DatabaseManager(tempDir.resolve("test.db").toString());
//        zipService = new ZipService(db, tempDir.resolve("storage").toString());
//        outDir = tempDir.resolve("out");
//    }
//
//    private List<String> readReportLines(String zipPath) throws IOException {
//        try (ZipFile zf = new ZipFile(zipPath)) {
//            ZipEntry entry = zf.getEntry("ocs_flagged_report.csv");
//            assertNotNull(entry, "ocs_flagged_report.csv must exist in the zip");
//            String csv = new String(zf.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
//            List<String> lines = new ArrayList<>(List.of(csv.split("\r?\n")));
//            lines.removeIf(String::isEmpty);
//            return lines;
//        }
//    }
//
//    //test cases
//    @Test
//    @DisplayName("Test pass: No flagged submissions produces a zip with just the CSV header")
//    void noFlaggedSubmissions_producesHeaderOnly() throws IOException {
//        db.logSubmission("S001", "ACCEPTED", 0.99, null, "live1.png");
//
//        List<String> lines = readReportLines(zipService.exportOcsPackage(outDir.toString()));
//
//        assertEquals(1, lines.size());
//        assertEquals("log_id,student_id,status,match_score,override_reason,timestamp", lines.get(0));
//    }
//
//    @Test
//    @DisplayName("Test pass: Single flagged submission is exported and other statuses are excluded")
//    void singleFlagged_isExported_otherStatusesExcluded() throws IOException {
//        db.logSubmission("S001", "ACCEPTED", 0.99, null, "live1.png");
//        db.logSubmission("S002", "FLAGGED", 0.41, null, "live2.png");
//
//        List<String> lines = readReportLines(zipService.exportOcsPackage(outDir.toString()));
//
//        assertEquals(2, lines.size(), "header + 1 data row");
//        assertTrue(lines.get(1).startsWith("2,S002,FLAGGED,"));
//    }
//
//    @Test
//    @DisplayName("Bug: First submission is silently dropped when there is more than one")
//    void multipleFlagged_allRowsExported() throws IOException {
//        db.logSubmission("S001", "FLAGGED", 0.91, null, "live1.png");
//        db.logSubmission("S002", "FLAGGED", 0.87, null, "live2.png");
//        db.logSubmission("S003", "ACCEPTED_WITH_OVERRIDE", 0.55, "Instructor review", "live3.png");
//
//        List<String> lines = readReportLines(zipService.exportOcsPackage(outDir.toString()));
//
//        assertEquals(4, lines.size(), "header + 3 data rows expected, but the first record is skipped");
//        assertTrue(lines.stream().anyMatch(l -> l.startsWith("1,S001")),
//                "Submission with id 1 (the first returned by the DB) is missing from the report");
//    }
//
//    @Test
//    @DisplayName("Bug: Override_reason column is hard-coded empty")
//    void overriddenSubmission_includesOverrideReason() throws IOException {
//        db.logSubmission("S007", "ACCEPTED_WITH_OVERRIDE", 0.40, "Verified by professor", "live7.png");
//
//        List<String> lines = readReportLines(zipService.exportOcsPackage(outDir.toString()));
//
//        assertTrue(lines.get(1).contains("Verified by professor"),
//                "override_reason is always blank in the row: " + lines.get(1));
//    }
//
//    @Test
//    @DisplayName("Bug: %.2f uses the default Locale, producing '0,85' and breaking the CSV")
//    void matchScore_isLocaleIndependent() throws IOException {
//        Locale original = Locale.getDefault();
//        try {
//            Locale.setDefault(Locale.GERMANY);
//            db.logSubmission("S001", "FLAGGED", 0.85, null, "live1.png");
//
//            List<String> lines = readReportLines(zipService.exportOcsPackage(outDir.toString()));
//
//            assertTrue(lines.get(1).contains("0.85"), "Expected '0.85' but row was: " + lines.get(1));
//            assertEquals(6, lines.get(1).split(",", -1).length,
//                    "A comma decimal separator adds an extra column to the row");
//        } finally {
//            Locale.setDefault(original);
//        }
//    }
//
//    @Test
//    @DisplayName("Bug: Values containing commas/quotes are not escaped")
//    void valuesWithSpecialCharacters_areEscaped() throws IOException {
//        db.logSubmission("Doe, \"Jane\"", "FLAGGED", 0.91, null, "live1.png");
//
//        List<String> lines = readReportLines(zipService.exportOcsPackage(outDir.toString()));
//
//        assertTrue(lines.get(1).contains("\"Doe, \"\"Jane\"\"\""),
//                "student_id with a comma and quotes must be quoted and have quotes doubled: " + lines.get(1));
//    }
//
//    @Test
//    @DisplayName("Bug: Image files are never added to the package")
//    void zipIncludesLiveImageEvidence() throws IOException {
//        Path img1 = tempDir.resolve("live1.png");
//        Path img2 = tempDir.resolve("live2.png");
//        Files.write(img1, new byte[]{1, 2, 3});
//        Files.write(img2, new byte[]{4, 5, 6});
//        db.logSubmission("S001", "FLAGGED", 0.91, null, img1.toString());
//        db.logSubmission("S002", "FLAGGED", 0.87, null, img2.toString());
//
//        String zipPath = zipService.exportOcsPackage(outDir.toString());
//
//        try (ZipFile zf = new ZipFile(zipPath)) {
//            List<String> names = new ArrayList<>();
//            Collections.list(zf.entries()).forEach(e -> names.add(e.getName()));
//
//            assertTrue(names.stream().anyMatch(n -> n.contains("live1.png")),
//                    "live1.png not in the zip. Entries: " + names);
//            assertTrue(names.stream().anyMatch(n -> n.contains("live2.png")),
//                    "live2.png not in the zip. Entries: " + names);
//        }
//    }
//
//    @Test
//    @DisplayName("Bug: Two exports in the same second overwrite each other")
//    void twoQuickExports_doNotOverwriteEachOther() throws IOException {
//        db.logSubmission("S001", "FLAGGED", 0.91, null, "live1.png");
//
//        String first = zipService.exportOcsPackage(outDir.toString());
//        String second = zipService.exportOcsPackage(outDir.toString());
//
//        assertNotEquals(first, second, "Both exports were written to the same path, so the first was overwritten");
//        try (Stream<Path> files = Files.list(outDir)) {
//            List<String> zips = files.map(p -> p.getFileName().toString())
//                    .filter(n -> n.endsWith(".zip"))
//                    .collect(Collectors.toList());
//            assertEquals(2, zips.size(), "Expected two separate zip files but found: " + zips);
//        }
//    }
//
//    @Test
//    @DisplayName("Bug: Blank string should be rejected instead of writing into the working directory")
//    void blankOutputDir_isRejected() throws IOException {
//        // Spec-dependent. Today a blank path resolves to the current working directory.
//        String[] created = new String[1];
//        try {
//            assertThrows(IllegalArgumentException.class,
//                    () -> created[0] = zipService.exportOcsPackage("   "));
//        } finally {
//            // clean up if the export wrongly wrote a zip into the working directory
//            if (created[0] != null) {
//                Files.deleteIfExists(Path.of(created[0]));
//            }
//        }
//    }
//
//    @Test
//    @DisplayName("[GUARD] a missing evidence file must not make the export fail")
//    void missingEvidenceFile_doesNotCrashExport() {
//        // Passes today because evidence is never read. Once evidence files are added to the zip,
//        // this guards against a FileNotFound/NoSuchFile exception taking down the whole export.
//        db.logSubmission("S001", "FLAGGED", 0.91, null, tempDir.resolve("does_not_exist.png").toString());
//
//        assertDoesNotThrow(() -> zipService.exportOcsPackage(outDir.toString()));
//    }
//
//}