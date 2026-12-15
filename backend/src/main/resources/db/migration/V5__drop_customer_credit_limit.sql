-- Remove customer credit-limit feature (no longer used in business rules).
ALTER TABLE customers DROP COLUMN credit_limit;
