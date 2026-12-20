package model;

import java.io.Serializable;
import exceptions.HospitalException;
import validation.Validator;

public class User implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private String username;
    private String password;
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
        password = other.password;
        role = other.role;
        doctorId = other.doctorId;
        active = other.active;
    }

    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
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
        this.password = password;
    }

    public boolean checkPassword(String password) {
        return password != null && password.equals(this.password);
    }
}
