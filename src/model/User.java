package model;

public class User {
    private final int id;
    private final String username;
    private final Role role;
    private final boolean forcePasswordChange;

    public User(int id, String username, Role role) {
        this(id, username, role, false);
    }

    public User(int id, String username, Role role, boolean forcePasswordChange) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.forcePasswordChange = forcePasswordChange;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public Role getRole() { return role; }
    public boolean mustChangePassword() { return forcePasswordChange; }

    public boolean canInvestigate() { return role == Role.ADMIN || role == Role.ANALYST; }
    public boolean canManageUsers() { return role == Role.ADMIN; }

    @Override
    public String toString() { return username + " (" + role + ")"; }
}