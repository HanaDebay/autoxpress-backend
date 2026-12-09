package com.autoxpress.service;

import com.autoxpress.dto.SupplierRequest;
import com.autoxpress.dto.SupplierResponse;
import com.autoxpress.entity.Supplier;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.ImportBatchRepository;
import com.autoxpress.repository.SupplierRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final ImportBatchRepository importBatchRepository;

    public SupplierService(SupplierRepository supplierRepository,
                           ImportBatchRepository importBatchRepository) {
        this.supplierRepository = supplierRepository;
        this.importBatchRepository = importBatchRepository;
    }

    public List<SupplierResponse> getAllSuppliers() {
        List<Supplier> suppliers = supplierRepository.findAll(Sort.by("name"));
        return toResponseList(suppliers);
    }

    public SupplierResponse getSupplierById(Long id) {
        Supplier supplier = findSupplierOrThrow(id);
        return new SupplierResponse(supplier);
    }

    // Search by name, country or contact person. An empty keyword returns every supplier.
    public List<SupplierResponse> searchSuppliers(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllSuppliers();
        }
        List<Supplier> suppliers = supplierRepository.search(keyword.trim());
        return toResponseList(suppliers);
    }

    @Transactional
    public SupplierResponse createSupplier(SupplierRequest request) {
        Supplier supplier = new Supplier();
        copyRequestToSupplier(request, supplier);
        Supplier savedSupplier = supplierRepository.save(supplier);
        return new SupplierResponse(savedSupplier);
    }

    @Transactional
    public SupplierResponse updateSupplier(Long id, SupplierRequest request) {
        Supplier supplier = findSupplierOrThrow(id);
        copyRequestToSupplier(request, supplier);
        Supplier savedSupplier = supplierRepository.save(supplier);
        return new SupplierResponse(savedSupplier);
    }

    @Transactional
    public void deleteSupplier(Long id) {
        Supplier supplier = findSupplierOrThrow(id);

        // Business rule: a supplier with import batches is part of the purchasing history
        if (importBatchRepository.existsBySupplierId(id)) {
            throw new BusinessRuleException(
                    "Supplier cannot be deleted because they have import batch records");
        }

        supplierRepository.delete(supplier);
    }

    // Public so that ImportService can reuse it
    public Supplier findSupplierOrThrow(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", id));
    }

    private void copyRequestToSupplier(SupplierRequest request, Supplier supplier) {
        supplier.setName(request.getName().trim());
        supplier.setCountry(request.getCountry().trim());
        supplier.setContactPerson(request.getContactPerson());
        supplier.setPhone(request.getPhone());
        supplier.setEmail(request.getEmail());
        supplier.setAddress(request.getAddress());
    }

    private List<SupplierResponse> toResponseList(List<Supplier> suppliers) {
        List<SupplierResponse> responses = new ArrayList<>();
        for (Supplier supplier : suppliers) {
            responses.add(new SupplierResponse(supplier));
        }
        return responses;
    }
}