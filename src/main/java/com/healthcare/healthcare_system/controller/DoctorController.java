package com.healthcare.healthcare_system.controller;

import com.healthcare.healthcare_system.dto.DoctorSummaryResponse;
import com.healthcare.healthcare_system.repository.DoctorRepository;
import com.healthcare.healthcare_system.service.AppointmentService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorRepository doctorRepository;

    private final AppointmentService appointments;

    @GetMapping("/{id}/slots")
    public List<LocalDateTime> slots(@PathVariable Long id, @RequestParam LocalDate date) {
        return appointments.availableSlots(id, date);
    }

    public DoctorController(DoctorRepository doctorRepository, AppointmentService appointments) {
        this.appointments = appointments;
        this.doctorRepository = doctorRepository;
    }

    @GetMapping
    public List<DoctorSummaryResponse> listDoctors() {
        return doctorRepository.findAll().stream()
                .filter(doctor -> doctor.isAccepting())
                .sorted(Comparator.comparing(doctor -> doctor.getName().toLowerCase()))
                .map(doctor -> new DoctorSummaryResponse(
                        doctor.getId(),
                        doctor.getName(),
                        doctor.getSpecialization()
                ))
                .toList();
    }
}
