package com.healthcare.healthcare_system.repository;

import com.healthcare.healthcare_system.model.AppointmentStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import com.healthcare.healthcare_system.model.Appointment;
import com.healthcare.healthcare_system.model.Doctor;
import com.healthcare.healthcare_system.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatient(User patient);

    Page<Appointment> findByDoctor(Doctor doctor, Pageable pageable);

    boolean existsByDoctorAndAppointmentDateAndStatusNot(Doctor doctor, LocalDateTime appointmentDate,
            AppointmentStatus status);

    @org.springframework.data.jpa.repository.Query("""
        select a.appointmentDate from Appointment a where a.doctor = :doctor
        and a.status <> 'CANCELLED' and a.appointmentDate >= :start and a.appointmentDate < :end
        """)
    java.util.Set<LocalDateTime> bookedTimes(Doctor doctor, LocalDateTime start, LocalDateTime end);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Appointment> findLockedById(Long id);
}
