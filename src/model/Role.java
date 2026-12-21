package model;

public enum Role {
    ADMIN, RECEPTIONIST, DOCTOR, PHARMACIST, ACCOUNTANT;

    public boolean canOpen(String screen) {
        return switch (this) {
            case ADMIN -> oneOf(screen, "Dashboard", "Users", "Doctors", "Patients",
                    "Appointments", "Queue", "Schedule", "Consultation", "Pharmacy",
                    "Billing", "Reports", "Activity");
            case RECEPTIONIST -> oneOf(screen, "Patients", "Appointments", "Queue");
            case DOCTOR -> oneOf(screen, "Queue", "Consultation", "Schedule");
            case PHARMACIST -> oneOf(screen, "Pharmacy");
            case ACCOUNTANT -> oneOf(screen, "Billing", "Reports");
        };
    }

    public boolean canRead(String type) {
        return switch (this) {
            case ADMIN -> oneOf(type, "User", "Doctor", "Department", "Patient", "Appointment",
                    "QueueEntry", "Consultation", "Prescription", "Medication", "Invoice");
            case RECEPTIONIST -> oneOf(type, "Patient", "Appointment", "QueueEntry", "Doctor", "Department");
            case DOCTOR -> oneOf(type, "Patient", "Appointment", "QueueEntry", "Doctor", "Department",
                    "Consultation", "Prescription", "Medication", "Invoice");
            case PHARMACIST -> oneOf(type, "Prescription", "Medication", "Invoice");
            case ACCOUNTANT -> oneOf(type, "Invoice", "Appointment");
        };
    }

    public boolean canModify(String type) {
        return switch (this) {
            case ADMIN -> oneOf(type, "User", "Doctor", "Department", "Settings");
            case RECEPTIONIST -> oneOf(type, "Patient", "Appointment", "QueueEntry");
            case DOCTOR -> oneOf(type, "Appointment", "QueueEntry", "Consultation", "Prescription", "Invoice");
            case PHARMACIST -> oneOf(type, "Prescription", "Medication", "Invoice");
            case ACCOUNTANT -> oneOf(type, "Invoice");
        };
    }

    private boolean oneOf(String value, String... choices) {
        for (String choice : choices) {
            if (choice.equalsIgnoreCase(value)) return true;
        }
        return false;
    }
}
