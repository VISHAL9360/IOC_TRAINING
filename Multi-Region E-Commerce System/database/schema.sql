-- Standalone MySQL 8 Database Setup Script for Multi-Region E-Commerce System
-- Note: Flyway automatically executes V1__initial_schema.sql and V2__seed_data.sql on backend startup.
-- Use this file if you want to inspect or provision the database manually.

CREATE DATABASE IF NOT EXISTS multiregion_ecommerce_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE multiregion_ecommerce_db;

-- Tables created by Flyway V1:
--   users, regions, categories, products, regional_inventory,
--   cart_items, orders, order_items, order_status_history, audit_logs
-- See backend/src/main/resources/db/migration/V1__initial_schema.sql for full DDL.
