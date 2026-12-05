package model;

public class User {
    private final String username;
    private final Role role;
    private final byte[] passwordHash;
    private final byte[] salt;
    private final int iterations;

    public User(String username, Role role, byte[] passwordHash, byte[] salt, int iterations) {
        this.username = username;
        this.role = role;
        this.passwordHash = passwordHash.clone();
        this.salt = salt.clone();
        this.iterations = iterations;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

    public byte[] getPasswordHash() {
        return passwordHash.clone();
    }

    public byte[] getSalt() {
        return salt.clone();
    }

    public int getIterations() {
        return iterations;
    }
}
