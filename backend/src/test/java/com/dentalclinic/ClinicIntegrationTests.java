package com.dentalclinic;

import com.dentalclinic.repository.*;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClinicIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired QueueRepository queue;
    @Autowired AppointmentRepository appointments;
    @Autowired PatientRepository patients;
    @Autowired StaffUserRepository staff;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    MockHttpSession admin;
    static final String ACCOUNT = """
        {"username":"admin","password":"AdminPass123!","name":"Clinic Admin","email":"admin@example.test","phoneNumber":"091111111"}
        """;

    @BeforeEach
    void prepare() throws Exception {
        for (String table : java.util.List.of("invoice_items", "invoices", "prescription_items", "prescriptions",
                "medical_record_treatment", "diagnoses", "medical_records", "medicines", "treatments")) {
            jdbc.update("delete from " + table);
        }
        queue.deleteAll(); appointments.deleteAll(); patients.deleteAll(); staff.deleteAll();
        var result = mvc.perform(post("/api/auth/setup").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(ACCOUNT))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.password").doesNotExist()).andReturn();
        admin = (MockHttpSession) result.getRequest().getSession(false);
    }
    ResultActions send(MockHttpServletRequestBuilder request, MockHttpSession session, String body) throws Exception {
        return mvc.perform(request.session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body));
    }
    long id(ResultActions result) throws Exception { return JsonPath.parse(result.andReturn().getResponse().getContentAsString()).read("$.id", Long.class); }
    long patient(String name, String phone) throws Exception {
        return id(send(post("/api/patients/register"), admin, """
            {"name":"%s","age":32,"gender":"Female","phone":"%s","hasDiabetes":true,"drugAllergies":"Penicillin"}
            """.formatted(name, phone)).andExpect(status().isOk()));
    }
    long staff(String username, String role) throws Exception {
        return id(send(post("/api/staff"), admin, """
            {"role":"%s","account":{"username":"%s","password":"StaffPass123!","name":"%s","email":"%s@example.test"}}
            """.formatted(role, username, username, username)).andExpect(status().isCreated()).andExpect(jsonPath("$.password").doesNotExist()));
    }
    MockHttpSession login(String username, String password) throws Exception {
        var result = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
    String appointment(long patient, Long doctor, LocalDate day, String time, String end) {
        return """
            {"patient":{"id":%d},"doctor":%s,"appointmentDate":"%s","appointmentTime":"%s","endTime":"%s","reason":"Checkup"}
            """.formatted(patient, doctor == null ? "null" : "{\"id\":" + doctor + "}", day, time, end);
    }
    long book(long patient, Long doctor, LocalDate day, String time, String end) throws Exception {
        return id(send(post("/api/appointments"), admin, appointment(patient, doctor, day, time, end)).andExpect(status().isCreated()));
    }
    void confirm(long appointment) throws Exception {
        send(put("/api/appointments/" + appointment + "/confirm"), admin, "").andExpect(status().isOk());
    }

    @Test void sharedAccountsSupportBookingClinicalRecordsPrescriptionsAndBilling() throws Exception {
        long doctor = staff("unifieddoctor", "DOCTOR");
        staff("otherdoctor", "DOCTOR");
        staff("reception", "RECEPTIONIST");
        var doctorSession = login("unifieddoctor", "StaffPass123!");
        var otherDoctorSession = login("otherdoctor", "StaffPass123!");
        var reception = login("reception", "StaffPass123!");
        long patient = patient("Unified Patient", "099123456");
        long treatment = id(send(post("/api/treatments"), admin, """
            {"treatmentName":"Filling","price":50000,"durationMinutes":30}
            """).andExpect(status().isCreated()));
        long medicine = id(send(post("/api/medicines"), admin, """
            {"medicineName":"Medicine A","description":"Test medicine","price":1500}
            """).andExpect(status().isCreated()));
        long appointment = book(patient, doctor, LocalDate.now().plusDays(1), "10:00:00", "11:00:00");
        confirm(appointment);
        String body = """
            {"appointmentId":%d,"diagnoses":[{"name":"Tooth decay","description":"Review needed"}],
             "treatmentIds":[%d],"treatmentNotes":"Completed filling","clinicalNotes":"Review in one week",
             "prescription":{"instructions":"Follow instructions","items":[{"medicineId":%d,
             "dosage":"One tablet","frequency":"Twice daily","duration":"Three days"}]}}
            """.formatted(appointment, treatment, medicine);
        send(post("/api/medical-records"), otherDoctorSession, body).andExpect(status().isNotFound());
        send(post("/api/medical-records"), reception, body).andExpect(status().isForbidden());
        long record = id(send(post("/api/medical-records"), doctorSession, body).andExpect(status().isCreated()));
        send(post("/api/medical-records"), doctorSession, body).andExpect(status().isConflict());
        mvc.perform(get("/api/medical-records").session(doctorSession)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].appointmentId").value(appointment));
        mvc.perform(get("/api/medical-records").session(otherDoctorSession)).andExpect(content().json("[]"));
        mvc.perform(get("/api/medical-records/" + record).session(otherDoctorSession)).andExpect(status().isNotFound());
        mvc.perform(get("/api/medical-records/" + record).session(doctorSession))
            .andExpect(status().isOk()).andExpect(jsonPath("$.prescriptions[0].items[0].medicineId").value(medicine));
        mvc.perform(get("/api/patients/" + patient + "/medical-records").session(doctorSession))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(record));
        mvc.perform(get("/api/medical-records").session(admin)).andExpect(status().isForbidden());
        String invoice = """
            {"patientId":%d,"recordId":%d,"paymentStatus":"PAID","items":[
             {"itemType":"TREATMENT","catalogId":%d,"itemName":"Filling","quantity":1,"unitPrice":50000},
             {"itemType":"MEDICINE","catalogId":%d,"itemName":"Medicine A","quantity":2,"unitPrice":1500}]}
            """.formatted(patient, record, treatment, medicine);
        send(post("/api/invoices"), doctorSession, invoice).andExpect(status().isForbidden());
        long invoiceId = id(send(post("/api/invoices"), admin, invoice).andExpect(status().isCreated())
            .andExpect(jsonPath("$.totalAmount").value(53000)));
        mvc.perform(get("/api/invoices/" + invoiceId + "/items").session(admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/invoices/patients").session(admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(patient));
        mvc.perform(get("/api/invoices/records").session(admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(record));
        send(delete("/api/treatments/" + treatment), admin, "").andExpect(status().isConflict());
        send(delete("/api/medicines/" + medicine), admin, "").andExpect(status().isConflict());
        send(delete("/api/appointments/" + appointment), admin, "").andExpect(status().isConflict());
        send(delete("/api/patients/" + patient), admin, "").andExpect(status().isConflict());
    }

    @Test void invoicesWithoutAppointmentsStillProtectTheirPatient() throws Exception {
        long patient = patient("Invoice Patient", "099888");
        send(post("/api/invoices"), admin, """
            {"patientId":%d,"paymentStatus":"UNPAID","items":[
             {"itemType":"OTHER","itemName":"Consultation fee","quantity":1,"unitPrice":5000}]}
            """.formatted(patient)).andExpect(status().isCreated());
        send(delete("/api/patients/" + patient), admin, "").andExpect(status().isConflict());
    }

    @Test void catalogDeletionAndPermissionsUseTheSharedSession() throws Exception {
        staff("catalogdoctor", "DOCTOR");
        var doctor = login("catalogdoctor", "StaffPass123!");
        long medicine = id(send(post("/api/medicines"), admin, """
            {"medicineName":"Unused","price":2000}
            """).andExpect(status().isCreated()));
        mvc.perform(get("/api/medicines").session(doctor)).andExpect(status().isOk());
        send(delete("/api/medicines/" + medicine), doctor, "").andExpect(status().isForbidden());
        send(delete("/api/medicines/" + medicine), admin, "").andExpect(status().isNoContent());
        send(delete("/api/medicines/" + medicine), admin, "").andExpect(status().isNotFound());
        mvc.perform(get("/api/invoices").session(doctor)).andExpect(status().isForbidden());
    }

    @Test void doctorCanAcceptMultiplePatientsAndCompleteThemIndependently() throws Exception {
        long doctorId = staff("multipatientdoctor", "DOCTOR");
        staff("anotherdoctor", "DOCTOR");
        var doctor = login("multipatientdoctor", "StaffPass123!");
        var otherDoctor = login("anotherdoctor", "StaffPass123!");
        var entries = new java.util.ArrayList<Long>();

        for (int index = 0; index < 3; index++) {
            long patientId = patient("Queue Patient " + index, "099800" + index);
            var appointment = appointments.save(com.dentalclinic.entity.Appointment.builder()
                .patient(patients.findById(patientId).orElseThrow())
                .doctor(staff.findById(doctorId).orElseThrow())
                .appointmentDate(LocalDate.now())
                .appointmentTime(LocalTime.of(9 + index, 0))
                .endTime(LocalTime.of(9 + index, 30))
                .status("CONFIRMED")
                .build());
            entries.add(id(send(post("/api/queue/check-in/" + appointment.getId()), admin, "")
                .andExpect(status().isCreated())));
        }

        send(put("/api/queue/" + entries.get(0) + "/start"), doctor, "")
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        send(put("/api/queue/" + entries.get(1) + "/start"), doctor, "")
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        assertThat(queue.findById(entries.get(0)).orElseThrow().getStatus()).isEqualTo("IN_PROGRESS");
        assertThat(queue.findById(entries.get(1)).orElseThrow().getStatus()).isEqualTo("IN_PROGRESS");

        send(put("/api/queue/" + entries.get(1) + "/start"), doctor, "")
            .andExpect(status().isConflict());
        send(put("/api/queue/" + entries.get(1) + "/complete"), otherDoctor, "")
            .andExpect(status().isForbidden());
        send(put("/api/queue/" + entries.get(0) + "/complete"), doctor, "")
            .andExpect(status().isOk()).andExpect(jsonPath("$.appointment.status").value("COMPLETED"));
        var second = queue.findById(entries.get(1)).orElseThrow();
        assertThat(second.getStatus()).isEqualTo("IN_PROGRESS");
        assertThat(second.getAppointment().getStatus()).isEqualTo("CONFIRMED");

        send(put("/api/queue/" + entries.get(2) + "/start"), otherDoctor, "")
            .andExpect(status().isForbidden());
        send(put("/api/queue/" + entries.get(2) + "/start"), doctor, "")
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        for (int index = 1; index < 3; index++) {
            send(put("/api/queue/" + entries.get(index) + "/complete"), doctor, "")
                .andExpect(status().isOk()).andExpect(jsonPath("$.appointment.status").value("COMPLETED"));
        }
        for (long entryId : entries) {
            assertThat(queue.findById(entryId).orElseThrow().getStatus()).isEqualTo("COMPLETED");
        }
    }


    @Test void authenticationSetupLogoutAndCsrf() throws Exception {
        mvc.perform(get("/api/patients")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/status")).andExpect(jsonPath("$.setupRequired").value(false));
        send(post("/api/auth/setup"), admin, ACCOUNT).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/logout").session(admin)).andExpect(status().isForbidden());
        var csrfResult = mvc.perform(get("/api/auth/csrf").session(admin)).andExpect(status().isOk()).andReturn();
        String token = JsonPath.parse(csrfResult.getResponse().getContentAsString()).read("$.token");
        mvc.perform(post("/api/auth/logout").session(admin).header("X-CSRF-TOKEN", token)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
            .andExpect(status().isUnauthorized());
        var session = login("ADMIN", "AdminPass123!");
        mvc.perform(get("/api/auth/me").session(session)).andExpect(jsonPath("$.role.roleName").value("ADMIN"));
    }
    @Test void publicRegistrationRequiresActivationAndCannotChooseAdmin() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
            {"username":"request","password":"StaffPass123!","name":"New Staff","role":"ADMIN"}
            """)).andExpect(status().isCreated());
        var requested = staff.findByUsername("request").orElseThrow();
        assertThat(requested.getRole().getRoleName()).isEqualTo("RECEPTIONIST");
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"request\",\"password\":\"StaffPass123!\"}"))
            .andExpect(status().isForbidden());
        send(put("/api/staff/" + requested.getId()), admin, "{\"name\":\"New Staff\",\"role\":\"RECEPTIONIST\",\"isActive\":true}")
            .andExpect(status().isOk());
        var receptionist = login("request", "StaffPass123!");
        mvc.perform(get("/api/staff").session(receptionist)).andExpect(status().isForbidden());
        send(post("/api/staff"), receptionist, "{}").andExpect(status().isForbidden());
    }
    @Test void adminCanResetOtherStaffPasswordsAndKeepThemWhenOmitted() throws Exception {
        for (String role : java.util.List.of("DOCTOR", "RECEPTIONIST", "ADMIN")) {
            String username = role.toLowerCase(java.util.Locale.ROOT) + "reset";
            long member = staff(username, role);
            String update = """
                {"name":"Updated Member","role":"%s","isActive":true,"newPassword":"ResetPass123!"}
                """.formatted(role);
            send(put("/api/staff/" + member), admin, update)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.newPassword").doesNotExist());
            assertThat(staff.findById(member).orElseThrow().getPassword()).isNotEqualTo("ResetPass123!");
            send(post("/api/auth/login"), new MockHttpSession(), """
                {"username":"%s","password":"StaffPass123!"}
                """.formatted(username)).andExpect(status().isUnauthorized());
            login(username, "ResetPass123!");
            send(put("/api/staff/" + member), admin, """
                {"name":"Updated Again","role":"%s","isActive":true}
                """.formatted(role)).andExpect(status().isOk());
            login(username, "ResetPass123!");
        }
    }

    @Test void staffPasswordResetRejectsInvalidPasswordsAndUnauthorizedRequests() throws Exception {
        long member = staff("doctorreset", "DOCTOR");
        staff("receptionreset", "RECEPTIONIST");
        String update = """
            {"name":"Updated Member","role":"DOCTOR","isActive":true,"newPassword":"%s"}
            """;
        for (String password : java.util.List.of("", "short", "        ", "a".repeat(73))) {
            send(put("/api/staff/" + member), admin, update.formatted(password))
                .andExpect(status().isBadRequest());
        }
        assertThat(staff.findById(member).orElseThrow().getName()).isEqualTo("doctorreset");
        login("doctorreset", "StaffPass123!");
        for (String username : java.util.List.of("doctorreset", "receptionreset")) {
            var session = login(username, "StaffPass123!");
            send(put("/api/staff/" + member), session, update.formatted("ResetPass123!"))
                .andExpect(status().isForbidden());
        }
        send(put("/api/staff/" + member), new MockHttpSession(), update.formatted("ResetPass123!"))
            .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/staff/" + member).session(admin).contentType(MediaType.APPLICATION_JSON)
            .content(update.formatted("ResetPass123!"))).andExpect(status().isForbidden());
        long adminId = staff.findByUsername("admin").orElseThrow().getId();
        send(put("/api/staff/" + adminId), admin, """
            {"name":"Admin","role":"ADMIN","isActive":true,"newPassword":"ResetPass123!"}
            """).andExpect(status().isBadRequest());
        send(put("/api/staff/999999"), admin, update.formatted("ResetPass123!"))
            .andExpect(status().isNotFound());
    }

    @Test void adminCanRenameStaffWithoutBreakingSessionsOrPasswords() throws Exception {
        long member = staff("oldname", "DOCTOR");
        var session = login("oldname", "StaffPass123!");
        send(put("/api/staff/" + member), admin, """
            {"name":"Doctor","role":"DOCTOR","isActive":true,"username":"Doctor.New"}
            """).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("doctor.new"));
        mvc.perform(get("/api/auth/me").session(session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("doctor.new"));
        login("DOCTOR.NEW", "StaffPass123!");
        send(post("/api/auth/login"), new MockHttpSession(), """
            {"username":"oldname","password":"StaffPass123!"}
            """).andExpect(status().isUnauthorized());
        send(put("/api/staff/" + member), admin, """
            {"name":"Doctor","role":"DOCTOR","isActive":true,"username":"Doctor.New","newPassword":"NewPass123!"}
            """).andExpect(status().isOk());
        login("doctor.new", "NewPass123!");
    }

    @Test void usernameEditsRejectInvalidDuplicatesAndNonAdmins() throws Exception {
        long member = staff("doctorname", "DOCTOR");
        String update = """
            {"name":"Changed","role":"DOCTOR","isActive":true,"username":"%s"}
            """;
        for (String username : java.util.List.of("", "ab", "bad name", "user@name", "x".repeat(51))) {
            send(put("/api/staff/" + member), admin, update.formatted(username))
                .andExpect(status().isBadRequest());
        }
        send(put("/api/staff/" + member), admin, update.formatted("ADMIN"))
            .andExpect(status().isConflict());
        assertThat(staff.findById(member).orElseThrow().getUsername()).isEqualTo("doctorname");
        assertThat(staff.findById(member).orElseThrow().getName()).isEqualTo("doctorname");
        var doctor = login("doctorname", "StaffPass123!");
        send(put("/api/staff/" + member), doctor, update.formatted("newname"))
            .andExpect(status().isForbidden());
        send(put("/api/staff/" + member), new MockHttpSession(), update.formatted("newname"))
            .andExpect(status().isUnauthorized());
    }

    @Test void adminCanRenameSelfWhileKeepingAccountProtections() throws Exception {
        long adminId = staff.findByUsername("admin").orElseThrow().getId();
        send(put("/api/staff/" + adminId), admin, """
            {"name":"Admin","role":"DOCTOR","isActive":true,"username":"newadmin"}
            """).andExpect(status().isConflict());
        send(put("/api/staff/" + adminId), admin, """
            {"name":"Admin","role":"ADMIN","isActive":false,"username":"newadmin"}
            """).andExpect(status().isConflict());
        send(put("/api/staff/" + adminId), admin, """
            {"name":"Admin","role":"ADMIN","isActive":true,"username":"newadmin","newPassword":"NewPass123!"}
            """).andExpect(status().isBadRequest());
        send(put("/api/staff/" + adminId), admin, """
            {"name":"Admin","role":"ADMIN","isActive":true,"username":"newadmin"}
            """).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").session(admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("newadmin"));
        mvc.perform(get("/api/staff").session(admin)).andExpect(status().isOk());
        login("newadmin", "AdminPass123!");
    }

    @Test void adminCanDeleteUnusedStaffAccountsAndDeletedSessionsLoseAccess() throws Exception {
        for (String role : java.util.List.of("DOCTOR", "RECEPTIONIST", "ADMIN")) {
            String username = "delete" + role.toLowerCase(java.util.Locale.ROOT);
            long member = staff(username, role);
            var session = login(username, "StaffPass123!");
            send(delete("/api/staff/" + member), admin, "")
                .andExpect(status().isNoContent()).andExpect(content().string(""));
            assertThat(staff.findById(member)).isEmpty();
            mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
            send(post("/api/auth/login"), new MockHttpSession(), """
                {"username":"%s","password":"StaffPass123!"}
                """.formatted(username)).andExpect(status().isUnauthorized());
        }
        long inactive = staff("inactive", "RECEPTIONIST");
        send(put("/api/staff/" + inactive), admin, """
            {"name":"Inactive","role":"RECEPTIONIST","isActive":false}
            """).andExpect(status().isOk());
        send(delete("/api/staff/" + inactive), admin, "").andExpect(status().isNoContent());
        assertThat(staff.countByRole_RoleNameAndIsActiveTrue("ADMIN")).isEqualTo(1);
    }

    @Test void accountDeletionRequiresAdminAndCsrfAndRejectsSelfOrMissingAccounts() throws Exception {
        long member = staff("deletemember", "DOCTOR");
        staff("deletereception", "RECEPTIONIST");
        for (String username : java.util.List.of("deletemember", "deletereception")) {
            var session = login(username, "StaffPass123!");
            send(delete("/api/staff/" + member), session, "").andExpect(status().isForbidden());
        }
        send(delete("/api/staff/" + member), new MockHttpSession(), "")
            .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/staff/" + member).session(admin)).andExpect(status().isForbidden());
        long adminId = staff.findByUsername("admin").orElseThrow().getId();
        send(delete("/api/staff/" + adminId), admin, "").andExpect(status().isConflict());
        send(delete("/api/staff/999999"), admin, "").andExpect(status().isNotFound());
        assertThat(staff.findById(member)).isPresent();
        assertThat(staff.findById(adminId)).isPresent();
    }

    @Test void accountsWithAppointmentHistoryCannotBeDeleted() throws Exception {
        long doctor = staff("historydoctor", "DOCTOR");
        long patient = patient("History Patient", "099777");
        long appointment = book(patient, doctor, LocalDate.now().plusDays(1), "10:00:00", "11:00:00");
        send(delete("/api/staff/" + doctor), admin, "")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("Accounts with appointment history cannot be deleted. Deactivate the account instead."));
        send(put("/api/appointments/" + appointment + "/cancel"), admin, "").andExpect(status().isOk());
        send(delete("/api/staff/" + doctor), admin, "").andExpect(status().isConflict());
        assertThat(appointments.findById(appointment).orElseThrow().getDoctor().getId()).isEqualTo(doctor);
        assertThat(patients.findById(patient)).isPresent();
        send(put("/api/staff/" + doctor), admin, """
            {"name":"History Doctor","role":"DOCTOR","isActive":false}
            """).andExpect(status().isOk());
    }

    @Test void patientSearchValidationMedicalHistoryAndDuplicatePhone() throws Exception {
        long p = patient("Han Thae", "099111222");
        mvc.perform(get("/api/patients/search/name?query=han").session(admin)).andExpect(jsonPath("$[0].id").value(p));
        mvc.perform(get("/api/patients/search/phone?query=111").session(admin)).andExpect(jsonPath("$[0].phone").value("099111222"));
        mvc.perform(get("/api/patients/" + p).session(admin)).andExpect(jsonPath("$.drugAllergies").value("Penicillin"));
        send(post("/api/patients/register"), admin, "{\"name\":\"Duplicate\",\"phone\":\"099111222\",\"age\":30,\"gender\":\"Male\"}").andExpect(status().isConflict());
        send(post("/api/patients/register"), admin, "{\"name\":\"\",\"age\":-1}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
        send(put("/api/patients/" + p), admin, "{\"name\":\"Han Updated\",\"phone\":\"099111222\",\"age\":33,\"gender\":\"Female\",\"drugAllergies\":\"\"}")
            .andExpect(status().isOk()).andExpect(jsonPath("$.hasDiabetes").value(true)).andExpect(jsonPath("$.drugAllergies").value(""));
        mvc.perform(get("/api/patients/999999").session(admin)).andExpect(status().isNotFound());
    }
    @Test void bookingConflictsArePerDoctorAndIgnoreCancelledSlots() throws Exception {
        long p1 = patient("Patient One", "111"); long p2 = patient("Patient Two", "222");
        long d1 = staff("doctor1", "DOCTOR"); long d2 = staff("doctor2", "DOCTOR");
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        long a1 = book(p1, d1, tomorrow, "10:00:00", "11:00:00");
        send(post("/api/appointments"), admin, appointment(p2, d1, tomorrow, "10:30:00", "11:30:00")).andExpect(status().isConflict());
        long a2 = book(p2, d2, tomorrow, "10:00:00", "11:00:00");
        send(post("/api/appointments"), admin, appointment(p1, d2, tomorrow, "10:30:00", "11:30:00")).andExpect(status().isConflict());
        send(put("/api/appointments/" + a1 + "/cancel"), admin, "").andExpect(status().isOk());
        send(put("/api/appointments/" + a2 + "/cancel"), admin, "").andExpect(status().isOk());
        book(p2, d1, tomorrow, "10:00:00", "11:00:00");
        mvc.perform(get("/api/appointments?date=" + tomorrow).session(admin)).andExpect(jsonPath("$.length()").value(3));
    }
    @Test void bookingRejectsInvalidPatientsDatesTimesAndDoctors() throws Exception {
        long p = patient("Patient One", "111");
        long receptionist = staff("reception", "RECEPTIONIST");
        send(post("/api/appointments"), admin, "{}").andExpect(status().isBadRequest());
        send(post("/api/appointments"), admin, appointment(p, null, LocalDate.now().minusDays(1), "10:00:00", "11:00:00")).andExpect(status().isBadRequest());
        send(post("/api/appointments"), admin, appointment(p, null, LocalDate.now().plusDays(1), "11:00:00", "10:00:00")).andExpect(status().isBadRequest());
        send(post("/api/appointments"), admin, appointment(p, receptionist, LocalDate.now().plusDays(1), "10:00:00", "11:00:00")).andExpect(status().isBadRequest());
        send(post("/api/appointments"), admin, appointment(999999L, null, LocalDate.now().plusDays(1), "10:00:00", "11:00:00")).andExpect(status().isNotFound());
        send(post("/api/appointments"), admin, "{\"appointmentDate\":\"bad-date\"}").andExpect(status().isBadRequest());
    }
    @Test void queueFlowSkipRecallDoctorAssignmentAndCompletionSync() throws Exception {
        long p = patient("Queue Patient", "111"); long doctor = staff("doctor1", "DOCTOR");
        staff("doctor2", "DOCTOR"); staff("reception", "RECEPTIONIST");
        var reception = login("reception", "StaffPass123!");
        var ownDoctor = login("doctor1", "StaffPass123!");
        var otherDoctor = login("doctor2", "StaffPass123!");
        // Start sufficiently ahead of the current clock, including test runs late in the day.
        String start = LocalTime.now().plusMinutes(1).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String end = LocalTime.now().plusMinutes(2).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        long a = book(p, doctor, LocalDate.now(), start, end);
        send(post("/api/queue/check-in/" + a), reception, "").andExpect(status().isConflict());
        confirm(a);
        long q = id(send(post("/api/queue/check-in/" + a), reception, "").andExpect(status().isCreated()).andExpect(jsonPath("$.queueNumber").value(1)));
        send(post("/api/queue/check-in/" + a), reception, "").andExpect(status().isConflict());
        send(put("/api/queue/" + q + "/start"), reception, "").andExpect(status().isForbidden());
        send(put("/api/queue/" + q + "/start"), otherDoctor, "").andExpect(status().isForbidden());
        send(put("/api/queue/" + q + "/complete"), ownDoctor, "").andExpect(status().isConflict());
        send(put("/api/queue/" + q + "/skip"), reception, "").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SKIPPED"));
        send(put("/api/queue/" + q + "/recall"), reception, "").andExpect(status().isOk());
        send(put("/api/queue/" + q + "/start"), ownDoctor, "").andExpect(status().isOk());
        send(put("/api/appointments/" + a + "/cancel"), reception, "").andExpect(status().isConflict());
        send(put("/api/queue/" + q + "/complete"), ownDoctor, "").andExpect(status().isOk()).andExpect(jsonPath("$.appointment.status").value("COMPLETED"));
        assertThat(appointments.findById(a).orElseThrow().getStatus()).isEqualTo("COMPLETED");
        send(delete("/api/patients/" + p), admin, "").andExpect(status().isConflict());
        send(delete("/api/appointments/" + a), admin, "").andExpect(status().isConflict());
    }
    @Test void futureCheckInAndInvalidStateTransitionsAreRejected() throws Exception {
        long p = patient("Patient One", "111");
        long a = book(p, null, LocalDate.now().plusDays(1), "10:00:00", "11:00:00"); confirm(a);
        send(post("/api/queue/check-in/" + a), admin, "").andExpect(status().isBadRequest());
        send(put("/api/appointments/" + a + "/confirm"), admin, "").andExpect(status().isConflict());
        send(put("/api/appointments/" + a + "/cancel"), admin, "").andExpect(status().isOk());
        send(put("/api/appointments/" + a + "/complete"), admin, "").andExpect(status().isConflict());
    }
    @Test void profilePasswordAndDeactivationTakeEffect() throws Exception {
        long user = staff("reception", "RECEPTIONIST");
        var session = login("reception", "StaffPass123!");
        send(put("/api/auth/me"), session, "{\"name\":\"Updated Name\",\"email\":\"new@example.test\",\"phoneNumber\":\"0999\"}")
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Updated Name"));
        send(put("/api/auth/password"), session, "{\"currentPassword\":\"wrong\",\"newPassword\":\"NewPassword123!\"}").andExpect(status().isBadRequest());
        send(put("/api/auth/password"), session, "{\"currentPassword\":\"StaffPass123!\",\"newPassword\":\"NewPassword123!\"}").andExpect(status().isOk());
        var newSession = login("reception", "NewPassword123!");
        send(put("/api/staff/" + user), admin, "{\"name\":\"Updated Name\",\"role\":\"RECEPTIONIST\",\"isActive\":false}").andExpect(status().isOk());
        mvc.perform(get("/api/patients").session(newSession)).andExpect(status().isUnauthorized());
        long adminId = staff.findByUsername("admin").orElseThrow().getId();
        send(put("/api/staff/" + adminId), admin, "{\"name\":\"Admin\",\"role\":\"DOCTOR\",\"isActive\":true}").andExpect(status().isConflict());
    }
    @Test void roleChangesApplyToExistingSessionsAndPasswordsAreNeverReturned() throws Exception {
        long user = staff("member", "ADMIN");
        var session = login("member", "StaffPass123!");
        mvc.perform(get("/api/staff").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$[*].password").isEmpty());
        send(put("/api/staff/" + user), admin, "{\"name\":\"Member\",\"role\":\"DOCTOR\",\"isActive\":true}").andExpect(status().isOk());
        mvc.perform(get("/api/staff").session(session)).andExpect(status().isForbidden());
        send(post("/api/patients/register"), session, "{}").andExpect(status().isForbidden());
        mvc.perform(get("/api/staff/doctors").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$[0].password").doesNotExist());
    }
    @Test void existingDoctorsWithoutAnAdminCanCompleteInitialSetup() throws Exception {
        staff("legacydoctor", "DOCTOR");
        staff.delete(staff.findByUsername("admin").orElseThrow());
        mvc.perform(get("/api/auth/status")).andExpect(jsonPath("$.setupRequired").value(true));
        mvc.perform(post("/api/auth/setup").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(ACCOUNT))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.role.roleName").value("ADMIN"));
        assertThat(staff.findByUsername("legacydoctor")).isPresent();
    }
    @Test void directAppointmentCompletionAndCancellationSynchronizeQueue() throws Exception {
        long p1 = patient("First Patient", "111"); long p2 = patient("Second Patient", "222");
        String start = LocalTime.now().plusMinutes(1).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String end = LocalTime.now().plusMinutes(2).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        long a1 = book(p1, null, LocalDate.now(), start, end);
        long a2 = book(p2, null, LocalDate.now(), start, end);
        confirm(a1); confirm(a2);
        long q1 = id(send(post("/api/queue/check-in/" + a1), admin, "").andExpect(status().isCreated()));
        long q2 = id(send(post("/api/queue/check-in/" + a2), admin, "").andExpect(status().isCreated()));
        send(put("/api/appointments/" + a1 + "/complete"), admin, "").andExpect(status().isOk());
        assertThat(queue.findById(q1).orElseThrow().getStatus()).isEqualTo("COMPLETED");
        send(put("/api/appointments/" + a2 + "/cancel"), admin, "").andExpect(status().isOk());
        assertThat(queue.findById(q2).orElseThrow().getStatus()).isEqualTo("SKIPPED");
        send(put("/api/queue/" + q2 + "/recall"), admin, "").andExpect(status().isConflict());
    }
    @Test void simultaneousCheckInsAllocateDistinctDailyNumbers() throws Exception {
        long p1 = patient("First Patient", "111"); long p2 = patient("Second Patient", "222");
        String start = LocalTime.now().plusMinutes(1).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String end = LocalTime.now().plusMinutes(2).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        long a1 = book(p1, null, LocalDate.now(), start, end);
        long a2 = book(p2, null, LocalDate.now(), start, end);
        confirm(a1); confirm(a2);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> send(post("/api/queue/check-in/" + a1), admin, "").andExpect(status().isCreated()).andReturn());
            var second = executor.submit(() -> send(post("/api/queue/check-in/" + a2), admin, "").andExpect(status().isCreated()).andReturn());
            int n1 = JsonPath.parse(first.get().getResponse().getContentAsString()).read("$.queueNumber", Integer.class);
            int n2 = JsonPath.parse(second.get().getResponse().getContentAsString()).read("$.queueNumber", Integer.class);
            assertThat(java.util.Set.of(n1, n2)).containsExactlyInAnyOrder(1, 2);
        }
    }
}
