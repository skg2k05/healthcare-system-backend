package com.healthcare.healthcare_system.service;

import com.healthcare.healthcare_system.dto.AppointmentResponse;
import com.healthcare.healthcare_system.exception.InvalidAppointmentStatusException;
import com.healthcare.healthcare_system.exception.ResourceNotFoundException;
import com.healthcare.healthcare_system.exception.UnauthorizedActionException;
import com.healthcare.healthcare_system.model.Appointment;
import com.healthcare.healthcare_system.model.AppointmentStatus;
import com.healthcare.healthcare_system.model.Doctor;
import com.healthcare.healthcare_system.model.User;
import com.healthcare.healthcare_system.repository.AppointmentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.healthcare.healthcare_system.repository.DoctorRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AppointmentService {
    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;

    public AppointmentService(AppointmentRepository appointments, DoctorRepository doctors) {
        this.appointments = appointments;
        this.doctors = doctors;
    }

    public List<AppointmentResponse> getAppointmentsForPatient(User patient) {
        return appointments.findByPatient(patient).stream().map(AppointmentResponse::from).toList();
    }

    public Page<AppointmentResponse> getAppointmentsForDoctor(Doctor doctor, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size (1-100)");
        }
        var request = PageRequest.of(page, size, Sort.by("appointmentDate", "id"));
        return appointments.findByDoctor(doctor, request).map(AppointmentResponse::from);
    }

    public List<LocalDateTime> availableSlots(Long doctorId, LocalDate day) {
        Doctor doctor = doctors.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        var start = day.atStartOfDay();
        var booked = appointments.bookedTimes(doctor, start, start.plusDays(1));
        var now = LocalDateTime.now();
        return java.util.stream.IntStream.range(0, 48)
                .mapToObj(i -> start.plusMinutes(30L * i))
                .filter(doctor::offers)
                .filter(slot -> slot.isAfter(now) && !booked.contains(slot))
                .toList();
    }

    @Transactional
    public AppointmentResponse createAppointment(User patient, Long doctorId, LocalDateTime date) {
        // Serialize availability checks for the same doctor, even when the slot has no rows yet.
        Doctor doctor = doctors.findLockedById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        if (!doctor.offers(date) || !date.isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an available half-hour slot within the doctor’s hours");
        }
        if (appointments.existsByDoctorAndAppointmentDateAndStatusNot(doctor, date, AppointmentStatus.CANCELLED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This appointment time is already booked");
        }
        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(date);
        appointment.setStatus(AppointmentStatus.BOOKED);
        return AppointmentResponse.from(appointments.save(appointment));
    }

    @Transactional
    public AppointmentResponse updateAppointmentStatus(Long id, Doctor doctor, String status) {
        Appointment appointment = lockAppointment(id);
        if (!appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new UnauthorizedActionException("You cannot modify another doctor's appointment");
        }
        return transition(appointment, AppointmentStatus.valueOf(status));
    }

    @Transactional
    public AppointmentResponse cancelByCitizen(Long id, String email) {
        Appointment appointment = lockAppointment(id);
        if (!appointment.getPatient().getEmail().equals(email)) {
            throw new UnauthorizedActionException("You can cancel only your own appointment");
        }
        return transition(appointment, AppointmentStatus.CANCELLED);
    }

    private Appointment lockAppointment(Long id) {
        return appointments.findLockedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
    }

    private AppointmentResponse transition(Appointment appointment, AppointmentStatus next) {
        if (appointment.getStatus() != AppointmentStatus.BOOKED || next == AppointmentStatus.BOOKED) {
            throw new InvalidAppointmentStatusException("Only booked appointments can be completed or cancelled");
        }
        appointment.setStatus(next);
        return AppointmentResponse.from(appointment);
    }
}
