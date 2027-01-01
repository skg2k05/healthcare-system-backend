package com.healthcare.healthcare_system.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name ="doctors")
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    @Column(unique = true, nullable = false)
    private String email;

    @NotBlank
    private String specialization;

    @ManyToOne
    @JoinColumn(name ="hospital_id")
    private Hospital hospital;

    private int startHour = 9;
    private int endHour = 17;
    private boolean accepting = true;

    public int getStartHour() { return startHour; }
    public int getEndHour() { return endHour; }
    public boolean isAccepting() { return accepting; }

    public void schedule(int start, int end, boolean active) {
        startHour = start;
        endHour = end;
        accepting = active;
    }

    public boolean offers(java.time.LocalDateTime time) {
        return accepting && time.getHour() >= startHour && time.getHour() < endHour
                && time.getMinute() % 30 == 0 && time.getSecond() == 0 && time.getNano() == 0;
    }


    public Doctor() {}

    // Constructor for easy object creation
    public Doctor(String name, String email, String specialization) {
        this.name = name;
        this.email = email;
        this.specialization = specialization;
    }

    // Getters
    public Long getId(){
        return id;
    }

    public String getName(){
        return name;
    }

    public String getSpecialization(){
        return specialization;
    }

    public String getEmail(){
        return email;
    }

    // Setters (Recommended)
    public void setName(String name) {
        this.name = name;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public void setHospital(Hospital hospital) {
        this.hospital = hospital;
    }
}