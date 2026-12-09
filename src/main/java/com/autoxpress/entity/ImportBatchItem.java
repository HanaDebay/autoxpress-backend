package com.autoxpress.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

// One product line inside an import batch.
// This is where the HISTORICAL purchase cost is preserved.
@Entity
@Table(name = "import_batch_items")
public class ImportBatchItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "import_batch_id", nullable = false)
    private ImportBatch importBatch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPurchaseCost;

    // Optional: the selling price planned for this batch
    @Column(precision = 15, scale = 2)
    private BigDecimal unitSellingPrice;

    // quantity x unitPurchaseCost, calculated by the service
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal lineTotal;

    public ImportBatchItem() { }

    public Long getId() { return id; }
    public ImportBatch getImportBatch() { return importBatch; }
    public void setImportBatch(ImportBatch importBatch) { this.importBatch = importBatch; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPurchaseCost() { return unitPurchaseCost; }
    public void setUnitPurchaseCost(BigDecimal unitPurchaseCost) { this.unitPurchaseCost = unitPurchaseCost; }
    public BigDecimal getUnitSellingPrice() { return unitSellingPrice; }
    public void setUnitSellingPrice(BigDecimal unitSellingPrice) { this.unitSellingPrice = unitSellingPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
}