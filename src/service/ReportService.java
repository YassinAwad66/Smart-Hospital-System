package service;

import data.Repository;
import exceptions.HospitalException;
import model.Appointment;

import java.time.LocalDate;

public final class ReportService {
    private final AppointmentReport appointmentReport;
    private final RevenueReport revenueReport;

    public ReportService(
            Repository<Appointment> appointmentRepository,
            BillingService billingService) {

        if (appointmentRepository == null || billingService == null) {
            throw new HospitalException(
                    "Appointment and billing services are required.");
        }

        this.appointmentReport =
                new AppointmentReport(appointmentRepository);
        this.revenueReport =
                new RevenueReport(billingService);
    }

    public Report appointments(LocalDate from, LocalDate to) {
        return appointmentReport.generate(from, to);
    }

    public Report revenue(LocalDate from, LocalDate to) {
        return revenueReport.generate(from, to);
    }
}