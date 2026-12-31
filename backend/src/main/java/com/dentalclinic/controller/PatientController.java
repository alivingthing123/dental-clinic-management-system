package com.dentalclinic.controller;

import com.dentalclinic.dto.PatientRequestDTO; // ညီဆောက်ထားတဲ့ DTO ကို import လုပ်ရန်
import com.dentalclinic.entity.Patient;
import com.dentalclinic.service.PatientService;

import jakarta.validation.Valid; // Validation အတွက်
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    @Autowired
    private PatientService patientService;

    // POST: Register new patient (PatientRequestDTO နှင့် Validation ကို အသုံးပြုထားသည်)
    @PostMapping("/register")
    public ResponseEntity<Patient> registerPatient(@Valid @RequestBody PatientRequestDTO patientRequestDTO) {
        Patient savedPatient = patientService.registerPatient(patientRequestDTO);
        return ResponseEntity.ok(savedPatient);
    }

    // GET All patients
    @GetMapping
    public ResponseEntity<List<Patient>> getAllPatients() {
        List<Patient> patients = patientService.getAllPatients();
        return ResponseEntity.ok(patients);
    }

    // GET patient by id 
    @GetMapping("/{id}")
    public ResponseEntity<Patient> getPatientById(@PathVariable Long id) {
        Patient patient = patientService.getPatientById(id);
        return ResponseEntity.ok(patient);
    }

    // PUT: Update patient by ID
    @PutMapping("/{id}")
    public ResponseEntity<Patient> updatePatient(@PathVariable Long id, @Valid @RequestBody PatientRequestDTO patientRequestDTO) {
        Patient updatedPatient = patientService.updatePatient(id, patientRequestDTO);
        return ResponseEntity.ok(updatedPatient);
    }

    // DELETE: Delete patient by ID
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deletePatient(@PathVariable Long id) {
        patientService.deletePatient(id);
        return ResponseEntity.ok("Patient deleted successfully with ID: " + id);
    }

    // GET: Search patients by name
    @GetMapping("/search/name")
    public ResponseEntity<List<Patient>> searchPatientsByName(@RequestParam String query) {
        List<Patient> patients = patientService.searchPatientsByName(query);
        return ResponseEntity.ok(patients);
    }

    // GET: Search patients by phone
    @GetMapping("/search/phone")
    public ResponseEntity<List<Patient>> searchPatientsByPhone(@RequestParam String query) {
        List<Patient> patients = patientService.searchPatientsByPhone(query);
        return ResponseEntity.ok(patients);
    }
}
