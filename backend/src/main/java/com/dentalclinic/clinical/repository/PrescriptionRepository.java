package com.dentalclinic.clinical.repository;

import com.dentalclinic.clinical.entity.Prescription;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByRecordId(Long recordId);
}
