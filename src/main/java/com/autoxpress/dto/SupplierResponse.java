package com.autoxpress.dto;

import com.autoxpress.entity.Supplier;

public class SupplierResponse {

    private final Long id;
    private final String name;
    private final String country;
    private final String contactPerson;
    private final String phone;
    private final String email;
    private final String address;

    public SupplierResponse(Supplier supplier) {
        this.id = supplier.getId();
        this.name = supplier.getName();
        this.country = supplier.getCountry();
        this.contactPerson = supplier.getContactPerson();
        this.phone = supplier.getPhone();
        this.email = supplier.getEmail();
        this.address = supplier.getAddress();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCountry() { return country; }
    public String getContactPerson() { return contactPerson; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
}