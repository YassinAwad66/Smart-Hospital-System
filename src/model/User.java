package model;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;
import exceptions.HospitalException;
import validation.Validator;

public class User implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private String username;
    private String passwordHash;
    private String salt;
    private Role role;
    private String doctorId;
    private boolean active;

    public User(String id, String username, String password, Role role,
                String doctorId, boolean active) {
        if (id == null || id.isBlank()) throw new HospitalException("User ID is required.");
        this.id = id.trim();
        setUsername(username);
        setRole(role);
        setDoctorId(doctorId);
        setPassword(password);
        this.active = active;
    }

    public User(User other) {
        id = other.id;
        username = other.username;
        passwordHash = other.passwordHash;
        salt = other.salt;
        role = other.role;
        doctorId = other.doctorId;
        active = other.active;
    }

    public String getId() { return id; }
    public String getUsername() { return username; }
    public Role getRole() { return role; }
    public String getDoctorId() { return doctorId; }
    public boolean isActive() { return active; }

    public void setUsername(String username) {
        if (username == null || username.isBlank()) throw new HospitalException("Username is required.");
        this.username = username.trim();
    }

    public void setRole(Role role) {
        if (role == null) throw new HospitalException("Role is required.");
        this.role = role;
        if (role != Role.DOCTOR) doctorId = null;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = role == Role.DOCTOR && doctorId != null ? doctorId.trim() : null;
    }

    public void setActive(boolean active) { this.active = active; }

    public void setPassword(String password) {
        String error = Validator.password(password);
        if (error != null) throw new HospitalException(error);
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        salt = HexFormat.of().formatHex(bytes);
        passwordHash = hash(password, salt);
    }

    public boolean checkPassword(String password) {
        if (password == null) return false;
        return MessageDigest.isEqual(passwordHash.getBytes(StandardCharsets.UTF_8),
                hash(password, salt).getBytes(StandardCharsets.UTF_8));
    }

    private static String hash(String password, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest((salt + password).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new HospitalException("Cannot hash password.", e);
        }
    }
}
