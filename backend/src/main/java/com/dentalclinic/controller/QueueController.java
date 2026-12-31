package com.dentalclinic.controller;

import com.dentalclinic.entity.QueueEntry;
import com.dentalclinic.service.QueueService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/queue")
public class QueueController {
    private final QueueService queue;

    @GetMapping
    public List<QueueEntry> list(@RequestParam(required = false) LocalDate date) {
        return queue.getQueueByDate(date);
    }

    @PostMapping("/check-in/{appointmentId}")
    @ResponseStatus(HttpStatus.CREATED)
    public QueueEntry checkIn(@PathVariable Long appointmentId) {
        return queue.checkInAppointment(appointmentId);
    }

    @PutMapping("/{id}/start")
    public QueueEntry start(@PathVariable Long id) {
        return queue.startConsultation(id);
    }

    @PutMapping("/{id}/complete")
    public QueueEntry complete(@PathVariable Long id) {
        return queue.completeConsultation(id);
    }

    @PutMapping("/{id}/skip")
    public QueueEntry skip(@PathVariable Long id) {
        return queue.skipQueue(id);
    }

    @PutMapping("/{id}/recall")
    public QueueEntry recall(@PathVariable Long id) {
        return queue.recallQueue(id);
    }

    public QueueController(QueueService queue) {
        this.queue = queue;
    }
}
