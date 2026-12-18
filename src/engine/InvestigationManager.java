package engine;

import ds.*;
import model.*;

public class InvestigationManager {
    public static final class UndoInfo {
        private final int alertId;
        private final int investigationId;
        private final String previousStatus;

        private UndoInfo(int alertId, int investigationId, String previousStatus) {
            this.alertId = alertId;
            this.investigationId = investigationId;
            this.previousStatus = previousStatus;
        }

        public int getAlertId() { return alertId; }
        public int getInvestigationId() { return investigationId; }
        public String getPreviousStatus() { return previousStatus; }
    }

    private static class Action {
        final Alert alert;
        final String oldStatus;
        final Investigation investigation;
        Action(Alert alert, String oldStatus, Investigation investigation) {
            this.alert = alert;
            this.oldStatus = oldStatus;
            this.investigation = investigation;
        }
    }

    private final DoublyLinkedList<Investigation> history = new DoublyLinkedList<>();
    private final Stack<Action> undoStack = new Stack<>();

    public void addNote(Alert alert, String note) {
        recordAction(alert, new Investigation(alert.getId(), note, alert.getStatus()));
    }

    public void updateStatus(Alert alert, String newStatus) {
        String oldStatus = alert.getStatus();
        recordAction(alert, new Investigation(alert.getId(),
                "Status: " + oldStatus + " -> " + newStatus, newStatus));
    }

    public void recordAction(Alert alert, Investigation investigation) {
        if (alert == null || investigation == null) {
            throw new IllegalArgumentException("Alert and investigation are required.");
        }
        if (alert.getId() != investigation.getAlertId()) {
            throw new IllegalArgumentException("Investigation belongs to a different alert.");
        }
        undoStack.push(new Action(alert, alert.getStatus(), investigation));
        alert.setStatus(investigation.getStatus());
        history.addLast(investigation);
    }

    public UndoInfo getUndoInfo() {
        if (undoStack.isEmpty()) return null;
        Action action = undoStack.peek();
        return new UndoInfo(action.alert.getId(), action.investigation.getId(), action.oldStatus);
    }

    // Undo the last investigation action.
    public boolean undo() {
        if (undoStack.isEmpty()) return false;
        Action a = undoStack.pop();
        history.removeLast();
        a.alert.setStatus(a.oldStatus);
        return true;
    }

    public void clear() {
        history.clear();
        undoStack.clear();
    }

    // Summarize events associated with an IP address.
    public String investigateIp(String ip, SinglyLinkedList<NetworkEvent> events) {
        int total = 0, failed = 0, scans = 0;
        long bytes = 0;
        for (NetworkEvent e : events) {
            if (!e.getSourceIp().equals(ip)) continue;
            total++;
            bytes += e.getBytes();
            if (e.getType() == EventType.LOGIN_FAILED) failed++;
            else if (e.getType() == EventType.PORT_SCAN) scans++;
        }
        return "IP: " + ip + "\nTotal events: " + total + "\nFailed logins: " + failed
                + "\nPort scans: " + scans + "\nTotal bytes: " + bytes;
    }

    public void printHistory() {
        for (Investigation i : history) System.out.println(i);
    }

    public DoublyLinkedList<Investigation> getHistory() { return history; }
}