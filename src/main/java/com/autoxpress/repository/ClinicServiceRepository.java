package com.autoxpress.repository;

import com.autoxpress.entity.ClinicService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClinicServiceRepository extends JpaRepository<ClinicService, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<ClinicService> findByNameContainingIgnoreCase(String keyword);
}