package com.autoxpress.repository;

import com.autoxpress.entity.Customer;
import com.autoxpress.entity.CustomerType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    // Filter by INDIVIDUAL or ORGANIZATION
    List<Customer> findByCustomerType(CustomerType customerType);

    // Search box: matches part of the name, phone or email, ignoring upper/lower case
    @Query("SELECT c FROM Customer c "
            + "WHERE LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%')) "
            + "OR c.phone LIKE CONCAT('%', :keyword, '%') "
            + "OR LOWER(c.email) LIKE LOWER(CONCAT('%', :keyword, '%')) "
            + "ORDER BY c.name")
    List<Customer> search(@Param("keyword") String keyword);
}