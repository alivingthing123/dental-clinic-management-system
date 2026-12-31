package com.dentalclinic.controller;

import com.dentalclinic.entity.Appointment;
import com.dentalclinic.service.AppointmentService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService appointments;

    @GetMapping
    public List<Appointment> list(@RequestParam(required = false) LocalDate date) {
        return appointments.byDate(date);
    }

    @GetMapping("/patient/{patientId}")
    public List<Appointment> forPatient(@PathVariable Long patientId) {
        return appointments.getAppointmentsByPatient(patientId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Appointment create(@RequestBody Appointment appointment) {
        return appointments.saveAppointment(appointment);
    }

    @PutMapping("/{id}/confirm")
    public Appointment confirm(@PathVariable Long id) {
        return appointments.confirmAppointment(id);
    }

    @PutMapping("/{id}/complete")
    public Appointment complete(@PathVariable Long id) {
        return appointments.completeAppointment(id);
    }

    @PutMapping("/{id}/cancel")
    public Appointment cancel(@PathVariable Long id) {
        return appointments.cancelAppointment(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        appointments.deleteAppointment(id);
    }

    public AppointmentController(AppointmentService appointments) {
        this.appointments = appointments;
    }
}
