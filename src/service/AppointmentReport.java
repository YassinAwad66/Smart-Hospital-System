package service;

import data.Repository;
import exceptions.HospitalException;
import model.Appointment;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class AppointmentReport extends Report {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Repository<Appointment> appointments;

    public AppointmentReport(Repository<Appointment> appointments) {
        super(
                "Appointment Report",
                List.of("Appointment ID", "Patient ID", "Doctor ID", "Date and Time", "Status"));

        if (appointments == null) {
            throw new HospitalException("Appointment repository is required.");
        }

        this.appointments = appointments;
    }

    @Override
    protected List<List<String>> loadRows(LocalDate from, LocalDate to) {
        List<Appointment> matching = appointments.findAll().stream()
                .filter(a -> a.getStartTime() != null)
                .filter(a -> {
                    LocalDate date = a.getStartTime().toLocalDate();
                    return !date.isBefore(from) && !date.isAfter(to);
                })
                .sorted(Comparator.comparing(Appointment::getStartTime))
                .toList();

        List<List<String>> rows = new ArrayList<>();

        for (Appointment appointment : matching) {
            rows.add(List.of(
                    appointment.getId(),
                    appointment.getPatientId(),
                    appointment.getDoctorId(),
                    appointment.getStartTime().format(DATE_FORMAT),
                    appointment.getStatus().name()));
        }

        return rows;
    }

    @Override
    protected String buildSummary(List<List<String>> rows) {
        Map<String, Integer> counts = new TreeMap<>();

        for (List<String> row : rows) {
            String status = row.get(4);

            if (counts.containsKey(status)) {
                counts.put(status, counts.get(status) + 1);
            } else {
                counts.put(status, 1);
            }
        }

        return "Appointments: " + rows.size()
                + " | By status: " + counts;
    }
}