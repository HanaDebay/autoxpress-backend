package com.autoxpress.repository;

import com.autoxpress.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Payment history of one sale, newest first
    List<Payment> findBySaleIdOrderByPaymentDateDesc(Long saleId);

    // Total paid so far on one sale. Returns null if no payment exists yet.
    @Query("SELECT SUM(p.amountPaid) FROM Payment p WHERE p.sale.id = :saleId")
    BigDecimal sumAmountPaidBySaleId(@Param("saleId") Long saleId);

    // Total paid across all sales
    @Query("SELECT SUM(p.amountPaid) FROM Payment p")
    BigDecimal sumAllAmountPaid();
}