package com.dentalclinic.clinical.service;

import com.dentalclinic.clinical.dto.ConsultationRequest;
import com.dentalclinic.clinical.entity.Diagnosis;
import com.dentalclinic.clinical.entity.MedicalRecord;
import com.dentalclinic.clinical.entity.MedicalRecordTreatment;
import com.dentalclinic.clinical.entity.Prescription;
import com.dentalclinic.clinical.entity.PrescriptionItem;
import com.dentalclinic.clinical.repository.DiagnosisRepository;
import com.dentalclinic.clinical.repository.MedicalRecordRepository;
import com.dentalclinic.clinical.repository.MedicalRecordTreatmentRepository;
import com.dentalclinic.clinical.repository.MedicineRepository;
import com.dentalclinic.clinical.repository.PrescriptionItemRepository;
import com.dentalclinic.clinical.repository.PrescriptionRepository;
import com.dentalclinic.clinical.repository.TreatmentRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ConsultationService {

    private final MedicalRecordRepository medicalRecords;
    private final DiagnosisRepository diagnoses;
    private final TreatmentRepository treatments;
    private final MedicalRecordTreatmentRepository recordTreatments;
    private final PrescriptionRepository prescriptions;
    private final PrescriptionItemRepository prescriptionItems;
    private final MedicineRepository medicines;
    private final JdbcTemplate jdbc;

    public ConsultationService(
        MedicalRecordRepository medicalRecords,
        DiagnosisRepository diagnoses,
        TreatmentRepository treatments,
        MedicalRecordTreatmentRepository recordTreatments,
        PrescriptionRepository prescriptions,
        PrescriptionItemRepository prescriptionItems,
        MedicineRepository medicines,
        JdbcTemplate jdbc
    ) {
        this.medicalRecords = medicalRecords;
        this.diagnoses = diagnoses;
        this.treatments = treatments;
        this.recordTreatments = recordTreatments;
        this.prescriptions = prescriptions;
        this.prescriptionItems = prescriptionItems;
        this.medicines = medicines;
        this.jdbc = jdbc;
    }

    private ResponseStatusException recordNotFound() {
        return new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Record not found or not assigned to doctor"
        );
    }

    public Long doctorId(String username) {
        String sql =
            "select s.id from staff_users s join roles r on r.id=s.role_id " +
            "where s.username=? and s.is_active=1 and upper(r.role_name)='DOCTOR'";
        List<Long> ids = jdbc.queryForList(sql, Long.class, username);
        if (ids.size() != 1) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return ids.getFirst();
    }

    @Transactional
    public Long create(String username, ConsultationRequest request) {
        Long currentDoctorId = doctorId(username);
        List<Long> patients = jdbc.queryForList(
            "select patient_id from appointments where id=? and doctor_id=? for update",
            Long.class,
            request.appointmentId(),
            currentDoctorId
        );
        if (patients.size() != 1) {
            throw recordNotFound();
        }

        Long existing = jdbc.queryForObject(
            "select count(*) from medical_records where appointment_id=?",
            Long.class,
            request.appointmentId()
        );
        if (existing != null && existing > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Consultation already exists");
        }

        MedicalRecord record = new MedicalRecord();
        record.setPatientId(patients.getFirst());
        record.setDoctorId(currentDoctorId);
        record.setAppointmentId(request.appointmentId());
        record.setRecordDate(LocalDate.now());
        record.setTreatmentNotes(request.treatmentNotes());
        record.setClinicalNotes(request.clinicalNotes());
        Long recordId = medicalRecords.save(record).getId();

        saveDiagnoses(recordId, request.diagnoses());
        saveTreatments(recordId, request.treatmentIds());
        savePrescription(recordId, request.prescription());
        return recordId;
    }

    private void saveDiagnoses(Long recordId, List<ConsultationRequest.DiagnosisInput> inputs) {
        for (ConsultationRequest.DiagnosisInput input : inputs) {
            Diagnosis diagnosis = new Diagnosis();
            diagnosis.setRecordId(recordId);
            diagnosis.setDiagnosisName(input.name());
            diagnosis.setDescription(input.description());
            diagnoses.save(diagnosis);
        }
    }

    private void saveTreatments(Long recordId, List<Long> treatmentIds) {
        if (treatmentIds == null) {
            return;
        }
        for (Long treatmentId : new LinkedHashSet<>(treatmentIds)) {
            if (!treatments.existsById(treatmentId)) {
                throw recordNotFound();
            }
            MedicalRecordTreatment link = new MedicalRecordTreatment();
            link.setRecordId(recordId);
            link.setTreatmentId(treatmentId);
            recordTreatments.save(link);
        }
    }

    private void savePrescription(Long recordId, ConsultationRequest.PrescriptionInput input) {
        if (input == null) {
            return;
        }
        Prescription prescription = new Prescription();
        prescription.setRecordId(recordId);
        prescription.setPrescribedDate(LocalDate.now());
        prescription.setInstructions(input.instructions());
        Long prescriptionId = prescriptions.save(prescription).getId();
        for (ConsultationRequest.Item inputItem : input.items()) {
            if (!medicines.existsById(inputItem.medicineId())) {
                throw recordNotFound();
            }
            PrescriptionItem item = new PrescriptionItem();
            item.setPrescriptionId(prescriptionId);
            item.setMedicineId(inputItem.medicineId());
            item.setDosage(inputItem.dosage());
            item.setFrequency(inputItem.frequency());
            item.setDuration(inputItem.duration());
            prescriptionItems.save(item);
        }
    }

    @Transactional(readOnly = true)
    public List<MedicalRecord> records(String username) {
        return medicalRecords.findByDoctorIdOrderByRecordDateDescIdDesc(doctorId(username));
    }

    @Transactional(readOnly = true)
    public List<MedicalRecord> history(String username, Long patientId) {
        return medicalRecords.findByPatientIdAndDoctorIdOrderByRecordDateDesc(patientId, doctorId(username));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(String username, Long recordId) {
        Long currentDoctorId = doctorId(username);
        MedicalRecord record = medicalRecords
            .findById(recordId)
            .filter(value -> Objects.equals(value.getDoctorId(), currentDoctorId))
            .orElseThrow(this::recordNotFound);

        List<Map<String, Object>> prescriptionDetails = new ArrayList<>();
        for (Prescription prescription : prescriptions.findByRecordId(recordId)) {
            prescriptionDetails.add(
                Map.of(
                    "prescription",
                    prescription,
                    "items",
                    prescriptionItems.findByPrescriptionId(prescription.getId())
                )
            );
        }
        return Map.of(
            "record",
            record,
            "diagnoses",
            diagnoses.findByRecordId(recordId),
            "treatments",
            recordTreatments.findByRecordId(recordId),
            "prescriptions",
            prescriptionDetails
        );
    }
}
