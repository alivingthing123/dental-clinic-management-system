package com.dentalclinic.clinical.repository;

import com.dentalclinic.clinical.entity.MedicalRecordTreatment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalRecordTreatmentRepository extends JpaRepository<MedicalRecordTreatment, Long> {
    List<MedicalRecordTreatment> findByRecordId(Long recordId);
    boolean existsByTreatmentId(Long treatmentId);
}
