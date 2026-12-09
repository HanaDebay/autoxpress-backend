package com.autoxpress.service;

import com.autoxpress.dto.CustomerRequest;
import com.autoxpress.dto.CustomerResponse;
import com.autoxpress.entity.Customer;
import com.autoxpress.entity.CustomerType;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.CustomerRepository;
import com.autoxpress.repository.SaleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private SaleRepository saleRepository;

    // ClinicJobRepository is also needed by the service, so we create a fake for it too.
    // We don't give it any answers: this test never reaches that check.
    @Mock
    private com.autoxpress.repository.ClinicJobRepository clinicJobRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void getCustomerById_whenCustomerDoesNotExist_throwsNotFound() {
        // Arrange: the fake repository finds nothing
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        // Act + Assert
        assertThrows(ResourceNotFoundException.class,
                () -> customerService.getCustomerById(99L));
    }

    @Test
    void createCustomer_savesAndReturnsTheCustomer() {
        // Arrange
        CustomerRequest request = new CustomerRequest();
        request.setName("  Mukasa Auto Garage  ");
        request.setCustomerType(CustomerType.ORGANIZATION);
        request.setPhone("0700123456");

        Customer savedCustomer = new Customer();
        savedCustomer.setName("Mukasa Auto Garage");
        savedCustomer.setCustomerType(CustomerType.ORGANIZATION);
        savedCustomer.setPhone("0700123456");
        when(customerRepository.save(any(Customer.class))).thenReturn(savedCustomer);

        // Act
        CustomerResponse response = customerService.createCustomer(request);

        // Assert
        assertEquals("Mukasa Auto Garage", response.getName());
        assertEquals(CustomerType.ORGANIZATION, response.getCustomerType());
    }

    @Test
    void deleteCustomer_whenCustomerHasSales_throwsAndDoesNotDelete() {
        // Arrange: the customer exists and has at least one sale
        Customer customer = new Customer();
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(saleRepository.existsByCustomerId(1L)).thenReturn(true);

        // Act + Assert
        assertThrows(BusinessRuleException.class,
                () -> customerService.deleteCustomer(1L));
        verify(customerRepository, never()).delete(any(Customer.class));
    }
}