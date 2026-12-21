package model;

import java.io.Serializable;
import java.security.*;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import exceptions.HospitalException;
import validation.Validator;

public class User implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;
    private static final String PREFIX = "pbkdf2$";
    private static final int ITERATIONS = 600000;

    private final String id;
    private String username, passwordHash, doctorId;
    private Role role;
    private boolean active;

    public User(String id, String username, String password,
                Role role, String doctorId, boolean active) {
        this(id, username, role, doctorId, active);
        setPassword(password);
    }

    private User(String id, String username, Role role,
                 String doctorId, boolean active) {
        String error = Validator.required(id, "User ID");
        if (error != null) throw new HospitalException(error);

        this.id = id.trim();
        setUsername(username);
        setRole(role);
        setDoctorId(doctorId);
        this.active = active;
    }

    public User(User other) {
        this(other.id, other.username, other.role,
             other.doctorId, other.active);
        this.passwordHash = other.passwordHash;
    }

    @Override
    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public String getDoctorId() { return doctorId; }
    public boolean isActive() { return active; }

    public void setUsername(String username) {
        String error = Validator.required(username, "Username");
        if (error != null) throw new HospitalException(error);
        this.username = username.trim();
    }

    public void setRole(Role role) {
        if (role == null) throw new HospitalException("Role is required.");
        this.role = role;
        if (role != Role.DOCTOR) doctorId = null;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = role == Role.DOCTOR && doctorId != null
                ? doctorId.trim() : null;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void setPassword(String password) {
        String error = Validator.password(password);
        if (error != null) throw new HospitalException(error);

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        passwordHash = PREFIX + Base64.getEncoder().encodeToString(salt)
                + "$" + Base64.getEncoder().encodeToString(hashPassword(password, salt));
    }

    public boolean checkPassword(String password) {
        if (password == null || password.isBlank() || !isPasswordHash(passwordHash))
            return false;

        String[] parts = passwordHash.split("\\$", -1);
        byte[] salt = Base64.getDecoder().decode(parts[1]);
        byte[] savedHash = Base64.getDecoder().decode(parts[2]);

        return MessageDigest.isEqual(savedHash, hashPassword(password, salt));
    }

    private static byte[] hashPassword(String password, byte[] salt) {
        char[] chars = password.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(chars, salt, ITERATIONS, 256);

        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new HospitalException("Password hashing failed.", e);
        } finally {
            spec.clearPassword();
            Arrays.fill(chars, '\0');
        }
    }

    public static boolean isPasswordHash(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    public static User fromStoredPassword(String id, String username,
            String storedPassword, Role role, String doctorId, boolean active) {

        User user = new User(id, username, role, doctorId, active);

        if (!isPasswordHash(storedPassword)) {
            user.setPassword(storedPassword);
        } else {
            try {
                String[] parts = storedPassword.split("\\$", -1);
                if (parts.length != 3
                        || Base64.getDecoder().decode(parts[1]).length != 16
                        || Base64.getDecoder().decode(parts[2]).length != 32)
                    throw new IllegalArgumentException();

                user.passwordHash = storedPassword;
            } catch (IllegalArgumentException e) {
                throw new HospitalException("Invalid stored password hash.", e);
            }
        }
        return user;
    }
}