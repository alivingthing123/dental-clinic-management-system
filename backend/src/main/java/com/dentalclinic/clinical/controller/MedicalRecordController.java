package com.dentalclinic.clinical.controller;

import com.dentalclinic.clinical.dto.ConsultationRequest;
import com.dentalclinic.clinical.entity.MedicalRecord;
import com.dentalclinic.clinical.entity.Medicine;
import com.dentalclinic.clinical.entity.Treatment;
import com.dentalclinic.clinical.repository.MedicineRepository;
import com.dentalclinic.clinical.repository.TreatmentRepository;
import com.dentalclinic.clinical.service.ConsultationService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MedicalRecordController {

    private final ConsultationService consultations;
    private final TreatmentRepository treatments;
    private final MedicineRepository medicines;

    public MedicalRecordController(
        ConsultationService consultations,
        TreatmentRepository treatments,
        MedicineRepository medicines
    ) {
        this.consultations = consultations;
        this.treatments = treatments;
        this.medicines = medicines;
    }

    @PreAuthorize("hasRole('DOCTOR')")
    @GetMapping("/medical-records")
    public List<MedicalRecord> records(Principal principal) {
        return consultations.records(principal.getName());
    }

    @PreAuthorize("hasRole('DOCTOR')")
    @PostMapping("/medical-records")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> create(Principal principal, @Valid @RequestBody ConsultationRequest request) {
        return Map.of("id", consultations.create(principal.getName(), request));
    }

    @PreAuthorize("hasRole('DOCTOR')")
    @GetMapping("/patients/{id}/medical-records")
    public List<MedicalRecord> history(Principal principal, @PathVariable Long id) {
        return consultations.history(principal.getName(), id);
    }

    @PreAuthorize("hasRole('DOCTOR')")
    @GetMapping("/medical-records/{id}")
    public Map<String, Object> detail(Principal principal, @PathVariable Long id) {
        return consultations.detail(principal.getName(), id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'RECEPTIONIST')")
    @GetMapping("/treatments")
    public List<Treatment> treatments() {
        return treatments.findAll();
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'RECEPTIONIST')")
    @GetMapping("/medicines")
    public List<Medicine> medicines() {
        return medicines.findAll();
    }
}