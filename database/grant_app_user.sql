-- =====================================================================
-- PIGIT - LEAST-PRIVILEGE PRODUCTION DATABASE USER (Architecture 1.7.2)
-- Run as DBA / root AFTER Flyway migrations have been applied.
-- Replace CHANGE_ME_STRONG_PASSWORD (scripts/apply-app-grants.sh does this).
-- =====================================================================

CREATE USER IF NOT EXISTS 'pigit_app'@'%' IDENTIFIED BY 'CHANGE_ME_STRONG_PASSWORD';
ALTER USER 'pigit_app'@'%' IDENTIFIED BY 'CHANGE_ME_STRONG_PASSWORD';

-- Drop broad grants from MYSQL_USER bootstrap (ALL on pigit.*), then apply least privilege
REVOKE ALL PRIVILEGES ON pigit.* FROM 'pigit_app'@'%';

-- 1. Operational tables: standard CRUD
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.roles                 TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.users                 TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.refresh_tokens        TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.customers             TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.farms                 TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.employee_farms        TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.categories            TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.suppliers             TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.products              TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.import_batches        TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.import_details        TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.inventories           TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.trips                 TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.orders                TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.order_details         TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.trip_stops            TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.draft_ledgers         TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.draft_counter_sales   TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.draft_counter_sale_items TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.pens                  TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.pig_import_batches    TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.pig_batch_allocations TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.pig_health_reports    TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.pig_deaths            TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.pig_sales             TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.feed_usages           TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.salary_configs        TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.timesheets            TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.payrolls              TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.notifications         TO 'pigit_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON pigit.event_publication     TO 'pigit_app'@'%';

-- 2. Append-only ledger & audit tables: ONLY SELECT + INSERT (Layer 3 defense)
GRANT SELECT, INSERT ON pigit.main_ledgers      TO 'pigit_app'@'%';
GRANT SELECT, INSERT ON pigit.ledger_audit_logs TO 'pigit_app'@'%';
GRANT SELECT, INSERT ON pigit.audit_logs        TO 'pigit_app'@'%';
GRANT SELECT, INSERT ON pigit.stock_movements   TO 'pigit_app'@'%';

-- 3. Read-only views & Flyway history read
GRANT SELECT ON pigit.v_customer_balances    TO 'pigit_app'@'%';
GRANT SELECT ON pigit.v_customer_purchases   TO 'pigit_app'@'%';
GRANT SELECT ON pigit.v_stock_balances       TO 'pigit_app'@'%';
GRANT SELECT ON pigit.v_lot_balances         TO 'pigit_app'@'%';
GRANT SELECT ON pigit.v_expiring_lots        TO 'pigit_app'@'%';
GRANT SELECT ON pigit.v_low_stock            TO 'pigit_app'@'%';
GRANT SELECT ON pigit.v_pig_allocation_stats TO 'pigit_app'@'%';
GRANT SELECT ON pigit.v_allocation_costs     TO 'pigit_app'@'%';
GRANT SELECT ON pigit.v_farm_labor_cost      TO 'pigit_app'@'%';
GRANT SELECT ON pigit.flyway_schema_history  TO 'pigit_app'@'%';

FLUSH PRIVILEGES;
