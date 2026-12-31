package com.dentalclinic.clinical.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record InvoiceRequest(
    @NotNull @Positive Long patientId,
    @Positive Long recordId,
    @NotBlank @Pattern(regexp = "PAID|UNPAID") String paymentStatus,
    @NotEmpty @Size(max = 50) List<@NotNull @Valid Item> items
) {
    public record Item(
        @Positive Long catalogId,
        @NotBlank @Pattern(regexp = "TREATMENT|MEDICINE|OTHER") String itemType,
        @NotBlank @Size(max = 255) String itemName,
        @NotNull @Min(1) @Max(10000) Integer quantity,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal unitPrice
    ) {}
}
