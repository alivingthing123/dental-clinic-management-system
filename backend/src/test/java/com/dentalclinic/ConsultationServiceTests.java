package com.dentalclinic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dentalclinic.clinical.dto.ConsultationRequest;
import com.dentalclinic.clinical.entity.MedicalRecord;
import com.dentalclinic.clinical.repository.DiagnosisRepository;
import com.dentalclinic.clinical.repository.MedicalRecordRepository;
import com.dentalclinic.clinical.repository.MedicalRecordTreatmentRepository;
import com.dentalclinic.clinical.repository.MedicineRepository;
import com.dentalclinic.clinical.repository.PrescriptionItemRepository;
import com.dentalclinic.clinical.repository.PrescriptionRepository;
import com.dentalclinic.clinical.repository.TreatmentRepository;
import com.dentalclinic.clinical.service.ConsultationService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ConsultationServiceTests {

    @Mock
    private MedicalRecordRepository medicalRecords;

    @Mock
    private DiagnosisRepository diagnoses;

    @Mock
    private TreatmentRepository treatments;

    @Mock
    private MedicalRecordTreatmentRepository recordTreatments;

    @Mock
    private PrescriptionRepository prescriptions;

    @Mock
    private PrescriptionItemRepository prescriptionItems;

    @Mock
    private MedicineRepository medicines;

    @Mock
    private JdbcTemplate jdbc;

    @InjectMocks
    private ConsultationService consultations;

    @Test
    void savesAnAssignedAppointmentAndDeduplicatesTreatments() {
        mockDoctor();
        when(jdbc.queryForList(contains("for update"), eq(Long.class), eq(11L), eq(7L))).thenReturn(
            List.of(3L)
        );
        when(jdbc.queryForObject(anyString(), eq(Long.class), eq(11L))).thenReturn(0L);
        when(treatments.existsById(5L)).thenReturn(true);
        when(medicalRecords.save(any(MedicalRecord.class))).thenAnswer(invocation -> {
            MedicalRecord record = invocation.getArgument(0);
            assertEquals(3L, record.getPatientId());
            assertEquals(7L, record.getDoctorId());
            assertEquals(11L, record.getAppointmentId());
            record.setId(42L);
            return record;
        });

        assertEquals(42L, consultations.create("doctor", request()));
        verify(diagnoses).save(any());
        verify(recordTreatments).save(any());
        verify(prescriptions, never()).save(any());
    }

    @Test
    void rejectsDuplicateConsultationsBeforeSaving() {
        mockDoctor();
        when(jdbc.queryForList(contains("for update"), eq(Long.class), eq(11L), eq(7L))).thenReturn(
            List.of(3L)
        );
        when(jdbc.queryForObject(anyString(), eq(Long.class), eq(11L))).thenReturn(1L);

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
            consultations.create("doctor", request())
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(medicalRecords, never()).save(any());
    }

    @Test
    void rejectsAppointmentsAssignedToAnotherDoctor() {
        mockDoctor();
        when(jdbc.queryForList(contains("for update"), eq(Long.class), eq(11L), eq(7L))).thenReturn(
            List.of()
        );

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
            consultations.create("doctor", request())
        );

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(medicalRecords, never()).save(any());
    }

    private void mockDoctor() {
        when(jdbc.queryForList(anyString(), eq(Long.class), eq("doctor"))).thenReturn(List.of(7L));
    }

    @Test
    void listsOnlyRecordsAssignedToTheCurrentDoctor() {
        mockDoctor();
        MedicalRecord record = new MedicalRecord();
        record.setId(42L);
        record.setDoctorId(7L);
        when(medicalRecords.findByDoctorIdOrderByRecordDateDescIdDesc(7L)).thenReturn(List.of(record));

        assertEquals(List.of(record), consultations.records("doctor"));
        verify(medicalRecords).findByDoctorIdOrderByRecordDateDescIdDesc(7L);
    }

    @Test
    void missingOrInactiveDoctorsCannotListRecords() {
        when(jdbc.queryForList(anyString(), eq(Long.class), eq("missing"))).thenReturn(List.of());
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
            consultations.records("missing")
        );
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(medicalRecords, never()).findByDoctorIdOrderByRecordDateDescIdDesc(any());
    }

    @Test
    void doctorCannotOpenAnotherDoctorsRecord() {
        mockDoctor();
        MedicalRecord record = new MedicalRecord();
        record.setDoctorId(99L);
        when(medicalRecords.findById(42L)).thenReturn(java.util.Optional.of(record));
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
            consultations.detail("doctor", 42L)
        );
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(diagnoses, never()).findByRecordId(any());
    }

    private ConsultationRequest request() {
        return new ConsultationRequest(
            11L,
            "Treatment notes",
            "Clinical notes",
            List.of(new ConsultationRequest.DiagnosisInput("Tooth decay", "Review needed")),
            List.of(5L, 5L),
            null
        );
    }
}
