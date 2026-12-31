package com.dentalclinic.clinical.repository;

import com.dentalclinic.clinical.entity.PrescriptionItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrescriptionItemRepository extends JpaRepository<PrescriptionItem, Long> {
    List<PrescriptionItem> findByPrescriptionId(Long prescriptionId);
    boolean existsByMedicineId(Long medicineId);
}
