package com.autoxpress.repository;

import com.autoxpress.entity.ClinicJob;
import com.autoxpress.entity.ClinicJobStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ClinicJobRepository extends JpaRepository<ClinicJob, Long> {


    Optional<ClinicJob> findByJobNumber(String jobNumber);

    // Used to build the next job number, e.g. prefix "JOB-20261203-"
    long countByJobNumberStartingWith(String prefix);

    // Job history, newest first
    List<ClinicJob> findAllByOrderByReceivedDateDesc();

    List<ClinicJob> findByStatusOrderByReceivedDateDesc(ClinicJobStatus status);

    List<ClinicJob> findByCustomerIdOrderByReceivedDateDesc(Long customerId);

    // Find a job by (part of) the vehicle number plate
    List<ClinicJob> findByVehicleRegistrationContainingIgnoreCase(String vehicleRegistration);

    // Dashboard: how many jobs are in a given status
    long countByStatus(ClinicJobStatus status);

    // Total charged for all jobs except one status (we will pass CANCELLED).
    // Returns null if there are no matching jobs.
    @Query("SELECT SUM(j.totalCharge) FROM ClinicJob j WHERE j.status <> :status")
    BigDecimal sumTotalChargeExcludingStatus(@Param("status") ClinicJobStatus status);

    // True if the customer has at least one clinic job
    boolean existsByCustomerId(Long customerId);

    // Loads a job and LOCKS its row until the transaction ends (SELECT ... FOR UPDATE).
    // Used by every method that changes a job or records a payment.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT j FROM ClinicJob j WHERE j.id = :id")
    Optional<ClinicJob> findByIdForUpdate(@Param("id") Long id);
}