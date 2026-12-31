package com.dentalclinic.clinical.repository;

import com.dentalclinic.clinical.entity.Treatment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TreatmentRepository extends JpaRepository<Treatment, Long> {}
