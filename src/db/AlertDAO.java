package db;

import ds.SinglyLinkedList;
import model.*;
import java.sql.*;

/** Database operations for alerts and investigation records. */
public class AlertDAO {
    public void saveAlert(Alert alert) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO alerts(id,description,severity,source_ip,status) VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE description=VALUES(description),severity=VALUES(severity),source_ip=VALUES(source_ip),status=VALUES(status)")) {
            bindAlert(ps, alert, alert.getStatus());
            ps.executeUpdate();
            alert.markPersisted();
        }
    }

    private void bindAlert(PreparedStatement ps, Alert alert, String status) throws SQLException {
        ps.setInt(1, alert.getId());
        ps.setString(2, alert.getDescription());
        ps.setString(3, alert.getSeverity().name());
        ps.setString(4, alert.getSourceIp());
        ps.setString(5, status);
    }

    public void saveAll(SinglyLinkedList<Alert> alerts) throws SQLException {
        for (Alert a : alerts) saveAlert(a);
    }
    public SinglyLinkedList<Alert> loadAll() throws SQLException {
        SinglyLinkedList<Alert> alerts = new SinglyLinkedList<>();
        try (Connection c = DBConnection.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT id,description,severity,source_ip,status FROM alerts")) {
            while (rs.next()) {
                Alert a = new Alert(rs.getInt("id"), rs.getString("description"), Severity.valueOf(rs.getString("severity")), rs.getString("source_ip"));
                a.setStatus(rs.getString("status")); alerts.add(a);
                a.markPersisted();
            }
        }
        return alerts;
    }
    public void updateStatus(int id, String status) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE alerts SET status=? WHERE id=?")) {
            ps.setString(1, status); ps.setInt(2, id); ps.executeUpdate();
        }
    }
    public void deleteAll() throws SQLException {
        try (Connection c = DBConnection.getConnection(); Statement s = c.createStatement()) { s.executeUpdate("DELETE FROM alerts"); }
    }
    public void saveInvestigation(Investigation investigation) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO investigations(alert_id,note,status,created_at,analyst) VALUES (?,?,?,?,?)")) {
            bindInvestigation(ps, investigation);
            ps.executeUpdate();
        }
    }

    public Investigation persistInvestigationAction(Alert alert, String note, String status, String analyst)
            throws SQLException {
        Investigation investigation = new Investigation(alert.getId(), note, status, analyst);
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement alertStatement = c.prepareStatement(
                        "INSERT INTO alerts(id,description,severity,source_ip,status) VALUES (?,?,?,?,?) "
                                + "ON DUPLICATE KEY UPDATE description=VALUES(description),severity=VALUES(severity),"
                                + "source_ip=VALUES(source_ip),status=VALUES(status)")) {
                    bindAlert(alertStatement, alert, status);
                    alertStatement.executeUpdate();
                }
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO investigations(alert_id,note,status,created_at,analyst) VALUES (?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    bindInvestigation(ps, investigation);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("The investigation record ID was not returned.");
                        id = keys.getInt(1);
                    }
                }
                c.commit();
                alert.markPersisted();
                return new Investigation(id, investigation.getAlertId(), investigation.getNote(),
                        investigation.getStatus(), investigation.getTime(), investigation.getAnalyst());
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public Investigation persistInvestigationAction(User actor, Alert alert, String note, String status)
            throws SQLException {
        requireInvestigator(actor);
        return persistInvestigationAction(alert, note, status, actor.getUsername());
    }

    private void bindInvestigation(PreparedStatement ps, Investigation investigation) throws SQLException {
        ps.setInt(1, investigation.getAlertId());
        ps.setString(2, investigation.getNote());
        ps.setString(3, investigation.getStatus());
        ps.setString(4, investigation.getTime());
        ps.setString(5, investigation.getAnalyst());
    }

    public void undoInvestigationAction(int alertId, int investigationId, String previousStatus) throws SQLException {
        if (investigationId <= 0) {
            throw new SQLException("This investigation action has no persisted record to undo.");
        }
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement delete = c.prepareStatement(
                        "DELETE FROM investigations WHERE id=? AND alert_id=?")) {
                    delete.setInt(1, investigationId);
                    delete.setInt(2, alertId);
                    if (delete.executeUpdate() != 1) {
                        throw new SQLException("The investigation record was not found; no changes were made.");
                    }
                }
                try (PreparedStatement update = c.prepareStatement("UPDATE alerts SET status=? WHERE id=?")) {
                    update.setString(1, previousStatus);
                    update.setInt(2, alertId);
                    if (update.executeUpdate() != 1) {
                        throw new SQLException("The alert was not found; the undo was cancelled.");
                    }
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public void undoInvestigationAction(User actor, int alertId, int investigationId, String previousStatus)
            throws SQLException {
        requireInvestigator(actor);
        undoInvestigationAction(alertId, investigationId, previousStatus);
    }

    private void requireInvestigator(User actor) throws SQLException {
        if (actor == null || !actor.canInvestigate()) {
            throw new SQLException("Analyst or administrator permission is required for investigations.");
        }
    }

    public SinglyLinkedList<Investigation> loadInvestigations() throws SQLException {
        SinglyLinkedList<Investigation> result = new SinglyLinkedList<>();
        try (Connection c = DBConnection.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT id,alert_id,note,status,created_at,analyst FROM investigations ORDER BY id")) {
            while (rs.next()) result.add(new Investigation(rs.getInt("id"), rs.getInt("alert_id"), rs.getString("note"),
                    rs.getString("status"), rs.getString("created_at"), rs.getString("analyst")));
        }
        return result;
    }
    public SinglyLinkedList<Investigation> loadAllInvestigations() throws SQLException { return loadInvestigations(); }
}
