-- ============================================================================
-- AutoXpress Business Management System: sample data
-- Run AFTER schema.sql, on an empty autoxpress_db.
--
-- Every total, line total and stock quantity below was calculated by a script
-- from the lists of imports.html, sales and adjustments, so the data is consistent:
--   * products.quantity_in_stock = sum of its stock movements
--   * sale / batch / job totals   = sum of their lines
--   * payments.js never exceed the invoice or job total
-- Run database/verify-data.sql afterwards to prove it.
--
-- All names, phone numbers and e-mail addresses are fictional.
-- ============================================================================

USE autoxpress_db;
SET NAMES utf8mb4;
START TRANSACTION;

-- ---------- Customers ----------
INSERT INTO customers (id, name, customer_type, phone, email, address, registration_date) VALUES
  (1, 'Mukasa Auto Garage', 'ORGANIZATION', '0700123456', 'mukasa.garage@example.com', 'Plot 14, Kisenyi, Kampala', '2026-09-15'),
  (2, 'Namatovu Sarah', 'INDIVIDUAL', '0772456789', 'sarah.namatovu@example.com', 'Ntinda, Kampala', '2026-10-02'),
  (3, 'Kampala Express Taxis Ltd', 'ORGANIZATION', '0414345678', 'fleet@kampalaexpress.example.com', 'Nakawa Industrial Area, Kampala', '2026-10-12'),
  (4, 'Okello James', 'INDIVIDUAL', '0752889900', NULL, 'Bugolobi, Kampala', '2026-11-05'),
  (5, 'Pearl Logistics Ltd', 'ORGANIZATION', '0393556677', 'accounts@pearllogistics.example.com', 'Namanve Industrial Park, Mukono', '2026-11-18'),
  (6, 'Ssemakula Brian', 'INDIVIDUAL', '0701556677', NULL, 'Mengo, Kampala', '2026-11-27');

-- ---------- Suppliers ----------
INSERT INTO suppliers (id, name, country, contact_person, phone, email, address) VALUES
  (1, 'Milano Tyre Export Srl', 'Italy', 'Marco Rossi', '+390212345678', 'sales@milanotyre.example.com', 'Via Torino 25, Milano'),
  (2, 'Hamburg Autoteile GmbH', 'Germany', 'Katrin Becker', '+494012345678', 'export@hamburg-autoteile.example.com', 'Hafenstrasse 8, Hamburg'),
  (3, 'Osaka Used Tyres Co. Ltd', 'Japan', 'Kenji Tanaka', '+81612345678', 'info@osakausedtyres.example.com', '2-3-4 Nishi-ku, Osaka'),
  (4, 'Mombasa Auto Spares Ltd', 'Kenya', 'Faith Wanjiru', '+254412345678', 'orders@mombasaspares.example.com', 'Moi Avenue, Mombasa'),
  (5, 'Guangzhou Wheel Trading Co.', 'China', 'Li Wei', '+862012345678', 'sales@gzwheel.example.com', 'Baiyun District, Guangzhou');

-- ---------- Products (quantity_in_stock equals the sum of the stock movements below) ----------
INSERT INTO products (id, name, category, brand, description, quantity_in_stock, selling_price, reorder_level, version) VALUES
  (1, 'Michelin Primacy 205/55R16', 'NEW_TYRE', 'Michelin', 'Passenger car tyre, new', 15, 350000.00, 4, 0),
  (2, 'Pirelli P7 225/45R17', 'NEW_TYRE', 'Pirelli', 'Performance tyre, new', 6, 420000.00, 6, 0),
  (3, 'Bridgestone Turanza 195/65R15', 'NEW_TYRE', 'Bridgestone', 'Touring tyre, new', 11, 300000.00, 4, 0),
  (4, 'Used tyre 195/65R15 (Japan, grade A)', 'USED_TYRE', 'Assorted', 'Used tyre imported from Japan, grade A', 39, 90000.00, 10, 0),
  (5, 'Used tyre 205/55R16 (Japan, grade A)', 'USED_TYRE', 'Assorted', 'Used tyre imported from Japan, grade A', 20, 110000.00, 10, 0),
  (6, 'Brake pads front (Toyota Corolla)', 'SPARE_PART', 'Bosch', 'Front brake pads for Toyota Corolla', 42, 85000.00, 6, 0),
  (7, 'Oil filter (Toyota)', 'SPARE_PART', 'Bosch', 'Oil filter, fits most Toyota models', 50, 25000.00, 10, 0),
  (8, 'Spark plugs set of 4', 'SPARE_PART', 'NGK', 'Spark plugs, set of 4', 23, 60000.00, 5, 0),
  (9, 'Alternator (Toyota Hilux/Prado)', 'SPARE_PART', 'Denso', 'Alternator for Toyota Hilux and Prado', 2, 450000.00, 2, 0),
  (10, 'Shock absorber front (Toyota Noah)', 'SPARE_PART', 'KYB', 'Front shock absorber for Toyota Noah', 6, 180000.00, 4, 0);

-- ---------- Import batches (purchase costs are kept per batch; note brake pads in batches 3 and 5) ----------
INSERT INTO import_batches (id, batch_number, supplier_id, country_of_origin, import_date, total_value, notes) VALUES
  (1, 'BATCH-2026-0001', 1, 'Italy', '2026-10-05', 7560000.00, 'First container of the season'),
  (2, 'BATCH-2026-0002', 3, 'Japan', '2026-10-20', 6450000.00, 'Used tyres, graded and sorted in Osaka'),
  (3, 'BATCH-2026-0003', 2, 'Germany', '2026-11-10', 2940000.00, NULL),
  (4, 'BATCH-2026-0004', 4, 'Kenya', '2026-11-18', 1720000.00, 'Collected at the Malaba border'),
  (5, 'BATCH-2026-0005', 5, 'China', '2026-11-20', 1520000.00, 'Brake pads cost less than the German batch');

INSERT INTO import_batch_items (id, import_batch_id, product_id, quantity, unit_purchase_cost, unit_selling_price, line_total) VALUES
  (1, 1, 1, 20, 210000.00, 350000.00, 4200000.00),
  (2, 1, 2, 12, 280000.00, 420000.00, 3360000.00),
  (3, 2, 3, 15, 190000.00, 300000.00, 2850000.00),
  (4, 2, 4, 40, 45000.00, 90000.00, 1800000.00),
  (5, 2, 5, 30, 60000.00, 110000.00, 1800000.00),
  (6, 3, 6, 30, 48000.00, 85000.00, 1440000.00),
  (7, 3, 9, 5, 300000.00, 450000.00, 1500000.00),
  (8, 4, 10, 8, 110000.00, 180000.00, 880000.00),
  (9, 4, 8, 24, 35000.00, 60000.00, 840000.00),
  (10, 5, 7, 60, 12000.00, 25000.00, 720000.00),
  (11, 5, 6, 20, 40000.00, 85000.00, 800000.00);

-- ---------- Sales (unit_price is the price at the time of sale) ----------
INSERT INTO sales (id, invoice_number, customer_id, sale_date, total_amount) VALUES
  (1, 'INV-20261124-0001', 1, '2026-11-24 10:15:00', 1650000.00),
  (2, 'INV-20261126-0001', 2, '2026-11-26 14:40:00', 180000.00),
  (3, 'INV-20261128-0001', 3, '2026-11-28 09:05:00', 2300000.00),
  (4, 'INV-20261130-0001', 4, '2026-11-30 16:20:00', 230000.00),
  (5, 'INV-20261201-0001', 5, '2026-12-01 11:30:00', 2520000.00),
  (6, 'INV-20261203-0001', 1, '2026-12-03 08:50:00', 1860000.00),
  (7, 'INV-20261205-0001', 6, '2026-12-05 15:10:00', 350000.00);

INSERT INTO sale_items (id, sale_id, product_id, quantity, unit_price, line_total) VALUES
  (1, 1, 1, 4, 350000.00, 1400000.00),
  (2, 1, 7, 10, 25000.00, 250000.00),
  (3, 2, 4, 2, 90000.00, 180000.00),
  (4, 3, 5, 10, 110000.00, 1100000.00),
  (5, 3, 3, 4, 300000.00, 1200000.00),
  (6, 4, 6, 2, 85000.00, 170000.00),
  (7, 4, 8, 1, 60000.00, 60000.00),
  (8, 5, 2, 6, 420000.00, 2520000.00),
  (9, 6, 9, 3, 450000.00, 1350000.00),
  (10, 6, 6, 6, 85000.00, 510000.00),
  (11, 7, 1, 1, 350000.00, 350000.00);

-- ---------- Payments (sale 4 has none: a fully deferred sale) ----------
INSERT INTO payments (id, sale_id, amount_paid, payment_method, payment_date, reference_number) VALUES
  (1, 1, 1650000.00, 'CASH', '2026-11-24 10:20:00', 'RCPT-0001'),
  (2, 2, 180000.00, 'MOBILE_MONEY', '2026-11-26 14:45:00', 'MM-77120'),
  (3, 3, 1000000.00, 'BANK_TRANSFER', '2026-11-28 09:30:00', 'BT-20261128-01'),
  (4, 3, 500000.00, 'MOBILE_MONEY', '2026-12-02 12:00:00', 'MM-81934'),
  (5, 5, 1000000.00, 'BANK_TRANSFER', '2026-12-01 11:45:00', 'BT-20261201-02'),
  (6, 6, 1000000.00, 'CASH', '2026-12-03 09:00:00', 'RCPT-0002'),
  (7, 7, 350000.00, 'CASH', '2026-12-05 15:15:00', 'RCPT-0003');

-- ---------- Stock movements (imports.html, sales and two manual adjustments) ----------
INSERT INTO stock_movements (id, product_id, movement_type, quantity, movement_date, reference_type, reference_id, description) VALUES
  (1, 1, 'IMPORT', 20, '2026-10-05 09:00:00', 'IMPORT', 1, 'Import batch BATCH-2026-0001'),
  (2, 2, 'IMPORT', 12, '2026-10-05 09:00:00', 'IMPORT', 1, 'Import batch BATCH-2026-0001'),
  (3, 3, 'IMPORT', 15, '2026-10-20 09:00:00', 'IMPORT', 2, 'Import batch BATCH-2026-0002'),
  (4, 4, 'IMPORT', 40, '2026-10-20 09:00:00', 'IMPORT', 2, 'Import batch BATCH-2026-0002'),
  (5, 5, 'IMPORT', 30, '2026-10-20 09:00:00', 'IMPORT', 2, 'Import batch BATCH-2026-0002'),
  (6, 6, 'IMPORT', 30, '2026-11-10 09:00:00', 'IMPORT', 3, 'Import batch BATCH-2026-0003'),
  (7, 9, 'IMPORT', 5, '2026-11-10 09:00:00', 'IMPORT', 3, 'Import batch BATCH-2026-0003'),
  (8, 10, 'IMPORT', 8, '2026-11-18 09:00:00', 'IMPORT', 4, 'Import batch BATCH-2026-0004'),
  (9, 8, 'IMPORT', 24, '2026-11-18 09:00:00', 'IMPORT', 4, 'Import batch BATCH-2026-0004'),
  (10, 7, 'IMPORT', 60, '2026-11-20 09:00:00', 'IMPORT', 5, 'Import batch BATCH-2026-0005'),
  (11, 6, 'IMPORT', 20, '2026-11-20 09:00:00', 'IMPORT', 5, 'Import batch BATCH-2026-0005'),
  (12, 4, 'ADJUSTMENT_IN', 1, '2026-11-22 16:00:00', 'ADJUSTMENT', NULL, 'Found during stock take: miscounted on receipt'),
  (13, 1, 'SALE', 4, '2026-11-24 10:15:00', 'SALE', 1, 'Sale INV-20261124-0001'),
  (14, 7, 'SALE', 10, '2026-11-24 10:15:00', 'SALE', 1, 'Sale INV-20261124-0001'),
  (15, 4, 'SALE', 2, '2026-11-26 14:40:00', 'SALE', 2, 'Sale INV-20261126-0001'),
  (16, 5, 'SALE', 10, '2026-11-28 09:05:00', 'SALE', 3, 'Sale INV-20261128-0001'),
  (17, 3, 'SALE', 4, '2026-11-28 09:05:00', 'SALE', 3, 'Sale INV-20261128-0001'),
  (18, 6, 'SALE', 2, '2026-11-30 16:20:00', 'SALE', 4, 'Sale INV-20261130-0001'),
  (19, 8, 'SALE', 1, '2026-11-30 16:20:00', 'SALE', 4, 'Sale INV-20261130-0001'),
  (20, 10, 'ADJUSTMENT_OUT', 2, '2026-11-30 17:00:00', 'ADJUSTMENT', NULL, 'Damaged in storage (water leak)'),
  (21, 2, 'SALE', 6, '2026-12-01 11:30:00', 'SALE', 5, 'Sale INV-20261201-0001'),
  (22, 9, 'SALE', 3, '2026-12-03 08:50:00', 'SALE', 6, 'Sale INV-20261203-0001'),
  (23, 6, 'SALE', 6, '2026-12-03 08:50:00', 'SALE', 6, 'Sale INV-20261203-0001'),
  (24, 1, 'SALE', 1, '2026-12-05 15:10:00', 'SALE', 7, 'Sale INV-20261205-0001');

-- ---------- Tire clinic ----------
INSERT INTO clinic_services (id, name, description, standard_charge) VALUES
  (1, 'Puncture repair', 'Plug and patch for a punctured tyre', 15000.00),
  (2, 'Wheel balancing', 'Per wheel', 12000.00),
  (3, 'Tyre fitting', 'Fitting one tyre on a rim', 10000.00),
  (4, 'Wheel alignment', 'Four-wheel alignment', 50000.00),
  (5, 'Valve replacement', 'Tubeless valve replacement', 5000.00),
  (6, 'Vulcanizing', 'Hot patch for sidewall or tread damage', 20000.00);

INSERT INTO clinic_jobs (id, job_number, customer_id, vehicle_registration, tyre_description, reported_problem, status, received_date, completed_date, total_charge) VALUES
  (1, 'JOB-20261125-0001', 4, 'UBA 123X', 'Front left 205/55R16 Michelin', 'Slow puncture', 'COLLECTED', '2026-11-25 09:00:00', '2026-11-25 11:00:00', 20000.00),
  (2, 'JOB-20261129-0001', 3, 'UAX 456K', 'Rear tyres 195/65R15 (two)', 'Uneven wear and vibration at speed', 'COLLECTED', '2026-11-29 08:30:00', '2026-11-29 15:00:00', 74000.00),
  (3, 'JOB-20261202-0001', 2, 'UCD 889B', 'Rear right 225/45R17', 'Sidewall bulge and slow leak', 'COMPLETED', '2026-12-02 10:00:00', '2026-12-04 14:00:00', 30000.00),
  (4, 'JOB-20261204-0001', 6, 'UBF 102M', 'Spare tyre 195/65R15', 'Flat, nail in the tread', 'IN_PROGRESS', '2026-12-04 09:30:00', NULL, 15000.00),
  (5, 'JOB-20261205-0001', 5, 'UBK 771T', 'Front tyres x2, 295/80R22.5', 'Heavy vibration while driving, inspection needed', 'RECEIVED', '2026-12-05 10:45:00', NULL, 0.00),
  (6, 'JOB-20261205-0002', 1, NULL, 'Spare tyre 195/65R15', 'Customer asked for a price estimate only', 'CANCELLED', '2026-12-05 12:00:00', NULL, 0.00);

INSERT INTO clinic_job_services (id, clinic_job_id, clinic_service_id, quantity, charge, line_total) VALUES
  (1, 1, 1, 1, 15000.00, 15000.00),
  (2, 1, 5, 1, 5000.00, 5000.00),
  (3, 2, 4, 1, 50000.00, 50000.00),
  (4, 2, 2, 2, 12000.00, 24000.00),
  (5, 3, 6, 1, 20000.00, 20000.00),
  (6, 3, 3, 1, 10000.00, 10000.00),
  (7, 4, 1, 1, 15000.00, 15000.00);

INSERT INTO clinic_payments (id, clinic_job_id, amount_paid, payment_method, payment_date, reference_number) VALUES
  (1, 1, 20000.00, 'CASH', '2026-11-25 11:30:00', 'CRCPT-0001'),
  (2, 2, 74000.00, 'MOBILE_MONEY', '2026-11-29 15:20:00', 'MM-79055'),
  (3, 3, 10000.00, 'CASH', '2026-12-02 10:10:00', 'CRCPT-0002');

COMMIT;
