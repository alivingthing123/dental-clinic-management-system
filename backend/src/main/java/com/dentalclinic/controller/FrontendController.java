package com.dentalclinic.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FrontendController {
    @GetMapping({"/", "/login", "/overview", "/patients", "/patients/{id}",
        "/appointments", "/appointments/new", "/queue", "/staff", "/profile",
        "/medicines", "/treatments", "/invoices", "/medical-records",
        "/medical-records/{id}", "/medical-records/patients/{patientId}",
        "/consultations/{appointmentId}/{patientId}"})
    public String frontend() {
        return "forward:/index.html";
    }
}
