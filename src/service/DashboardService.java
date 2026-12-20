package service;

import data.Repository;
import exceptions.HospitalException;
import model.Appointment;
import model.AppointmentStatus;
import model.Medication;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardService {

    private final Repository<Appointment> appointmentRepository;
    private final BillingService billingService;
    private final PharmacyService pharmacyService;

    public DashboardService(
            Repository<Appointment> appointmentRepository,
            BillingService billingService,
            PharmacyService pharmacyService) {

        if (appointmentRepository == null
                || billingService == null
                || pharmacyService == null) {
            throw new HospitalException(
                    "Dashboard services are required.");
        }

        this.appointmentRepository = appointmentRepository;
        this.billingService = billingService;
        this.pharmacyService = pharmacyService;
    }

    // Get today's appointments in time order.
    public List<Appointment> todaySchedule() {
        LocalDate today = LocalDate.now();
        List<Appointment> result = new ArrayList<>();

        for (Appointment appointment : appointmentRepository.findAll()) {
            if (appointment.getStartTime() != null
                    && appointment.getStartTime()
                            .toLocalDate().equals(today)) {

                result.add(appointment);
            }
        }

        result.sort(Comparator.comparing(Appointment::getStartTime));

        return result;
    }

    // Count today's appointments.
    public int todayAppointmentCount() {
        return todaySchedule().size();
    }

    // Count visits completed today.
    public int todayCompletedCount() {
        int count = 0;

        for (Appointment appointment : todaySchedule()) {
            if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
                count++;
            }
        }

        return count;
    }

    // Get the total amount paid today.
    public BigDecimal todayRevenue() {
        LocalDate today = LocalDate.now();

        return billingService.revenue(today, today);
    }

    // Get medications that are running low.
    public List<Medication> lowStockMedications() {
        return pharmacyService.lowStock();
    }

    // Count medications with low stock.
    public int lowStockCount() {
        return lowStockMedications().size();
    }

    // Count appointments for each of the last seven days.
    public Map<LocalDate, Integer> weeklyAppointments() {
        Map<LocalDate, Integer> counts = new LinkedHashMap<>();

        LocalDate today = LocalDate.now();

        // Start each day with zero appointments.
        for (int i = 6; i >= 0; i--) {
            counts.put(today.minusDays(i), 0);
        }

        // Add each appointment to its day.
        for (Appointment appointment : appointmentRepository.findAll()) {

            if (appointment.getStartTime() == null) {
                continue;
            }

            LocalDate date =
                    appointment.getStartTime().toLocalDate();

            if (counts.containsKey(date)) {
                counts.put(date, counts.get(date) + 1);
            }
        }

        return counts;
    }
}