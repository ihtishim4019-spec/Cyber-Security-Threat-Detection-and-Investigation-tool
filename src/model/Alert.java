package model;

public class Alert implements Comparable<Alert> {
    private final int id;
    private final String description;
    private final Severity severity;
    private final String sourceIp;
    private AlertStatus status = AlertStatus.OPEN;
    private boolean persisted;

    public Alert(int id, String description, Severity severity, String sourceIp) {
        this.id = id;
        this.description = description;
        this.severity = severity;
        this.sourceIp = sourceIp;
    }

    public int getId() { return id; }
    public String getDescription() { return description; }
    public Severity getSeverity() { return severity; }
    public String getSourceIp() { return sourceIp; }
    public String getStatus() { return status.name(); }
    public AlertStatus getAlertStatus() { return status; }
    public void setStatus(String status) { this.status = AlertStatus.valueOf(status); }
    public void setStatus(AlertStatus status) {
        if (status == null) throw new IllegalArgumentException("Alert status is required.");
        this.status = status;
    }
    public boolean isPersisted() { return persisted; }
    public void markPersisted() { persisted = true; }

    // Highest severity has highest priority; older alerts break equal-priority ties.
    @Override
    public int compareTo(Alert other) {
        if (this.severity.getLevel() != other.severity.getLevel()) {
            return this.severity.getLevel() - other.severity.getLevel();
        }
        return other.id - this.id;
    }

    @Override
    public String toString() {
        return "Alert#" + id + " [" + severity + "] " + description + " | IP: " + sourceIp + " | " + status;
    }
}