package model;

import java.time.LocalDate;

public class Patient extends Person {

    private String address;
    private LocalDate birthDate;
    private String emergencyContact;
    private String allergies;
    private boolean active;

    public Patient(
            String id,
            String name,
            String phone,
            String address,
            LocalDate birthDate,
            String emergencyContact,
            String allergies,
            boolean active
    ) {
        super(id, name, phone);

        this.address = address;
        this.birthDate = birthDate;
        this.emergencyContact = emergencyContact;
        this.allergies = allergies;
        this.active = active;
    }

    public int getAge() {
        return java.time.Period
                .between(birthDate, LocalDate.now())
                .getYears();
    }

    // Add getters and setters
    public void setAddress(String address) {
        this.address = address;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    public void setAllergies(String allergies) {
        this.allergies = allergies;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getAddress() {
        return address;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public String getAllergies() {
        return allergies;
    }

    public boolean isActive() {
        return active;
    }
}