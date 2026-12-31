package com.dentalclinic.dto;

import jakarta.validation.constraints.*;

public class PatientRequestDTO {
    // Basic Patient Information
    @NotBlank(message = "Patient name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;
    @NotNull(message = "Patient age is required")
    @Min(value = 0, message = "Age cannot be negative")
    @Max(value = 120, message = "Age must not exceed 120")
    private Integer age;
    @NotBlank(message = "Gender is required")
    @Pattern(regexp = "^(Male|Female)$", message = "Gender must be Male or Female")
    private String gender;
    @NotBlank(message = "Phone number is required")
    @Size(max = 20, message = "Phone must not exceed 20 characters")
    private String phone;
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;
    // Medical History
    private Boolean hasHypertension;
    private Boolean hasDiabetes;
    private String drugAllergies;
    private String pastSurgeries;

    public String getName() {
        return this.name;
    }

    public Integer getAge() {
        return this.age;
    }

    public String getGender() {
        return this.gender;
    }

    public String getPhone() {
        return this.phone;
    }

    public String getAddress() {
        return this.address;
    }

    public Boolean getHasHypertension() {
        return this.hasHypertension;
    }

    public Boolean getHasDiabetes() {
        return this.hasDiabetes;
    }

    public String getDrugAllergies() {
        return this.drugAllergies;
    }

    public String getPastSurgeries() {
        return this.pastSurgeries;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public void setHasHypertension(Boolean hasHypertension) {
        this.hasHypertension = hasHypertension;
    }

    public void setHasDiabetes(Boolean hasDiabetes) {
        this.hasDiabetes = hasDiabetes;
    }

    public void setDrugAllergies(String drugAllergies) {
        this.drugAllergies = drugAllergies;
    }

    public void setPastSurgeries(String pastSurgeries) {
        this.pastSurgeries = pastSurgeries;
    }

    public PatientRequestDTO() {
    }

    public PatientRequestDTO(String name, Integer age, String gender, String phone, String address, Boolean hasHypertension, Boolean hasDiabetes, String drugAllergies, String pastSurgeries) {
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.phone = phone;
        this.address = address;
        this.hasHypertension = hasHypertension;
        this.hasDiabetes = hasDiabetes;
        this.drugAllergies = drugAllergies;
        this.pastSurgeries = pastSurgeries;
    }
}
