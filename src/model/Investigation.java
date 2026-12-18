package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Investigation {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final int id;
    private final int alertId;
    private final String note;
    private final String status;
    private final String time;
    private final String analyst;

    // Create a new entry with the current time.
    public Investigation(int alertId, String note, String status) {
        this(0, alertId, note, status, LocalDateTime.now().format(FMT), "");
    }

    public Investigation(int alertId, String note, String status, String analyst) {
        this(0, alertId, note, status, LocalDateTime.now().format(FMT), analyst);
    }

    // Create an entry loaded from the database.
    public Investigation(int id, int alertId, String note, String status, String time) {
        this(id, alertId, note, status, time, "");
    }

    public Investigation(int id, int alertId, String note, String status, String time, String analyst) {
        this.id = id;
        this.alertId = alertId;
        this.note = note;
        this.status = status;
        this.time = time;
        this.analyst = analyst == null ? "" : analyst;
    }

    public int getId() { return id; }
    public int getAlertId() { return alertId; }
    public String getNote() { return note; }
    public String getStatus() { return status; }
    public String getTime() { return time; }
    public String getAnalyst() { return analyst; }

    @Override
    public String toString() {
        return "[" + time + "] Alert#" + alertId + " | " + status + " | " + note
                + (analyst.isEmpty() ? "" : " | Analyst: " + analyst);
    }
}