package com.dentalclinic.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "appointments")
public class Appointment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;
    @ManyToOne
    @JoinColumn(name = "doctor_id")
    private StaffUser doctor;
    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;
    @Column(name = "appointment_time", nullable = false)
    private LocalTime appointmentTime;
    @Column(name = "end_time")
    private LocalTime endTime;
    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;
    @Column(name = "status", nullable = false, length = 30)
    private String status;

    private static String $default$status() {
        return "PENDING";
    }


    public static class AppointmentBuilder {
        private Long id;
        private Patient patient;
        private StaffUser doctor;
        private LocalDate appointmentDate;
        private LocalTime appointmentTime;
        private LocalTime endTime;
        private String reason;
        private boolean status$set;
        private String status$value;

        AppointmentBuilder() {
        }

        /**
         * @return {@code this}.
         */
        public Appointment.AppointmentBuilder id(Long id) {
            this.id = id;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Appointment.AppointmentBuilder patient(Patient patient) {
            this.patient = patient;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Appointment.AppointmentBuilder doctor(StaffUser doctor) {
            this.doctor = doctor;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Appointment.AppointmentBuilder appointmentDate(LocalDate appointmentDate) {
            this.appointmentDate = appointmentDate;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Appointment.AppointmentBuilder appointmentTime(LocalTime appointmentTime) {
            this.appointmentTime = appointmentTime;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Appointment.AppointmentBuilder endTime(LocalTime endTime) {
            this.endTime = endTime;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Appointment.AppointmentBuilder reason(String reason) {
            this.reason = reason;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Appointment.AppointmentBuilder status(String status) {
            this.status$value = status;
            status$set = true;
            return this;
        }

        public Appointment build() {
            String status$value = this.status$value;
            if (!this.status$set) status$value = Appointment.$default$status();
            return new Appointment(this.id, this.patient, this.doctor, this.appointmentDate, this.appointmentTime, this.endTime, this.reason, status$value);
        }

        @Override
        public String toString() {
            return "Appointment.AppointmentBuilder(id=" + this.id + ", patient=" + this.patient + ", doctor=" + this.doctor + ", appointmentDate=" + this.appointmentDate + ", appointmentTime=" + this.appointmentTime + ", endTime=" + this.endTime + ", reason=" + this.reason + ", status$value=" + this.status$value + ")";
        }
    }

    public static Appointment.AppointmentBuilder builder() {
        return new Appointment.AppointmentBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public Patient getPatient() {
        return this.patient;
    }

    public StaffUser getDoctor() {
        return this.doctor;
    }

    public LocalDate getAppointmentDate() {
        return this.appointmentDate;
    }

    public LocalTime getAppointmentTime() {
        return this.appointmentTime;
    }

    public LocalTime getEndTime() {
        return this.endTime;
    }

    public String getReason() {
        return this.reason;
    }

    public String getStatus() {
        return this.status;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setPatient(Patient patient) {
        this.patient = patient;
    }

    public void setDoctor(StaffUser doctor) {
        this.doctor = doctor;
    }

    public void setAppointmentDate(LocalDate appointmentDate) {
        this.appointmentDate = appointmentDate;
    }

    public void setAppointmentTime(LocalTime appointmentTime) {
        this.appointmentTime = appointmentTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Appointment() {
        this.status = Appointment.$default$status();
    }

    public Appointment(Long id, Patient patient, StaffUser doctor, LocalDate appointmentDate, LocalTime appointmentTime, LocalTime endTime, String reason, String status) {
        this.id = id;
        this.patient = patient;
        this.doctor = doctor;
        this.appointmentDate = appointmentDate;
        this.appointmentTime = appointmentTime;
        this.endTime = endTime;
        this.reason = reason;
        this.status = status;
    }
}