package com.healthcare.healthcare_system.dto;

import com.healthcare.healthcare_system.model.Appointment;
import java.time.LocalDateTime;

public record AppointmentResponse(Long id, String status, LocalDateTime appointmentDate,
                                  Long doctorId, String doctorName, String specialization,
                                  Long patientId, String patientEmail) {
    public static AppointmentResponse from(Appointment appointment) {
        var doctor = appointment.getDoctor();
        var patient = appointment.getPatient();
        return new AppointmentResponse(appointment.getId(), appointment.getStatus().name(),
                appointment.getAppointmentDate(), doctor.getId(), doctor.getName(),
                doctor.getSpecialization(), patient.getId(), patient.getEmail());
    }
}
