package com.dentalclinic.service;

import com.dentalclinic.dto.PatientRequestDTO;
import com.dentalclinic.entity.Patient;
import com.dentalclinic.repository.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PatientService {
    private final PatientRepository patients;
    private final AppointmentRepository appointments;
    private final RoleRepository roles;
    private final JdbcTemplate jdbc;

    @Transactional
    public Patient registerPatient(PatientRequestDTO dto) {
        roles.lockAdminRole().orElseThrow();
        checkPhone(dto.getPhone(), null);
        return patients.save(apply(new Patient(), dto));
    }

    public List<Patient> getAllPatients() {
        return patients.findAll();
    }

    public Patient getPatientById(Long id) {
        return patients.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found."));
    }

    @Transactional
    public Patient updatePatient(Long id, PatientRequestDTO dto) {
        roles.lockAdminRole().orElseThrow();
        var patient = getPatientById(id);
        checkPhone(dto.getPhone(), id);
        return patients.save(apply(patient, dto));
    }

    private void checkPhone(String phone, Long id) {
        patients.findByPhone(phone.trim()).filter(p -> !p.getId().equals(id)).ifPresent(p -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A patient with this phone number is already registered.");
        });
    }

    private Patient apply(Patient p, PatientRequestDTO dto) {
        p.setName(dto.getName().trim());
        p.setAge(dto.getAge());
        p.setGender(dto.getGender());
        p.setPhone(dto.getPhone().trim());
        p.setAddress(dto.getAddress());
        if (dto.getHasHypertension() != null) p.setHasHypertension(dto.getHasHypertension());
        if (dto.getHasDiabetes() != null) p.setHasDiabetes(dto.getHasDiabetes());
        if (dto.getDrugAllergies() != null) p.setDrugAllergies(dto.getDrugAllergies());
        if (dto.getPastSurgeries() != null) p.setPastSurgeries(dto.getPastSurgeries());
        return p;
    }

    @Transactional
    public void deletePatient(Long id) {
        var patient = patients.findLockedById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found."));
        if (appointments.existsByPatient_Id(id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Patients with appointment history cannot be deleted.");
        if (jdbc.queryForObject("select count(*) from invoices where patient_id=?", Long.class, id) > 0
                || jdbc.queryForObject("select count(*) from medical_records where patient_id=?", Long.class, id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Patients with clinical or invoice history cannot be deleted.");
        }
        patients.delete(patient);
    }

    public List<Patient> searchPatientsByName(String name) {
        return patients.findByNameContainingIgnoreCase(name.trim());
    }

    public List<Patient> searchPatientsByPhone(String phone) {
        return patients.findByPhoneContaining(phone.trim());
    }

    public PatientService(PatientRepository patients, AppointmentRepository appointments, RoleRepository roles, JdbcTemplate jdbc) {
        this.patients = patients;
        this.appointments = appointments;
        this.roles = roles;
        this.jdbc = jdbc;
    }
}
