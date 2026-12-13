package com.autoxpress.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import com.autoxpress.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    Optional<Sale> findByInvoiceNumber(String invoiceNumber);

    // Used to build the next invoice number, e.g. prefix "INV-20261203-"
    long countByInvoiceNumberStartingWith(String prefix);

    // Sales history, newest first
    List<Sale> findAllByOrderBySaleDateDesc();

    List<Sale> findByCustomerIdOrderBySaleDateDesc(Long customerId);

    // Dashboard: the 5 most recent sales
    List<Sale> findTop5ByOrderBySaleDateDesc();

    // Total sales between two moments (start included, end excluded).
    // Today's total = start of today to start of tomorrow. Returns null if there are no sales.
    @Query("SELECT SUM(s.totalAmount) FROM Sale s "
            + "WHERE s.saleDate >= :start AND s.saleDate < :end")
    BigDecimal sumTotalAmountBetween(@Param("start") LocalDateTime start,
                                     @Param("end") LocalDateTime end);

    // Total value of ALL sales ever (used with total payments.js to find outstanding credit)
    @Query("SELECT SUM(s.totalAmount) FROM Sale s")
    BigDecimal sumAllTotalAmount();

    // Sales that still have a balance: total is greater than the sum of their payments.js
    @Query("SELECT s FROM Sale s WHERE s.totalAmount > "
            + "(SELECT COALESCE(SUM(p.amountPaid), 0) FROM Payment p WHERE p.sale = s) "
            + "ORDER BY s.saleDate")
    List<Sale> findSalesWithBalance();

    // Same, but for one customer (their credit statement)
    @Query("SELECT s FROM Sale s WHERE s.customer.id = :customerId AND s.totalAmount > "
            + "(SELECT COALESCE(SUM(p.amountPaid), 0) FROM Payment p WHERE p.sale = s) "
            + "ORDER BY s.saleDate")
    List<Sale> findSalesWithBalanceByCustomerId(@Param("customerId") Long customerId);

    // True if the customer has at least one sale
    boolean existsByCustomerId(Long customerId);

    // Loads a sale and LOCKS its row until the transaction ends (SELECT ... FOR UPDATE).
    // Used when recording a payment so two payments.js cannot be checked against
    // the same old balance at the same time.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sale s WHERE s.id = :id")
    Optional<Sale> findByIdForUpdate(@Param("id") Long id);

    // Sales made between two moments (start included, end excluded), newest first.
    // Spring reads the long name as: saleDate >= start AND saleDate < end ORDER BY saleDate DESC
    List<Sale> findBySaleDateGreaterThanEqualAndSaleDateLessThanOrderBySaleDateDesc(
            LocalDateTime start, LocalDateTime end);
}