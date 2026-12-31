package com.dentalclinic.clinical.repository;

import com.dentalclinic.clinical.entity.MedicalRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByDoctorIdOrderByRecordDateDescIdDesc(Long doctorId);
    List<MedicalRecord> findByPatientIdAndDoctorIdOrderByRecordDateDesc(Long patientId, Long doctorId);
}
