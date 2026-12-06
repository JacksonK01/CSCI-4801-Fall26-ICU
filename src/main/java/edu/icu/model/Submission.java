package edu.icu.model;

public class Submission {
    private final int id;
    private final String studentId;
    private final String status;
    private final double matchScore;
    private final String overrideReason;
    private final String liveImagePath;
    private final String timestamp;

    public Submission(int id, String studentId, String status, double matchScore,
                      String overrideReason, String liveImagePath, String timestamp) {
        this.id = id;
        this.studentId = studentId;
        this.status = status;
        this.matchScore = matchScore;
        this.overrideReason = overrideReason;
        this.liveImagePath = liveImagePath;
        this.timestamp = timestamp;
    }

    public int getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getStatus() { return status; }
    public double getMatchScore() { return matchScore; }
    public String getOverrideReason() { return overrideReason; }
    public String getLiveImagePath() { return liveImagePath; }
    public String getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return String.format("Log #%d | Student: %s | Status: %s | Score: %.2f | Reason: %s | Time: %s",
                id, studentId, status, matchScore,
                (overrideReason == null || overrideReason.isEmpty() ? "N/A" : overrideReason),
                timestamp);
    }
}
