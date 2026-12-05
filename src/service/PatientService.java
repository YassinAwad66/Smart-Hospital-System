package service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import data.Repository;
import model.Patient;
import validation.Validator;

public class PatientService {
    private final Repository<Patient> patients;

    public PatientService(Repository<Patient> patients) {
        this.patients = patients;
    }

    /** Returns null on success, or a message to show the user. */
    public String register(String name, String phone, String address, LocalDate birthDate,
                           String emergencyContact, String allergies) {
        name = clean(name);
        phone = clean(phone);
        String error = validate(null, name, phone, birthDate);
        if (error != null) {
            return error;
        }
        patients.save(new Patient(nextId(), name, phone, clean(address), birthDate,
                clean(emergencyContact), clean(allergies), true));
        return null;
    }

    /** Returns null on success, or a message to show the user. */
    public String update(String id, String name, String phone, String address, LocalDate birthDate,
                         String emergencyContact, String allergies, boolean active) {
        if (patients.findById(id) == null) {
            return "Patient not found.";
        }
        name = clean(name);
        phone = clean(phone);
        String error = validate(id, name, phone, birthDate);
        if (error != null) {
            return error;
        }
        patients.save(new Patient(id, name, phone, clean(address), birthDate,
                clean(emergencyContact), clean(allergies), active));
        return null;
    }

    public Patient findById(String id) {
        return patients.findById(id);
    }

    /** Matches part of the ID, name or phone. An empty text returns everyone. */
    public List<Patient> search(String text) {
        String query = clean(text).toLowerCase();
        List<Patient> result = new ArrayList<>();
        for (Patient p : patients.findAll()) {
            if (p.getId().toLowerCase().contains(query)
                    || p.getName().toLowerCase().contains(query)
                    || p.getPhone().contains(query)) {
                result.add(p);
            }
        }
        return result;
    }

    private String validate(String ownId, String name, String phone, LocalDate birthDate) {
        String error = Validator.firstError(
                Validator.name(name, "Name"),
                Validator.phone(phone),
                Validator.birthDate(birthDate));
        if (error != null) {
            return error;
        }
        for (Patient p : patients.findAll()) {          // patient rule: stays here
            if (!p.getId().equals(ownId)
                    && p.getName().equalsIgnoreCase(name)
                    && p.getPhone().equals(phone)) {
                return "This patient is already registered as " + p.getId() + ".";
            }
        }
        return null;
    }

    private String nextId() {
        int highest = patients.findAll().size();
        for (Patient p : patients.findAll()) {
            int number = Integer.parseInt(p.getId().substring(2));
            highest = Math.max(highest, number);
        }
        return "P-" + (highest + 1);
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}