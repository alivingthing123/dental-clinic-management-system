package com.dentalclinic.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "queue_entries")
public class QueueEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;
    @Column(name = "queue_number", nullable = false)
    private Integer queueNumber;
    @Column(name = "queue_status")
    private String status;
    @Column(name = "check_in_time")
    private LocalDateTime checkedInAt;

    private static String $default$status() {
        return "WAITING";
    }

    private static LocalDateTime $default$checkedInAt() {
        return LocalDateTime.now();
    }


    public static class QueueEntryBuilder {
        private Long id;
        private Appointment appointment;
        private Integer queueNumber;
        private boolean status$set;
        private String status$value;
        private boolean checkedInAt$set;
        private LocalDateTime checkedInAt$value;

        QueueEntryBuilder() {
        }

        /**
         * @return {@code this}.
         */
        public QueueEntry.QueueEntryBuilder id(Long id) {
            this.id = id;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public QueueEntry.QueueEntryBuilder appointment(Appointment appointment) {
            this.appointment = appointment;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public QueueEntry.QueueEntryBuilder queueNumber(Integer queueNumber) {
            this.queueNumber = queueNumber;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public QueueEntry.QueueEntryBuilder status(String status) {
            this.status$value = status;
            status$set = true;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public QueueEntry.QueueEntryBuilder checkedInAt(LocalDateTime checkedInAt) {
            this.checkedInAt$value = checkedInAt;
            checkedInAt$set = true;
            return this;
        }

        public QueueEntry build() {
            String status$value = this.status$value;
            if (!this.status$set) status$value = QueueEntry.$default$status();
            LocalDateTime checkedInAt$value = this.checkedInAt$value;
            if (!this.checkedInAt$set) checkedInAt$value = QueueEntry.$default$checkedInAt();
            return new QueueEntry(this.id, this.appointment, this.queueNumber, status$value, checkedInAt$value);
        }

        @Override
        public String toString() {
            return "QueueEntry.QueueEntryBuilder(id=" + this.id + ", appointment=" + this.appointment + ", queueNumber=" + this.queueNumber + ", status$value=" + this.status$value + ", checkedInAt$value=" + this.checkedInAt$value + ")";
        }
    }

    public static QueueEntry.QueueEntryBuilder builder() {
        return new QueueEntry.QueueEntryBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public Appointment getAppointment() {
        return this.appointment;
    }

    public Integer getQueueNumber() {
        return this.queueNumber;
    }

    public String getStatus() {
        return this.status;
    }

    public LocalDateTime getCheckedInAt() {
        return this.checkedInAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setAppointment(Appointment appointment) {
        this.appointment = appointment;
    }

    public void setQueueNumber(Integer queueNumber) {
        this.queueNumber = queueNumber;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setCheckedInAt(LocalDateTime checkedInAt) {
        this.checkedInAt = checkedInAt;
    }

    public QueueEntry() {
        this.status = QueueEntry.$default$status();
        this.checkedInAt = QueueEntry.$default$checkedInAt();
    }

    public QueueEntry(Long id, Appointment appointment, Integer queueNumber, String status, LocalDateTime checkedInAt) {
        this.id = id;
        this.appointment = appointment;
        this.queueNumber = queueNumber;
        this.status = status;
        this.checkedInAt = checkedInAt;
    }
}
