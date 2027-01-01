package com.healthcare.healthcare_system.controller;

import com.healthcare.healthcare_system.model.Doctor;
import com.healthcare.healthcare_system.model.User;
import com.healthcare.healthcare_system.repository.DoctorRepository;
import com.healthcare.healthcare_system.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin/doctors")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final DoctorRepository doctors;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AdminController(DoctorRepository doctors, UserRepository users, PasswordEncoder encoder) {
        this.doctors = doctors;
        this.users = users;
        this.encoder = encoder;
    }

    public record NewDoctor(@NotBlank @Size(max=255) String name,
                            @NotBlank @Email @Size(max=255) String email,
                            @NotBlank @Size(max=255) String specialization,
                            @NotBlank @Size(min=12, max=72) String password) {}
    public record Shift(@NotNull @Min(0) Integer startHour, @NotNull @Max(24) Integer endHour,
                        @NotNull Boolean accepting) {}
    public record Profile(Long id, String name, String specialization, String email,
                          int startHour, int endHour, boolean accepting) {
        static Profile from(Doctor d) {
            return new Profile(d.getId(), d.getName(), d.getSpecialization(), d.getEmail(),
                    d.getStartHour(), d.getEndHour(), d.isAccepting());
        }
    }

    @GetMapping
    public List<Profile> list() {
        return doctors.findAll().stream().map(Profile::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Profile create(@Valid @RequestBody NewDoctor request) {
        try {
            users.saveAndFlush(new User(request.name(), request.email(), "DOCTOR", encoder.encode(request.password())));
            return Profile.from(doctors.saveAndFlush(new Doctor(request.name(), request.email(), request.specialization())));
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        }
    }

    @PutMapping("/{id}/schedule")
    @Transactional
    public Profile update(@PathVariable Long id, @Valid @RequestBody Shift shift) {
        if (shift.startHour() >= shift.endHour()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Closing time must follow opening time");
        }
        Doctor doctor = doctors.findLockedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
        doctor.schedule(shift.startHour(), shift.endHour(), shift.accepting());
        return Profile.from(doctor);
    }
}
