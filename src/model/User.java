package model;

// Only these details are needed after login or in the employee list.
public class User {
    private final long id;
    private final String username;
    private final Role role;

    public User(long id, String username, Role role) {
        this.id = id;
        this.username = username;
        this.role = role;
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }
}
