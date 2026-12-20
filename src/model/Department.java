package model;

import java.io.Serializable;
import exceptions.HospitalException;

public class Department implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final String name;

    public Department(String id, String name) {
        if (id == null || id.isBlank() || name == null || name.isBlank())
            throw new HospitalException("Department ID and name are required.");
        this.id = id.trim();
        this.name = name.trim();
    }
    public String getId() { return id; }
    public String getName() { return name; }
    @Override public String toString() { return name; }
}
