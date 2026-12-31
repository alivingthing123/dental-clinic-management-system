package com.dentalclinic.service;

import com.dentalclinic.entity.*;
import com.dentalclinic.repository.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AppointmentService {
    private final AppointmentRepository appointments;
    private final PatientRepository patients;
    private final StaffUserRepository staff;
    private final QueueRepository queue;
    private final JdbcTemplate jdbc;

    public List<Appointment> getAllAppointments() {
        return appointments.findAll().stream().sorted(Comparator.comparing(Appointment::getAppointmentDate).thenComparing(Appointment::getAppointmentTime)).toList();
    }

    public List<Appointment> byDate(LocalDate date) {
        return date == null ? getAllAppointments() : appointments.findByAppointmentDateOrderByAppointmentTimeAsc(date);
    }

    public List<Appointment> getAppointmentsByPatient(Long patientId) {
        return appointments.findByPatientId(patientId);
    }

    public Appointment locked(Long id) {
        return appointments.findLockedById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Appointment not found."));
    }

    @Transactional
    public Appointment saveAppointment(Appointment input) {
        if (input.getPatient() == null || input.getPatient().getId() == null || input.getAppointmentDate() == null || input.getAppointmentTime() == null) throw error(HttpStatus.BAD_REQUEST, "Patient, appointment date and start time are required.");
        LocalTime nowMinute = LocalTime.now().truncatedTo(ChronoUnit.MINUTES);
        LocalTime requestedMinute = input.getAppointmentTime().truncatedTo(ChronoUnit.MINUTES);
        if (input.getAppointmentDate().isBefore(LocalDate.now()) || (input.getAppointmentDate().equals(LocalDate.now()) && requestedMinute.isBefore(nowMinute))) throw error(HttpStatus.BAD_REQUEST, "Choose an appointment time in the future.");
        if (input.getEndTime() != null && !input.getEndTime().isAfter(input.getAppointmentTime())) throw error(HttpStatus.BAD_REQUEST, "End time must be later than start time.");
        if (input.getReason() != null && input.getReason().length() > 2000) throw error(HttpStatus.BAD_REQUEST, "Reason must not exceed 2000 characters.");
        var patient = patients.findLockedById(input.getPatient().getId()).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Patient not found."));
        StaffUser doctor = null;
        if (input.getDoctor() != null && input.getDoctor().getId() != null) {
            doctor = staff.findLockedById(input.getDoctor().getId()).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Doctor not found."));
            if (!Boolean.TRUE.equals(doctor.getIsActive()) || !"DOCTOR".equals(doctor.getRole().getRoleName())) throw error(HttpStatus.BAD_REQUEST, "Choose an active doctor.");
        }
        Long doctorId = doctor == null ? null : doctor.getId();
        LocalTime end = endOf(input);
        for (var existing : appointments.findByAppointmentDateOrderByAppointmentTimeAsc(input.getAppointmentDate())) {
            if ("CANCELLED".equals(existing.getStatus())) continue;
            boolean samePatient = existing.getPatient().getId().equals(patient.getId());
            if (samePatient) throw error(HttpStatus.CONFLICT, "This patient already has an appointment on this date.");
            if ("COMPLETED".equals(existing.getStatus())) continue;
            boolean overlaps = input.getAppointmentTime().isBefore(endOf(existing)) && existing.getAppointmentTime().isBefore(end);
            boolean sameDoctor = doctorId != null && existing.getDoctor() != null && doctorId.equals(existing.getDoctor().getId());
            if (overlaps && sameDoctor) throw error(HttpStatus.CONFLICT, "This doctor already has an overlapping appointment.");
        }
        // Persist only the accepted fields; clients cannot choose IDs or initial status.
        return appointments.save(Appointment.builder().patient(patient).doctor(doctor).appointmentDate(input.getAppointmentDate()).appointmentTime(input.getAppointmentTime()).endTime(input.getEndTime()).reason(input.getReason()).status("PENDING").build());
    }

    private LocalTime endOf(Appointment a) {
        return a.getEndTime() == null ? (a.getAppointmentTime().isAfter(LocalTime.of(23, 29)) ? LocalTime.MAX : a.getAppointmentTime().plusMinutes(30)) : a.getEndTime();
    }

    public void assertCanTreat(Appointment appointment) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_DOCTOR"))) {
            var doctor = staff.findByUsername(auth.getName()).orElseThrow();
            if (appointment.getDoctor() == null || !Objects.equals(doctor.getId(), appointment.getDoctor().getId())) throw error(HttpStatus.FORBIDDEN, "Doctors can treat only appointments assigned to them.");
        }
    }

    @Transactional
    public Appointment confirmAppointment(Long id) {
        var a = locked(id);
        if (!"PENDING".equals(a.getStatus())) throw error(HttpStatus.CONFLICT, "Only pending appointments can be confirmed.");
        a.setStatus("CONFIRMED");
        return appointments.save(a);
    }

    @Transactional
    public Appointment completeAppointment(Long id) {
        var a = locked(id);
        assertCanTreat(a);
        if (!a.getAppointmentDate().equals(LocalDate.now())) throw error(HttpStatus.CONFLICT, "Appointments can be completed on their scheduled date only.");
        if (!"CONFIRMED".equals(a.getStatus())) throw error(HttpStatus.CONFLICT, "Only confirmed appointments can be completed.");
        a.setStatus("COMPLETED");
        queue.findByAppointment_Id(id).ifPresent(q -> {
            q.setStatus("COMPLETED");
            queue.save(q);
        });
        return appointments.save(a);
    }

    @Transactional
    public Appointment cancelAppointment(Long id) {
        var a = locked(id);
        if (!List.of("PENDING", "CONFIRMED").contains(a.getStatus())) throw error(HttpStatus.CONFLICT, "This appointment cannot be cancelled.");
        queue.findByAppointment_Id(id).ifPresent(q -> {
            if ("IN_PROGRESS".equals(q.getStatus())) throw error(HttpStatus.CONFLICT, "A consultation is in progress. Complete it first.");
            q.setStatus("SKIPPED");
            queue.save(q);
        });
        a.setStatus("CANCELLED");
        return appointments.save(a);
    }

    @Transactional
    public void deleteAppointment(Long id) {
        if (jdbc.queryForObject("select count(*) from medical_records where appointment_id=?", Long.class, id) > 0) {
            throw error(HttpStatus.CONFLICT, "Appointments with clinical history cannot be deleted.");
        }
        var a = locked(id);
        if (queue.existsByAppointment_Id(id)) throw error(HttpStatus.CONFLICT, "Appointments with queue history cannot be deleted. Cancel the appointment instead.");
        appointments.delete(a);
    }

    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }

    public AppointmentService(AppointmentRepository appointments, PatientRepository patients, StaffUserRepository staff, QueueRepository queue, JdbcTemplate jdbc) {
        this.appointments = appointments;
        this.patients = patients;
        this.staff = staff;
        this.queue = queue;
        this.jdbc = jdbc;
    }
}