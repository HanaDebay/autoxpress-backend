package com.autoxpress.dto;

import com.autoxpress.entity.Customer;
import com.autoxpress.entity.CustomerType;

import java.time.LocalDate;

// Data we send back to the client about a customer
public class CustomerResponse {

    private final Long id;
    private final String name;
    private final CustomerType customerType;
    private final String phone;
    private final String email;
    private final String address;
    private final LocalDate registrationDate;

    // Converts an entity into a response
    public CustomerResponse(Customer customer) {
        this.id = customer.getId();
        this.name = customer.getName();
        this.customerType = customer.getCustomerType();
        this.phone = customer.getPhone();
        this.email = customer.getEmail();
        this.address = customer.getAddress();
        this.registrationDate = customer.getRegistrationDate();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public CustomerType getCustomerType() { return customerType; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public LocalDate getRegistrationDate() { return registrationDate; }
}