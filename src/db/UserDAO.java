package db;

import ds.SinglyLinkedList;
import model.Role;
import model.User;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Database operations for application users. */
public class UserDAO {
    private static final int PASSWORD_ITERATIONS = 120_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final class PasswordCredential {
        final String salt;
        final String hash;

        PasswordCredential(String salt, String hash) {
            this.salt = salt;
            this.hash = hash;
        }
    }

    public void ensureDefaultAdmin() throws SQLException {
        try {
            PasswordCredential credential = createCredential("admin123");
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT IGNORE INTO users(username,password,password_hash,password_salt,"
                                 + "force_password_change,role) VALUES (?,?,?,?,?,?)")) {
                ps.setString(1, "admin");
                ps.setString(2, "");
                ps.setString(3, credential.hash);
                ps.setString(4, credential.salt);
                ps.setBoolean(5, true);
                ps.setString(6, Role.ADMIN.name());
                ps.executeUpdate();
            }
        } catch (GeneralSecurityException ex) {
            throw new SQLException("The default account password could not be secured.", ex);
        }
    }

    public User login(String username, String password) throws SQLException {
        String normalizedUsername = username == null ? "" : username.trim();
        if (normalizedUsername.isEmpty() || password == null) return null;

        int id;
        Role role;
        String legacyPassword;
        String passwordHash;
        String passwordSalt;
        boolean forcePasswordChange;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id,username,role,password,password_hash,password_salt,force_password_change "
                             + "FROM users WHERE username=?")) {
            ps.setString(1, normalizedUsername);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                id = rs.getInt("id");
                role = Role.valueOf(rs.getString("role"));
                legacyPassword = rs.getString("password");
                passwordHash = rs.getString("password_hash");
                passwordSalt = rs.getString("password_salt");
                forcePasswordChange = rs.getBoolean("force_password_change");
            }

            boolean valid;
            if (passwordHash != null && passwordSalt != null) {
                valid = verifyPassword(password, passwordSalt, passwordHash);
            } else {
                valid = legacyPassword != null && MessageDigest.isEqual(
                        legacyPassword.getBytes(StandardCharsets.UTF_8),
                        password.getBytes(StandardCharsets.UTF_8));
            }
            if (!valid) return null;

            if (passwordHash == null || passwordSalt == null) {
                PasswordCredential credential = createCredential(password);
                forcePasswordChange = forcePasswordChange
                        || ("admin".equalsIgnoreCase(normalizedUsername) && "admin123".equals(password));
                try (PreparedStatement upgrade = c.prepareStatement(
                        "UPDATE users SET password='',password_hash=?,password_salt=?,"
                                + "force_password_change=? WHERE id=?")) {
                    upgrade.setString(1, credential.hash);
                    upgrade.setString(2, credential.salt);
                    upgrade.setBoolean(3, forcePasswordChange);
                    upgrade.setInt(4, id);
                    if (upgrade.executeUpdate() != 1) {
                        throw new SQLException("The account could not be upgraded to secure password storage.");
                    }
                }
            }
        } catch (GeneralSecurityException ex) {
            throw new SQLException("The password could not be verified securely.", ex);
        }
        return new User(id, normalizedUsername, role, forcePasswordChange);
    }

    public void changePassword(int userId, String newPassword) throws SQLException {
        validatePassword(newPassword);
        try {
            PasswordCredential credential = createCredential(newPassword);
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "UPDATE users SET password='',password_hash=?,password_salt=?,"
                                 + "force_password_change=FALSE WHERE id=?")) {
                ps.setString(1, credential.hash);
                ps.setString(2, credential.salt);
                ps.setInt(3, userId);
                if (ps.executeUpdate() != 1) throw new SQLException("The user account no longer exists.");
            }
        } catch (GeneralSecurityException ex) {
            throw new SQLException("The new password could not be secured.", ex);
        }
    }

    public void createUser(String username, String password, Role role) throws SQLException {
        if (username == null || username.trim().isEmpty()) {
            throw new SQLException("Username is required.");
        }
        if (role == null) throw new SQLException("A user role is required.");
        validatePassword(password);
        try {
            PasswordCredential credential = createCredential(password);
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO users(username,password,password_hash,password_salt,"
                                 + "force_password_change,role) VALUES (?,?,?,?,?,?)")) {
                ps.setString(1, username.trim());
                ps.setString(2, "");
                ps.setString(3, credential.hash);
                ps.setString(4, credential.salt);
                ps.setBoolean(5, false);
                ps.setString(6, role.name());
                ps.executeUpdate();
            }
        } catch (GeneralSecurityException ex) {
            throw new SQLException("The password could not be secured.", ex);
        }
    }

    public void registerUser(String username, String password) throws SQLException {
        String normalizedUsername = username == null ? "" : username.trim();
        if (normalizedUsername.isEmpty()) {
            throw new SQLException("Username is required.");
        }
        if (normalizedUsername.length() > 100) {
            throw new SQLException("Username must be 100 characters or fewer.");
        }
        createUser(normalizedUsername, password, Role.VIEWER);
    }

    public void createUser(User actor, String username, String password, Role role) throws SQLException {
        requireAdministrator(actor);
        createUser(username, password, role);
    }

    public SinglyLinkedList<User> listUsers() throws SQLException {
        SinglyLinkedList<User> users = new SinglyLinkedList<>();
        try (Connection c = DBConnection.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(
                     "SELECT id,username,role,force_password_change FROM users ORDER BY username")) {
            while (rs.next()) {
                users.add(new User(rs.getInt("id"), rs.getString("username"),
                        Role.valueOf(rs.getString("role")), rs.getBoolean("force_password_change")));
            }
        }
        return users;
    }

    public SinglyLinkedList<User> listUsers(User actor) throws SQLException {
        requireAdministrator(actor);
        return listUsers();
    }

    public void deleteUser(int id) throws SQLException {
        updateAdministratorSafely(id, null, true);
    }

    public void updateRole(int id, Role role) throws SQLException {
        if (role == null) throw new SQLException("A user role is required.");
        updateAdministratorSafely(id, role, false);
    }

    public void updateRole(User actor, int id, Role role) throws SQLException {
        requireAdministrator(actor);
        updateRole(id, role);
    }

    public void deleteUser(User actor, int id) throws SQLException {
        requireAdministrator(actor);
        deleteUser(id);
    }

    private void requireAdministrator(User actor) throws SQLException {
        if (actor == null || !actor.canManageUsers()) {
            throw new SQLException("Administrator permission is required for user management.");
        }
    }

    private void updateAdministratorSafely(int id, Role newRole, boolean delete) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                String currentRole = null;
                try (PreparedStatement find = c.prepareStatement(
                        "SELECT role FROM users WHERE id=? FOR UPDATE")) {
                    find.setInt(1, id);
                    try (ResultSet rs = find.executeQuery()) {
                        if (rs.next()) currentRole = rs.getString(1);
                    }
                }
                if (currentRole == null) throw new SQLException("The selected user no longer exists.");

                if (Role.ADMIN.name().equals(currentRole)
                        && (delete || newRole != Role.ADMIN)
                        && countLockedAdministrators(c) <= 1) {
                    throw new SQLException("The last administrator cannot be deleted or demoted.");
                }
                String sql = delete ? "DELETE FROM users WHERE id=?" : "UPDATE users SET role=? WHERE id=?";
                try (PreparedStatement update = c.prepareStatement(sql)) {
                    if (delete) update.setInt(1, id);
                    else {
                        update.setString(1, newRole.name());
                        update.setInt(2, id);
                    }
                    if (update.executeUpdate() != 1) throw new SQLException("The user could not be updated.");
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

    private int countLockedAdministrators(Connection c) throws SQLException {
        int count = 0;
        try (PreparedStatement select = c.prepareStatement(
                "SELECT id FROM users WHERE role=? FOR UPDATE")) {
            select.setString(1, Role.ADMIN.name());
            try (ResultSet rs = select.executeQuery()) {
                while (rs.next()) count++;
            }
        }
        return count;
    }

    private void validatePassword(String password) throws SQLException {
        if (password == null || password.length() < 8) {
            throw new SQLException("Passwords must contain at least 8 characters.");
        }
    }

    private PasswordCredential createCredential(String password) throws GeneralSecurityException {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = derive(password, salt);
        return new PasswordCredential(Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(hash));
    }

    private boolean verifyPassword(String password, String encodedSalt, String encodedHash)
            throws GeneralSecurityException {
        try {
            byte[] salt = Base64.getDecoder().decode(encodedSalt);
            byte[] expected = Base64.getDecoder().decode(encodedHash);
            return MessageDigest.isEqual(expected, derive(password, salt));
        } catch (IllegalArgumentException ex) {
            throw new GeneralSecurityException("Stored password data is invalid.", ex);
        }
    }

    private byte[] derive(String password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PASSWORD_ITERATIONS, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
