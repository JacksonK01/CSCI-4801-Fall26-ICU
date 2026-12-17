import edu.icu.service.ZipService;

import edu.icu.data.DatabaseManager;
import edu.icu.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;


public class RosterIngestionModuleTest {

    private static final String HEADER = "student_id,first_name,last_name,email,section\n";
    private static final String FILLER = "1000,Test,Row,t@u.edu,A\n";
    private static final String BOB = "1002,Bob,Smith,bob@u.edu,CS101-B\n";

    @TempDir
    Path temp;
    private DatabaseManager db;
    private ZipService zips;

    @BeforeEach
    void setUp() {
        db = new DatabaseManager(temp.resolve("test.db").toString());
        zips = new ZipService(db, temp.resolve("storage").toString());
    }

    private String zip(String fileName, String content) throws IOException {
        Path path = temp.resolve("test.zip");
        try (OutputStream out = Files.newOutputStream(path);
             ZipOutputStream zos = new ZipOutputStream(out)) {
            zos.putNextEntry(new ZipEntry(fileName));
            zos.write(content.getBytes(StandardCharsets.UTF_8));
            zos.putNextEntry(new ZipEntry("photos/1002.jpg"));
            zos.write(1);
        }
        return path.toString();
    }

    private String roster(String rows) throws IOException {
        return zip("roster.csv", HEADER + rows);
    }

    private Student find(String id) {
        return db.findStudentsByIdentifier(id).get(0);
    }

    private int studentCount() throws Exception {
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + temp.resolve("test.db"));
             var rs = conn.createStatement().executeQuery("SELECT COUNT(*) FROM students")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void riTc001_validRosterIsImported() throws Exception {
        String path = roster(FILLER + BOB);
        assertDoesNotThrow(() -> zips.importRosterZip(path));
    }

    @Test
    void riTc002_sectionIsImported() throws Exception {
        zips.importRosterZip(roster(FILLER + BOB));
        assertEquals("CS101-B", find("1002").getSection());
    }

    @Test
    void riTc003_everyStudentIsImported() throws Exception {
        int count = zips.importRosterZip(roster("1001,Alice,Smith,a@u.edu,CS101-A\n" + BOB));
        assertEquals(2, count);
        assertEquals("1001", find("1001").getStudentId());
    }

    @Test
    void riTc004_quotedCommaStaysInOneField() throws Exception {
        zips.importRosterZip(roster(FILLER + "1004,Cara,\"Jones, Jr.\",cara@u.edu,CS101-C\n"));
        assertEquals("Jones, Jr.", find("1004").getLastName());
        assertEquals("cara@u.edu", find("1004").getEmail());
    }

    @Test
    void riTc005_incompleteRowIsReported() throws Exception {
        String path = roster(FILLER + "BADROW,Dan,Short\n" + BOB);
        Exception e = assertThrows(IOException.class, () -> zips.importRosterZip(path));
        assertTrue(e.getMessage().contains("BADROW"), "error should identify the row: " + e.getMessage());
    }

    @Test
    void riTc006_duplicateIdIsReported() throws Exception {
        String path = roster(FILLER + "DUPID,Finn,Hale,f@u.edu,A\nDUPID,Gina,Park,g@u.edu,B\n");
        Exception e = assertThrows(Exception.class, () -> zips.importRosterZip(path));
        assertTrue(e.getMessage().contains("DUPID"), "error should identify the ID: " + e.getMessage());
    }

    @Test
    void riTc007_referencePhotoIsLinked() throws Exception {
        zips.importRosterZip(roster(FILLER + BOB));
        assertTrue(find("1002").getRefImagePath().endsWith("1002.jpg"));
    }

    @Test
    void riTc008_reimportDoesNotDuplicate() throws Exception {
        String path = roster(FILLER + BOB);
        zips.importRosterZip(path);
        int before = studentCount();
        zips.importRosterZip(path);
        assertEquals(before, studentCount());
    }

    @Test
    void riTc009_missingFileShowsError() {
        String path = temp.resolve("does_not_exist.zip").toString();
        Exception e = assertThrows(IOException.class, () -> zips.importRosterZip(path));
        assertTrue(e.getMessage().contains("does_not_exist.zip"));
    }

    @Test
    void riTc010_zipWithoutRosterShowsError() throws Exception {
        String path = zip("notes.txt", "hello");
        Exception e = assertThrows(IOException.class, () -> zips.importRosterZip(path));
        assertTrue(e.getMessage().contains("roster.csv"), "wrong error: " + e.getMessage());
    }

}
