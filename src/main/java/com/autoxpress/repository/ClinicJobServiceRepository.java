package com.autoxpress.repository;

import com.autoxpress.entity.ClinicJobService;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClinicJobServiceRepository extends JpaRepository<ClinicJobService, Long> {

    // True if the catalogue service has been used on at least one job.
    // Spring reads "ClinicServiceId" as clinicService.id
    boolean existsByClinicServiceId(Long clinicServiceId);
}