package com.dentalclinic.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "patients")
public class Patient {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // Basic Information
    @Column(nullable = false, length = 100)
    private String name;
    @Column(nullable = false)
    private Integer age;
    @Column(nullable = false, length = 10)
    private String gender;
    @Column(nullable = false, length = 20)
    private String phone;
    @Column(columnDefinition = "TEXT")
    private String address;
    // Medical History
    @Column(name = "has_hypertension", nullable = false)
    private Boolean hasHypertension;
    @Column(name = "has_diabetes", nullable = false)
    private Boolean hasDiabetes;
    @Column(name = "drug_allergies", columnDefinition = "TEXT")
    private String drugAllergies;
    @Column(name = "past_surgeries", columnDefinition = "TEXT")
    private String pastSurgeries;
    // Created Date
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    // Automatically set createdAt before saving
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.hasHypertension == null) {
            this.hasHypertension = false;
        }
        if (this.hasDiabetes == null) {
            this.hasDiabetes = false;
        }
    }

    private static Boolean $default$hasHypertension() {
        return false;
    }

    private static Boolean $default$hasDiabetes() {
        return false;
    }


    public static class PatientBuilder {
        private Long id;
        private String name;
        private Integer age;
        private String gender;
        private String phone;
        private String address;
        private boolean hasHypertension$set;
        private Boolean hasHypertension$value;
        private boolean hasDiabetes$set;
        private Boolean hasDiabetes$value;
        private String drugAllergies;
        private String pastSurgeries;
        private LocalDateTime createdAt;

        PatientBuilder() {
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder id(Long id) {
            this.id = id;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder age(Integer age) {
            this.age = age;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder gender(String gender) {
            this.gender = gender;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder phone(String phone) {
            this.phone = phone;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder address(String address) {
            this.address = address;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder hasHypertension(Boolean hasHypertension) {
            this.hasHypertension$value = hasHypertension;
            hasHypertension$set = true;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder hasDiabetes(Boolean hasDiabetes) {
            this.hasDiabetes$value = hasDiabetes;
            hasDiabetes$set = true;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder drugAllergies(String drugAllergies) {
            this.drugAllergies = drugAllergies;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder pastSurgeries(String pastSurgeries) {
            this.pastSurgeries = pastSurgeries;
            return this;
        }

        /**
         * @return {@code this}.
         */
        public Patient.PatientBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Patient build() {
            Boolean hasHypertension$value = this.hasHypertension$value;
            if (!this.hasHypertension$set) hasHypertension$value = Patient.$default$hasHypertension();
            Boolean hasDiabetes$value = this.hasDiabetes$value;
            if (!this.hasDiabetes$set) hasDiabetes$value = Patient.$default$hasDiabetes();
            return new Patient(this.id, this.name, this.age, this.gender, this.phone, this.address, hasHypertension$value, hasDiabetes$value, this.drugAllergies, this.pastSurgeries, this.createdAt);
        }

        @Override
        public String toString() {
            return "Patient.PatientBuilder(id=" + this.id + ", name=" + this.name + ", age=" + this.age + ", gender=" + this.gender + ", phone=" + this.phone + ", address=" + this.address + ", hasHypertension$value=" + this.hasHypertension$value + ", hasDiabetes$value=" + this.hasDiabetes$value + ", drugAllergies=" + this.drugAllergies + ", pastSurgeries=" + this.pastSurgeries + ", createdAt=" + this.createdAt + ")";
        }
    }

    public static Patient.PatientBuilder builder() {
        return new Patient.PatientBuilder();
    }

    public Long getId() {
        return this.id;
    }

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

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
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

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Patient() {
        this.hasHypertension = Patient.$default$hasHypertension();
        this.hasDiabetes = Patient.$default$hasDiabetes();
    }

    public Patient(Long id, String name, Integer age, String gender, String phone, String address, Boolean hasHypertension, Boolean hasDiabetes, String drugAllergies, String pastSurgeries, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.phone = phone;
        this.address = address;
        this.hasHypertension = hasHypertension;
        this.hasDiabetes = hasDiabetes;
        this.drugAllergies = drugAllergies;
        this.pastSurgeries = pastSurgeries;
        this.createdAt = createdAt;
    }
}
