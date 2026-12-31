package com.dentalclinic.service;

import com.dentalclinic.entity.QueueEntry;
import com.dentalclinic.repository.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class QueueService {
    private final QueueRepository queue;
    private final AppointmentRepository appointments;
    private final AppointmentService appointmentService;
    private final RoleRepository roles;
    private final StaffUserRepository staff;

    public List<QueueEntry> getQueueByDate(LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        return queue.findByCheckedInAtGreaterThanEqualAndCheckedInAtLessThanOrderByQueueNumberAsc(day.atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    @Transactional
    public QueueEntry checkInAppointment(Long appointmentId) {
        // A shared database lock serializes daily number allocation, including the first check-in.
        roles.lockAdminRole().orElseThrow();
        var appointment = appointmentService.locked(appointmentId);
        if (!"CONFIRMED".equals(appointment.getStatus())) throw error(HttpStatus.CONFLICT, "Only confirmed appointments can be checked in.");
        if (!LocalDate.now().equals(appointment.getAppointmentDate())) throw error(HttpStatus.BAD_REQUEST, "Check-in is available on the appointment date only.");
        if (queue.existsByAppointment_Id(appointmentId)) throw error(HttpStatus.CONFLICT, "This appointment has already been checked in.");
        int number = getQueueByDate(LocalDate.now()).stream().mapToInt(QueueEntry::getQueueNumber).max().orElse(0) + 1;
        return queue.save(QueueEntry.builder().appointment(appointment).queueNumber(number).status("WAITING").checkedInAt(LocalDateTime.now()).build());
    }

    private QueueEntry locked(Long id) {
        var current = queue.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Queue entry not found."));
        appointmentService.locked(current.getAppointment().getId());
        return queue.findLockedById(id).orElseThrow();
    }

    private void activeToday(QueueEntry entry) {
        if (!entry.getCheckedInAt().toLocalDate().equals(LocalDate.now())) throw error(HttpStatus.CONFLICT, "Past queues are read-only.");
        if (!"CONFIRMED".equals(entry.getAppointment().getStatus())) throw error(HttpStatus.CONFLICT, "The appointment is no longer active.");
    }

    @Transactional
    public QueueEntry startConsultation(Long id) {
        var entry = locked(id);
        activeToday(entry);
        appointmentService.assertCanTreat(entry.getAppointment());
        if (!"WAITING".equals(entry.getStatus())) throw error(HttpStatus.CONFLICT, "Only waiting patients can start consultation.");
        var doctor = entry.getAppointment().getDoctor();
        if (doctor != null) {
            staff.findLockedById(doctor.getId()).orElseThrow();
        }
        entry.setStatus("IN_PROGRESS");
        return queue.save(entry);
    }

    @Transactional
    public QueueEntry completeConsultation(Long id) {
        var entry = locked(id);
        activeToday(entry);
        appointmentService.assertCanTreat(entry.getAppointment());
        if (!"IN_PROGRESS".equals(entry.getStatus())) throw error(HttpStatus.CONFLICT, "Start the consultation before completing it.");
        entry.setStatus("COMPLETED");
        entry.getAppointment().setStatus("COMPLETED");
        appointments.save(entry.getAppointment());
        return queue.save(entry);
    }

    @Transactional
    public QueueEntry skipQueue(Long id) {
        var entry = locked(id);
        activeToday(entry);
        if (!"WAITING".equals(entry.getStatus())) throw error(HttpStatus.CONFLICT, "Only waiting patients can be skipped.");
        entry.setStatus("SKIPPED");
        return queue.save(entry);
    }

    @Transactional
    public QueueEntry recallQueue(Long id) {
        var entry = locked(id);
        activeToday(entry);
        if (!"SKIPPED".equals(entry.getStatus())) throw error(HttpStatus.CONFLICT, "Only skipped patients can be recalled.");
        entry.setStatus("WAITING");
        return queue.save(entry);
    }

    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }

    public QueueService(QueueRepository queue, AppointmentRepository appointments, AppointmentService appointmentService, RoleRepository roles, StaffUserRepository staff) {
        this.queue = queue;
        this.appointments = appointments;
        this.appointmentService = appointmentService;
        this.roles = roles;
        this.staff = staff;
    }
}
