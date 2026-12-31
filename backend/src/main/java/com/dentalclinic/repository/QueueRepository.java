
package com.dentalclinic.repository;

import com.dentalclinic.entity.QueueEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QueueRepository extends JpaRepository<QueueEntry, Long> {
    List<QueueEntry> findByCheckedInAtGreaterThanEqualAndCheckedInAtLessThanOrderByQueueNumberAsc(LocalDateTime start, LocalDateTime end);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from QueueEntry q where q.id = :id")
    Optional<QueueEntry> findLockedById(@Param("id") Long id);

    boolean existsByAppointment_Id(Long appointmentId);

    Optional<QueueEntry> findByAppointment_Id(Long appointmentId);

    List<QueueEntry> findByStatusOrderByCheckedInAtAsc(String status);

    List<QueueEntry> findAllByOrderByCheckedInAtAsc();
}
