package com.autoxpress.service;

import com.autoxpress.dto.CustomerRequest;
import com.autoxpress.dto.CustomerResponse;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.CustomerType;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.ClinicJobRepository;
import com.autoxpress.repository.CustomerRepository;
import com.autoxpress.repository.SaleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true) // default for all methods; write methods override it below
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final SaleRepository saleRepository;
    private final ClinicJobRepository clinicJobRepository;

    public CustomerService(CustomerRepository customerRepository,
                           SaleRepository saleRepository,
                           ClinicJobRepository clinicJobRepository) {
        this.customerRepository = customerRepository;
        this.saleRepository = saleRepository;
        this.clinicJobRepository = clinicJobRepository;
    }

    public List<CustomerResponse> getAllCustomers() {
        List<Customer> customers = customerRepository.findAll(Sort.by("name"));
        return toResponseList(customers);
    }

    public CustomerResponse getCustomerById(Long id) {
        Customer customer = findCustomerOrThrow(id);
        return new CustomerResponse(customer);
    }

    // Search by name, phone or email. An empty keyword returns every customer.
    public List<CustomerResponse> searchCustomers(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllCustomers();
        }
        List<Customer> customers = customerRepository.search(keyword.trim());
        return toResponseList(customers);
    }

    public List<CustomerResponse> getCustomersByType(CustomerType customerType) {
        List<Customer> customers = customerRepository.findByCustomerType(customerType);
        return toResponseList(customers);
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        Customer customer = new Customer();
        copyRequestToCustomer(request, customer);
        // registrationDate is set automatically (today) by the Customer entity
        Customer savedCustomer = customerRepository.save(customer);
        return new CustomerResponse(savedCustomer);
    }

    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer customer = findCustomerOrThrow(id);
        copyRequestToCustomer(request, customer);
        // No explicit save needed: changes to a loaded entity inside a transaction
        // are written to the database when the transaction commits. save() makes it explicit.
        Customer savedCustomer = customerRepository.save(customer);
        return new CustomerResponse(savedCustomer);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = findCustomerOrThrow(id);

        // Business rule: a customer with sales or clinic jobs is part of the financial history
        if (saleRepository.existsByCustomerId(id)) {
            throw new BusinessRuleException(
                    "Customer cannot be deleted because they have sales records");
        }
        if (clinicJobRepository.existsByCustomerId(id)) {
            throw new BusinessRuleException(
                    "Customer cannot be deleted because they have clinic job records");
        }

        customerRepository.delete(customer);
    }

    // Public so that SaleService and ClinicService can reuse the same
    // "find or throw 404" logic instead of repeating it
    public Customer findCustomerOrThrow(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    // Copies the editable fields from the request into the entity
    private void copyRequestToCustomer(CustomerRequest request, Customer customer) {
        customer.setName(request.getName().trim());
        customer.setCustomerType(request.getCustomerType());
        customer.setPhone(request.getPhone().trim());
        customer.setEmail(request.getEmail());
        customer.setAddress(request.getAddress());
    }

    private List<CustomerResponse> toResponseList(List<Customer> customers) {
        List<CustomerResponse> responses = new ArrayList<>();
        for (Customer customer : customers) {
            responses.add(new CustomerResponse(customer));
        }
        return responses;
    }
}