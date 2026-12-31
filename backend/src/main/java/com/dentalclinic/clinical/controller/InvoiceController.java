package com.dentalclinic.clinical.controller;

import com.dentalclinic.clinical.dto.InvoiceRequest;
import com.dentalclinic.clinical.service.InvoiceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/invoices")
@PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
public class InvoiceController {

    private final InvoiceService invoices;

    public InvoiceController(InvoiceService invoices) {
        this.invoices = invoices;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return invoices.findInvoices();
    }

    @GetMapping("/patients")
    public List<Map<String, Object>> patients() {
        return invoices.findPatients();
    }

    @GetMapping("/records")
    public List<Map<String, Object>> records() {
        return invoices.findRecords();
    }

    @GetMapping("/{id}/items")
    public List<Map<String, Object>> items(@PathVariable Long id) {
        return invoices.findItems(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@Valid @RequestBody InvoiceRequest request) {
        return invoices.createInvoice(request);
    }
    
    @PatchMapping("/{id}/pay")
    public Map<String, Object> markPaid(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        String status = body == null ? "PAID" : body.get("paymentStatus");
        return invoices.updatePaymentStatus(id, status);
    }
}
