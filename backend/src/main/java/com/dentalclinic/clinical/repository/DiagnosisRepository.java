package com.dentalclinic.clinical.repository;

import com.dentalclinic.clinical.entity.Diagnosis;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiagnosisRepository extends JpaRepository<Diagnosis, Long> {
    List<Diagnosis> findByRecordId(Long recordId);
}
