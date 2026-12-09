package com.autoxpress.repository;

import com.autoxpress.entity.ClinicPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface ClinicPaymentRepository extends JpaRepository<ClinicPayment, Long> {

    List<ClinicPayment> findByClinicJobIdOrderByPaymentDateDesc(Long clinicJobId);

    // Total paid so far on one job. Returns null if nothing was paid.
    @Query("SELECT SUM(p.amountPaid) FROM ClinicPayment p WHERE p.clinicJob.id = :clinicJobId")
    BigDecimal sumAmountPaidByClinicJobId(@Param("clinicJobId") Long clinicJobId);

    // Total money the clinic has actually received
    @Query("SELECT SUM(p.amountPaid) FROM ClinicPayment p")
    BigDecimal sumAllAmountPaid();
}