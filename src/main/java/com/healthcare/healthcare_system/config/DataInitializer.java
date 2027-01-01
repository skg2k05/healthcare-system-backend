package com.healthcare.healthcare_system.config;

import org.springframework.context.annotation.Profile;
import com.healthcare.healthcare_system.model.Doctor;
import com.healthcare.healthcare_system.model.User;
import com.healthcare.healthcare_system.repository.DoctorRepository;
import com.healthcare.healthcare_system.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;

@Component
@Profile("demo")
public class DataInitializer {

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            DoctorRepository doctorRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    public void seedDoctors() {

        seedDoctorIfNotExists("Dr. Sharma", "dr.sharma@test.com", "Cardiology");
        seedDoctorIfNotExists("Dr. Mehta", "dr.mehta@test.com", "Dermatology");
        seedDoctorIfNotExists("Dr. Iyer", "dr.iyer@test.com", "Neurology");

        seedUser("Clinic Admin", "admin@test.com", "ADMIN", "demo-admin-2026");
        seedUser("Kabir Patient", "kabir@test.com", "CITIZEN", "secret1234");
    }

    private void seedDoctorIfNotExists(String name, String email, String specialization) {
        if (doctorRepository.findByEmail(email).isEmpty()) {
            doctorRepository.save(new Doctor(name, email, specialization));
        }
        seedUser(name, email, "DOCTOR", "doctor123");
    }

    private void seedUser(String name, String email, String role, String password) {
        if (userRepository.findByEmail(email).isEmpty()) {
            userRepository.save(new User(name, email, role, passwordEncoder.encode(password)));
        }
    }
}
