import edu.icu.data.DatabaseManager;

import edu.icu.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;


public class StudentLookupandDisambiguationTest {
    @TempDir
    Path temp;
    private DatabaseManager db;

    @BeforeEach
    void setUp() {
        db = new DatabaseManager(temp.resolve("test.db").toString());
        add("1001", "Alice", "Smith", "alice.smith@u.edu");
        add("1002", "Bob", "Smith", "bob.smith@u.edu");
        add("1003", "Alice", "Johnson", "alice.j@u.edu");
        add("2001", "\u00C9mile", "Durand", "emile@u.edu");
    }

    private void add(String id, String first, String last, String email) {
        db.upsertStudent(new Student(id, first, last, email, "CS101-A", ""));
    }

    /** IDs of every student the lookup returns, sorted. */
    private List<String> ids(String query) {
        return db.findStudentsByIdentifier(query).stream().map(Student::getStudentId).sorted().toList();
    }

    @Test
    void sldTc001_lookupById() {
        assertEquals(List.of("1002"), ids("1002"));
    }

    @Test
    void sldTc002_lookupByEmail() {
        assertEquals(List.of("1002"), ids("bob.smith@u.edu"));
    }

    @Test
    void sldTc003_lookupByFirstName() {
        assertEquals(List.of("1002"), ids("Bob"));
    }

    @Test
    void sldTc004_emailIgnoresCase() {
        assertEquals(List.of("1002"), ids("BOB.SMITH@U.EDU"));
    }

    @Test
    void sldTc005_sharedNameListsAllMatches() {
        assertEquals(List.of("1001", "1002"), ids("Smith"));
        assertEquals(List.of("1001", "1003"), ids("Alice"));
    }

    @Test
    void sldTc006_unknownIdMatchesNobody() {
        assertEquals(List.of(), ids("9999"));
    }

    @Test
    void sldTc007_emptyInputMatchesNobody() {
        assertEquals(List.of(), ids(""));
    }

    @Test
    void sldTc008_lookupByFullName() {
        assertEquals(List.of("1002"), ids("Bob Smith"));
    }

    @Test
    void sldTc009_lastNameIgnoresCase() {
        assertEquals(List.of("1001", "1002"), ids("smith"));
    }

    @Test
    void sldTc010_accentedNameIgnoresCase() {
        assertEquals(List.of("2001"), ids("\u00E9mile"));
    }
}
