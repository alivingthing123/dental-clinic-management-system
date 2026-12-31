package com.dentalclinic.clinical.service;

import com.dentalclinic.clinical.dto.InvoiceRequest;
import com.dentalclinic.clinical.dto.InvoiceRequest.Item;
import java.math.BigDecimal;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InvoiceService {

    private static final BigDecimal MAX_INVOICE_TOTAL = new BigDecimal("99999999.99");

    private final JdbcTemplate jdbc;

    public InvoiceService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> findInvoices() {
        return queryRows(
            """
            SELECT i.id, i.record_id, i.patient_id, p.name AS patient_name,
                   i.total_amount, i.payment_status, i.created_at
            FROM invoices i JOIN patients p ON p.id = i.patient_id
            ORDER BY i.id DESC
            """
        );
    }

    public List<Map<String, Object>> findPatients() {
        return queryRows("SELECT id, name, phone FROM patients ORDER BY name, id");
    }

    public List<Map<String, Object>> findRecords() {
        return queryRows(
            """
            SELECT m.id, m.patient_id, p.name AS patient_name, m.record_date
            FROM medical_records m JOIN patients p ON p.id = m.patient_id
            ORDER BY m.id DESC
            """
        );
    }

    public List<Map<String, Object>> findItems(Long invoiceId) {
        return queryRows(
            """
            SELECT id, item_type, item_name, quantity, unit_price, subtotal
            FROM invoice_items WHERE invoice_id = ? ORDER BY id
            """,
            invoiceId
        );
    }
    @Transactional
    public Map<String, Object> markPaid(Long id) {
        return updatePaymentStatus(id, "PAID");
    }

    @Transactional
    public Map<String, Object> updatePaymentStatus(Long id, String paymentStatus) {
        String normalized = paymentStatus == null ? "PAID" : paymentStatus.trim().toUpperCase();
        if (!"PAID".equals(normalized) && !"UNPAID".equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment status");
        }
        int updated = jdbc.update(
            "UPDATE invoices SET payment_status = ? WHERE id = ?",
            normalized,
            id
        );
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found");
        }
        return queryRows(
            """
            SELECT i.id, i.record_id, i.patient_id, p.name AS patient_name,
                   i.total_amount, i.payment_status, i.created_at
            FROM invoices i JOIN patients p ON p.id = i.patient_id
            WHERE i.id = ?
            """,
            id
        ).getFirst();
    }

    private List<Map<String, Object>> queryRows(String sql, Object... arguments) {
        return jdbc.queryForList(sql, arguments).stream().map(row -> {
            Map<String, Object> normalized = new java.util.LinkedHashMap<>();
            row.forEach((key, value) -> {
                Object result = value;
                if (value instanceof java.sql.Date date) result = date.toLocalDate().toString();
                if (value instanceof java.sql.Timestamp timestamp) result = timestamp.toLocalDateTime().toString();
                normalized.put(key.toLowerCase(java.util.Locale.ROOT), result);
            });
            return normalized;
        }).toList();
    }

    @Transactional
    public Map<String, Object> createInvoice(InvoiceRequest request) {
        validatePatient(request.patientId());
        validateMedicalRecord(request.patientId(), request.recordId());
        for (Item item : request.items()) {
            validateCatalogPrice(item);
        }

        BigDecimal total = calculateTotal(request.items());
        long invoiceId = insertInvoice(request, total);
        insertItems(invoiceId, request.items());
        return Map.of("id", invoiceId, "totalAmount", total);
    }

    private void validatePatient(Long patientId) {
        Long patientCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM patients WHERE id = ?",
            Long.class,
            patientId
        );
        if (patientCount == null || patientCount == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found");
        }
    }

    private void validateMedicalRecord(Long patientId, Long recordId) {
        if (recordId == null) {
            return;
        }

        Long matchingRecords = jdbc.queryForObject(
            "SELECT COUNT(*) FROM medical_records WHERE id = ? AND patient_id = ?",
            Long.class,
            recordId,
            patientId
        );
        if (matchingRecords == null || matchingRecords == 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Medical record does not belong to patient"
            );
        }
    }

    private BigDecimal calculateTotal(List<Item> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (Item item : items) {
            total = total.add(subtotal(item));
        }
        if (total.compareTo(MAX_INVOICE_TOTAL) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice total is too large");
        }
        return total;
    }

    private BigDecimal subtotal(Item item) {
        return item.unitPrice().multiply(BigDecimal.valueOf(item.quantity()));
    }

    private long insertInvoice(InvoiceRequest request, BigDecimal total) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(
                """
                INSERT INTO invoices (patient_id, record_id, total_amount, payment_status, created_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                """,
                Statement.RETURN_GENERATED_KEYS
            );
            statement.setLong(1, request.patientId());
            statement.setObject(2, request.recordId(), Types.BIGINT);
            statement.setBigDecimal(3, total);
            statement.setString(4, request.paymentStatus());
            return statement;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    private void insertItems(long invoiceId, List<Item> items) {
        for (Item item : items) {
            jdbc.update(
                """
                INSERT INTO invoice_items (invoice_id, item_type, item_name, quantity, unit_price, subtotal)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                invoiceId,
                item.itemType(),
                item.itemName().trim(),
                item.quantity(),
                item.unitPrice(),
                subtotal(item)
            );
        }
    }

    private void validateCatalogPrice(Item item) {
        if ("OTHER".equals(item.itemType())) {
            return;
        }
        if (item.catalogId() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Select a saved medicine or treatment."
            );
        }

        String sql = "MEDICINE".equals(item.itemType())
            ? "SELECT medicine_name AS item_name, price FROM medicines WHERE id = ?"
            : "SELECT treatment_name AS item_name, price FROM treatments WHERE id = ?";
        List<Map<String, Object>> catalogItems = queryRows(sql, item.catalogId());
        if (catalogItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Item no longer exists.");
        }

        Map<String, Object> catalogItem = catalogItems.getFirst();
        BigDecimal price = (BigDecimal) catalogItem.get("price");
        if (
            price == null ||
            price.compareTo(item.unitPrice()) != 0 ||
            !item.itemName().equals(catalogItem.get("item_name"))
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Item name or price has changed. Reload the invoice page and select the item again."
            );
        }
    }
}
