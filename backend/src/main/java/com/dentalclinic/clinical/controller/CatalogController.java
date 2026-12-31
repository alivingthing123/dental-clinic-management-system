package com.dentalclinic.clinical.controller;

import com.dentalclinic.clinical.entity.Medicine;
import com.dentalclinic.clinical.entity.Treatment;
import com.dentalclinic.clinical.repository.MedicineRepository;
import com.dentalclinic.clinical.repository.TreatmentRepository;
import com.dentalclinic.clinical.repository.MedicalRecordTreatmentRepository;
import com.dentalclinic.clinical.repository.PrescriptionItemRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('ADMIN')")
public class CatalogController {

    private final MedicineRepository medicines;
    private final TreatmentRepository treatments;
    private final MedicalRecordTreatmentRepository recordTreatments;
    private final PrescriptionItemRepository prescriptionItems;

    public CatalogController(
        MedicineRepository medicines,
        TreatmentRepository treatments,
        MedicalRecordTreatmentRepository recordTreatments,
        PrescriptionItemRepository prescriptionItems
    ) {
        this.medicines = medicines;
        this.treatments = treatments;
        this.recordTreatments = recordTreatments;
        this.prescriptionItems = prescriptionItems;
    }

    @DeleteMapping("/medicines/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteMedicine(@PathVariable Long id) {
        Medicine medicine = medicines.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));
        if (prescriptionItems.existsByMedicineId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Medicine is used in prescriptions and cannot be deleted.");
        }
        try {
            medicines.delete(medicine);
            medicines.flush();
        } catch (DataIntegrityViolationException failure) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Medicine is used by other records and cannot be deleted.", failure);
        }
    }

    @DeleteMapping("/treatments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteTreatment(@PathVariable Long id) {
        Treatment treatment = treatments.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Treatment not found"));
        if (recordTreatments.existsByTreatmentId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Treatment is used in medical records and cannot be deleted.");
        }
        try {
            treatments.delete(treatment);
            treatments.flush();
        } catch (DataIntegrityViolationException failure) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Treatment is used by other records and cannot be deleted.", failure);
        }
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> catalogError(ResponseStatusException failure) {
        return ResponseEntity.status(failure.getStatusCode()).body(
            Map.of("message", failure.getReason() == null ? "Catalog request failed." : failure.getReason())
        );
    }

    @PostMapping("/medicines")
    @ResponseStatus(HttpStatus.CREATED)
    public Medicine addMedicine(@Valid @RequestBody MedicineRequest request) {
        return saveMedicine(new Medicine(), request);
    }

    @PutMapping("/medicines/{id}")
    public Medicine editMedicine(@PathVariable Long id, @Valid @RequestBody MedicineRequest request) {
        Medicine medicine = medicines
            .findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));
        return saveMedicine(medicine, request);
    }

    private Medicine saveMedicine(Medicine medicine, MedicineRequest request) {
        medicine.setMedicineName(request.medicineName().trim());
        medicine.setDescription(request.description());
        medicine.setPrice(request.price());
        return medicines.save(medicine);
    }

    @PostMapping("/treatments")
    @ResponseStatus(HttpStatus.CREATED)
    public Treatment addTreatment(@Valid @RequestBody TreatmentRequest request) {
        return saveTreatment(new Treatment(), request);
    }

    @PutMapping("/treatments/{id}")
    public Treatment editTreatment(@PathVariable Long id, @Valid @RequestBody TreatmentRequest request) {
        Treatment treatment = treatments
            .findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Treatment not found"));
        return saveTreatment(treatment, request);
    }

    private Treatment saveTreatment(Treatment treatment, TreatmentRequest request) {
        treatment.setTreatmentName(request.treatmentName().trim());
        treatment.setPrice(request.price());
        treatment.setDurationMinutes(request.durationMinutes());
        return treatments.save(treatment);
    }

    public record MedicineRequest(
        @NotBlank @Size(max = 100) String medicineName,
        @Size(max = 255) String description,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price
    ) {}

    public record TreatmentRequest(
        @NotBlank @Size(max = 255) String treatmentName,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
        @NotNull @Min(1) Integer durationMinutes
    ) {}
}
