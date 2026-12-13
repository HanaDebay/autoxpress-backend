-- ============================================================================
-- AutoXpress: data integrity checks
--
-- Every query below looks for a PROBLEM. A healthy database returns ZERO ROWS
-- for each of them. Run them after loading sample-data.sql, and again after you
-- have been testing the API, to prove that stock, totals and payments.js still agree.
-- ============================================================================

USE autoxpress_db;

-- 1. Stock on the product must equal the sum of its stock movements
--    (imports.html and ADJUSTMENT_IN add, sales and ADJUSTMENT_OUT remove)
SELECT p.id, p.name, p.quantity_in_stock,
       COALESCE(SUM(CASE
                        WHEN m.movement_type IN ('IMPORT', 'ADJUSTMENT_IN') THEN m.quantity
                        ELSE -m.quantity
                    END), 0) AS stock_from_movements
FROM products p
         LEFT JOIN stock_movements m ON m.product_id = p.id
GROUP BY p.id, p.name, p.quantity_in_stock
HAVING p.quantity_in_stock <> stock_from_movements;

-- 2. Every sale total must equal the sum of its line totals
SELECT s.id, s.invoice_number, s.total_amount, SUM(si.line_total) AS sum_of_lines
FROM sales s
         JOIN sale_items si ON si.sale_id = s.id
GROUP BY s.id, s.invoice_number, s.total_amount
HAVING s.total_amount <> SUM(si.line_total);

-- 3. Every sale item line total must equal quantity x unit price
SELECT id, sale_id, quantity, unit_price, line_total
FROM sale_items
WHERE line_total <> quantity * unit_price;

-- 4. A sale must never be paid more than its total
SELECT s.id, s.invoice_number, s.total_amount, SUM(p.amount_paid) AS total_paid
FROM sales s
         JOIN payments p ON p.sale_id = s.id
GROUP BY s.id, s.invoice_number, s.total_amount
HAVING SUM(p.amount_paid) > s.total_amount;

-- 5. Every import batch total must equal the sum of its item totals
SELECT b.id, b.batch_number, b.total_value, SUM(i.line_total) AS sum_of_lines
FROM import_batches b
         JOIN import_batch_items i ON i.import_batch_id = b.id
GROUP BY b.id, b.batch_number, b.total_value
HAVING b.total_value <> SUM(i.line_total);

-- 6. Every import item line total must equal quantity x unit purchase cost
SELECT id, import_batch_id, quantity, unit_purchase_cost, line_total
FROM import_batch_items
WHERE line_total <> quantity * unit_purchase_cost;

-- 7. Every clinic job total must equal the sum of its service lines
--    (a job with no services must have a total of 0)
SELECT j.id, j.job_number, j.total_charge, COALESCE(SUM(l.line_total), 0) AS sum_of_lines
FROM clinic_jobs j
         LEFT JOIN clinic_job_services l ON l.clinic_job_id = j.id
GROUP BY j.id, j.job_number, j.total_charge
HAVING j.total_charge <> sum_of_lines;

-- 8. A clinic job must never be paid more than its total
SELECT j.id, j.job_number, j.total_charge, SUM(p.amount_paid) AS total_paid
FROM clinic_jobs j
         JOIN clinic_payments p ON p.clinic_job_id = j.id
GROUP BY j.id, j.job_number, j.total_charge
HAVING SUM(p.amount_paid) > j.total_charge;

-- 9. A COLLECTED clinic job must be fully paid
SELECT j.id, j.job_number, j.total_charge, COALESCE(SUM(p.amount_paid), 0) AS total_paid
FROM clinic_jobs j
         LEFT JOIN clinic_payments p ON p.clinic_job_id = j.id
WHERE j.status = 'COLLECTED'
GROUP BY j.id, j.job_number, j.total_charge
HAVING COALESCE(SUM(p.amount_paid), 0) < j.total_charge;

-- 10. Every sale and every import should have its stock movements
--     (a sale or import with no movement means stock was not updated)
SELECT 'sale without movements' AS problem, s.id AS record_id
FROM sales s
WHERE NOT EXISTS (SELECT 1 FROM stock_movements m
                  WHERE m.reference_type = 'SALE' AND m.reference_id = s.id)
UNION ALL
SELECT 'import without movements', b.id
FROM import_batches b
WHERE NOT EXISTS (SELECT 1 FROM stock_movements m
                  WHERE m.reference_type = 'IMPORT' AND m.reference_id = b.id);


-- ============================================================================
-- Summary figures. These are NOT checks: they let you compare the database
-- with what the /api/reports endpoints return.
-- ============================================================================

SELECT (SELECT COALESCE(SUM(total_amount), 0) FROM sales)         AS total_sales,
       (SELECT COALESCE(SUM(amount_paid), 0) FROM payments)       AS total_paid,
       (SELECT COALESCE(SUM(total_amount), 0) FROM sales)
           - (SELECT COALESCE(SUM(amount_paid), 0) FROM payments) AS outstanding_credit,
       (SELECT COALESCE(SUM(quantity_in_stock), 0) FROM products) AS total_units_in_stock,
       (SELECT COUNT(*) FROM products
        WHERE quantity_in_stock <= reorder_level)                 AS low_stock_products,
       (SELECT COUNT(*) FROM clinic_jobs)                         AS clinic_jobs,
       (SELECT COALESCE(SUM(amount_paid), 0) FROM clinic_payments) AS clinic_revenue;
