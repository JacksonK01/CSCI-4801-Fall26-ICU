package edu.icu.model;

public class Student {
    private final String studentId;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String section;
    private final String refImagePath;

    public Student(String studentId, String firstName, String lastName, String email, String section, String refImagePath) {
        this.studentId = studentId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.section = section;
        this.refImagePath = refImagePath;
    }

    public String getStudentId() { return studentId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getSection() { return section; }
    public String getRefImagePath() { return refImagePath; }

    @Override
    public String toString() {
        return String.format("[%s] %s %s | Email: %s | Section: %s",
                studentId, firstName, lastName, email, section);
    }
}
