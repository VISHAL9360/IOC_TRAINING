-- Flyway Migration V2: Seed Regions, Categories, Products, Regional Inventories, Demo Users & Orders
-- Default demo password for all seeded accounts: Password@123

INSERT INTO regions (id, region_code, name, currency_code, currency_symbol, exchange_rate_from_usd, tax_rate_percent, shipping_base_fee, estimated_delivery_days, warehouse_code, warehouse_city, active) VALUES
(1, 'US-EAST', 'North America (US East)', 'USD', '$', 1.0000, 8.25, 9.99, 2, 'WH-US-IAD', 'Ashburn, VA', TRUE),
(2, 'EU-WEST', 'Europe (EU West)', 'EUR', '€', 0.9200, 20.00, 8.50, 3, 'WH-EU-DUB', 'Dublin, Ireland', TRUE),
(3, 'AP-SOUTH', 'India (AP South)', 'INR', '₹', 84.5000, 18.00, 99.00, 2, 'WH-AP-BOM', 'Mumbai, India', TRUE),
(4, 'AP-EAST', 'Japan (AP East)', 'JPY', '¥', 152.0000, 10.00, 850.00, 2, 'WH-AP-NRT', 'Tokyo, Japan', TRUE);

INSERT INTO categories (id, name, slug, description, active) VALUES
(1, 'Electronics', 'electronics', 'Audio, displays, docking hubs, and portable computing devices.', TRUE),
(2, 'Workspace & Ergonomics', 'workspace-ergonomics', 'Mechanical keyboards, stands, lighting, and desk essentials.', TRUE),
(3, 'Smart Home', 'smart-home', 'Connected sensors, climate hubs, and smart energy monitors.', TRUE),
(4, 'Travel & Mobility', 'travel-mobility', 'GaN chargers, travel routers, and modular backpacks.', TRUE);

INSERT INTO products (id, sku, name, slug, brand, description, base_price_usd, image_url, category_id, active) VALUES
(1, 'GC-AUD-101', 'AeroPulse ANC Wireless Headphones', 'aeropulse-anc-headphones', 'SoundCore Pro',
 'Studio-grade hybrid active noise cancellation with 45-hour battery life and multipoint Bluetooth 5.4.', 199.00, NULL, 1, TRUE),
(2, 'GC-HUB-204', 'ThunderDock 12-in-1 USB4 Workstation Hub', 'thunderdock-usb4-hub', 'VoltEdge',
 'Dual 4K60 display output, 100W PD pass-through charging, 2.5GbE Ethernet, and UHS-II SD reader.', 149.00, NULL, 1, TRUE),
(3, 'GC-KEY-305', 'TactilePro 75% Low-Profile Mechanical Keyboard', 'tactilepro-75-keyboard', 'KeyForge',
 'Hot-swappable aluminum frame with tri-mode wireless connectivity and PBT keycaps.', 129.00, NULL, 2, TRUE),
(4, 'GC-LMP-402', 'LuminaBar Monitor Light & Ambient Sensor', 'luminabar-monitor-light', 'DeskCraft',
 'Asymmetric glare-free optical beam with wireless rotary dimmer and auto-brightness calibration.', 79.00, NULL, 2, TRUE),
(5, 'GC-HOM-501', 'ClimaSense Wi-Fi Air Quality & Temp Monitor', 'climasense-air-monitor', 'AeroNest',
 'Real-time CO2, PM2.5, VOC, humidity, and temperature telemetry with Matter smart-home support.', 89.00, NULL, 3, TRUE),
(6, 'GC-HOM-512', 'WattGuard Smart Energy Surge Strip (6-Outlet)', 'wattguard-smart-strip', 'AeroNest',
 'Per-outlet power metering, surge protection, and automated standby cutoff schedules.', 54.00, NULL, 3, TRUE),
(7, 'GC-TRV-601', 'OmniVolt 140W GaN Global Travel Adapter', 'omnivolt-140w-gan', 'NomadTech',
 'Universal US/EU/UK/JP interchangeable plugs with 3x USB-C PD 3.1 ports for global travelers.', 75.00, NULL, 4, TRUE),
(8, 'GC-TRV-618', 'TransitPack 28L Weatherproof Tech Backpack', 'transitpack-28l-backpack', 'NomadTech',
 'Cordura ballistic nylon, suspended 16-inch laptop vault, and RFID passport pocket.', 115.00, NULL, 4, TRUE);

-- Multi-region inventory: intentionally includes local price overrides, low stock, and regional out-of-stock scenarios
INSERT INTO regional_inventory (id, product_id, region_id, stock_quantity, reserved_quantity, reorder_threshold, local_price_override) VALUES
(1, 1, 1, 48, 2, 12, NULL),
(2, 1, 2, 24, 1, 10, 179.00),
(3, 1, 3, 6, 0, 10, 15999.00),
(4, 1, 4, 19, 0, 8, NULL),

(5, 2, 1, 35, 1, 10, NULL),
(6, 2, 2, 5, 0, 10, NULL),
(7, 2, 3, 28, 2, 10, 11999.00),
(8, 2, 4, 14, 0, 8, NULL),

(9, 3, 1, 42, 0, 10, NULL),
(10, 3, 2, 18, 0, 8, NULL),
(11, 3, 3, 22, 1, 10, 10499.00),
(12, 3, 4, 0, 0, 8, NULL),

(13, 4, 1, 60, 0, 15, NULL),
(14, 4, 2, 32, 0, 12, NULL),
(15, 4, 3, 40, 0, 12, NULL),
(16, 4, 4, 27, 0, 10, 11500.00),

(17, 5, 1, 20, 0, 10, NULL),
(18, 5, 2, 4, 0, 8, NULL),
(19, 5, 3, 15, 0, 8, NULL),
(20, 5, 4, 11, 0, 6, NULL),

(21, 6, 1, 55, 0, 12, NULL),
(22, 6, 2, 29, 0, 10, NULL),
(23, 6, 3, 33, 0, 12, 4299.00),
(24, 6, 4, 8, 0, 10, NULL),

(25, 7, 1, 72, 1, 15, NULL),
(26, 7, 2, 44, 0, 12, NULL),
(27, 7, 3, 51, 0, 15, 5999.00),
(28, 7, 4, 38, 0, 10, NULL),

(29, 8, 1, 16, 0, 8, NULL),
(30, 8, 2, 12, 0, 8, NULL),
(31, 8, 3, 3, 0, 8, NULL),
(32, 8, 4, 14, 0, 8, NULL);

-- Demo Users (Password for all: Password@123)
INSERT INTO users (id, full_name, email, password, phone, role, preferred_region_code, account_status) VALUES
(1, 'Vikram Sharma (Global Admin)', 'admin@globecart.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+1-415-555-0100', 'ADMIN', 'US-EAST', 'ACTIVE'),
(2, 'Claire Moreau (EU Regional Mgr)', 'manager.eu@globecart.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+353-1-555-0142', 'REGIONAL_MANAGER', 'EU-WEST', 'ACTIVE'),
(3, 'Ananya Rao (India Regional Mgr)', 'manager.in@globecart.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+91-98200-55103', 'REGIONAL_MANAGER', 'AP-SOUTH', 'ACTIVE'),
(4, 'Rohan Verma (Customer)', 'customer@globecart.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+91-98450-11223', 'CUSTOMER', 'AP-SOUTH', 'ACTIVE'),
(5, 'Alex Carter (Customer)', 'alex.us@globecart.local', '$2a$10$.HKkQtVbmffrTuhrR3RuI.TDzxkCIu4sEBjQ9iT2JheG9PphvrFLu', '+1-646-555-0199', 'CUSTOMER', 'US-EAST', 'ACTIVE');

-- Sample Multi-Region Orders
INSERT INTO orders (
    id, order_number, user_id, region_id, region_code, currency_code, currency_symbol,
    exchange_rate_applied, tax_rate_percent, subtotal_amount, tax_amount, shipping_amount,
    total_amount, total_amount_usd, status, payment_method, payment_status,
    shipping_name, shipping_address, shipping_city, shipping_postal_code, shipping_phone,
    tracking_number, fulfillment_warehouse, notes, created_at, updated_at
) VALUES
(1, 'ORD-2026-00001', 4, 3, 'AP-SOUTH', 'INR', '₹', 84.5000, 18.00, 27998.00, 5039.64, 99.00,
 33136.64, 392.15, 'DELIVERED', 'UPI', 'CAPTURED',
 'Rohan Verma', '42 Indiranagar 100 Feet Rd', 'Bengaluru', '560038', '+91-98450-11223',
 'BLUEDART-IN-88241', 'WH-AP-BOM', 'Deliver during business hours',
 DATE_SUB(NOW(6), INTERVAL 4 DAY), DATE_SUB(NOW(6), INTERVAL 1 DAY)),

(2, 'ORD-2026-00002', 5, 1, 'US-EAST', 'USD', '$', 1.0000, 8.25, 328.00, 27.06, 9.99,
 365.05, 365.05, 'SHIPPED', 'CARD', 'CAPTURED',
 'Alex Carter', '350 Fifth Ave Suite 4100', 'New York', '10118', '+1-646-555-0199',
 'UPS-1Z999AA101234', 'WH-US-IAD', NULL,
 DATE_SUB(NOW(6), INTERVAL 2 DAY), DATE_SUB(NOW(6), INTERVAL 12 HOUR)),

(3, 'ORD-2026-00003', 4, 2, 'EU-WEST', 'EUR', '€', 0.9200, 20.00, 179.00, 35.80, 8.50,
 223.30, 242.72, 'CONFIRMED', 'SEPA', 'CAPTURED',
 'Rohan Verma (Office)', '14 Grand Canal Dock', 'Dublin', 'D02 R296', '+353-1-555-0881',
 NULL, 'WH-EU-DUB', 'EU office procurement',
 DATE_SUB(NOW(6), INTERVAL 14 HOUR), DATE_SUB(NOW(6), INTERVAL 8 HOUR)),

(4, 'ORD-2026-00004', 5, 4, 'AP-EAST', 'JPY', '¥', 152.0000, 10.00, 22900.00, 2290.00, 850.00,
 26040.00, 171.32, 'PENDING', 'CARD', 'CAPTURED',
 'Alex Carter', '1-1 Marunouchi Chiyoda-ku', 'Tokyo', '100-0005', '+81-3-5555-0120',
 NULL, 'WH-AP-NRT', NULL,
 DATE_SUB(NOW(6), INTERVAL 3 HOUR), DATE_SUB(NOW(6), INTERVAL 3 HOUR));

INSERT INTO order_items (id, order_id, product_id, product_sku, product_name, quantity, unit_price, line_total) VALUES
(1, 1, 1, 'GC-AUD-101', 'AeroPulse ANC Wireless Headphones', 1, 15999.00, 15999.00),
(2, 1, 2, 'GC-HUB-204', 'ThunderDock 12-in-1 USB4 Workstation Hub', 1, 11999.00, 11999.00),
(3, 2, 1, 'GC-AUD-101', 'AeroPulse ANC Wireless Headphones', 1, 199.00, 199.00),
(4, 2, 3, 'GC-KEY-305', 'TactilePro 75% Low-Profile Mechanical Keyboard', 1, 129.00, 129.00),
(5, 3, 1, 'GC-AUD-101', 'AeroPulse ANC Wireless Headphones', 1, 179.00, 179.00),
(6, 4, 7, 'GC-TRV-601', 'OmniVolt 140W GaN Global Travel Adapter', 1, 11400.00, 11400.00),
(7, 4, 4, 'GC-LMP-402', 'LuminaBar Monitor Light & Ambient Sensor', 1, 11500.00, 11500.00);

INSERT INTO order_status_history (id, order_id, old_status, new_status, changed_by, remarks, changed_at) VALUES
(1, 1, NULL, 'PENDING', 4, 'Order placed in AP-SOUTH (INR)', DATE_SUB(NOW(6), INTERVAL 4 DAY)),
(2, 1, 'PENDING', 'CONFIRMED', 3, 'Payment verified via UPI', DATE_SUB(NOW(6), INTERVAL 90 HOUR)),
(3, 1, 'CONFIRMED', 'SHIPPED', 3, 'Dispatched from WH-AP-BOM', DATE_SUB(NOW(6), INTERVAL 48 HOUR)),
(4, 1, 'SHIPPED', 'DELIVERED', 3, 'Signed by recipient', DATE_SUB(NOW(6), INTERVAL 1 DAY)),
(5, 2, NULL, 'PENDING', 5, 'Order placed in US-EAST (USD)', DATE_SUB(NOW(6), INTERVAL 2 DAY)),
(6, 2, 'PENDING', 'CONFIRMED', 1, 'Payment captured', DATE_SUB(NOW(6), INTERVAL 40 HOUR)),
(7, 2, 'CONFIRMED', 'SHIPPED', 1, 'Handed to UPS Ashburn', DATE_SUB(NOW(6), INTERVAL 12 HOUR)),
(8, 3, NULL, 'PENDING', 4, 'Order placed in EU-WEST (EUR)', DATE_SUB(NOW(6), INTERVAL 14 HOUR)),
(9, 3, 'PENDING', 'CONFIRMED', 2, 'Confirmed at WH-EU-DUB', DATE_SUB(NOW(6), INTERVAL 8 HOUR)),
(10, 4, NULL, 'PENDING', 5, 'Order placed in AP-EAST (JPY)', DATE_SUB(NOW(6), INTERVAL 3 HOUR));

INSERT INTO audit_logs (id, user_id, action, entity_type, entity_id, details, created_at) VALUES
(1, 1, 'SEED_INITIALIZED', 'SYSTEM', 1, 'Multi-region catalog and warehouse inventory seeded across 4 regions', DATE_SUB(NOW(6), INTERVAL 5 DAY)),
(2, 3, 'ORDER_SHIPPED', 'ORDER', 1, 'Order ORD-2026-00001 dispatched from WH-AP-BOM', DATE_SUB(NOW(6), INTERVAL 48 HOUR)),
(3, 2, 'ORDER_CONFIRMED', 'ORDER', 3, 'Order ORD-2026-00003 confirmed at WH-EU-DUB', DATE_SUB(NOW(6), INTERVAL 8 HOUR));
