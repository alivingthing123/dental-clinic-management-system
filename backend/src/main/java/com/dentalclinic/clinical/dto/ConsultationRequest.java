package com.dentalclinic.clinical.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ConsultationRequest(
    @NotNull @Positive Long appointmentId,
    @Size(max = 10000) String treatmentNotes,
    @Size(max = 10000) String clinicalNotes,
    @NotEmpty List<@Valid DiagnosisInput> diagnoses,
    List<@Positive Long> treatmentIds,
    @Valid PrescriptionInput prescription
) {
    public record DiagnosisInput(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 10000) String description
    ) {}

    public record PrescriptionInput(
        @Size(max = 10000) String instructions,
        @NotEmpty List<@Valid Item> items
    ) {}

    public record Item(
        @NotNull @Positive Long medicineId,
        @NotBlank @Size(max = 50) String dosage,
        @NotBlank @Size(max = 50) String frequency,
        @NotBlank @Size(max = 50) String duration
    ) {}
}
