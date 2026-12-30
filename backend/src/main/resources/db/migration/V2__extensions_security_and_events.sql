-- =====================================================================
-- PIGIT - FLYWAY V2: PROFILE EXTENSIONS, REFRESH TOKENS & MODULITH EVENTS
-- =====================================================================

-- 1. Operational profile extensions (moved out of DataSeeder)
ALTER TABLE users
  ADD COLUMN email VARCHAR(120) NULL AFTER phone;

ALTER TABLE customers
  ADD COLUMN credit_limit BIGINT NOT NULL DEFAULT 80000000 AFTER address_text,
  ADD COLUMN tier VARCHAR(60) NOT NULL DEFAULT 'Hộ chăn nuôi lẻ' AFTER credit_limit;

-- 2. Rotating refresh tokens (Architecture 1.9.1)
CREATE TABLE IF NOT EXISTS refresh_tokens (
  token_id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id          BIGINT       NOT NULL,
  family_id        VARCHAR(36)  NOT NULL,
  token_hash       VARCHAR(64)  NOT NULL,
  expires_at       DATETIME     NOT NULL,
  revoked_at       DATETIME     NULL,
  replaced_by_hash VARCHAR(64)  NULL,
  ip_address       VARCHAR(45)  NULL,
  user_agent       VARCHAR(255) NULL,
  created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_rt_hash (token_hash),
  KEY idx_rt_user (user_id),
  KEY idx_rt_family (family_id),
  KEY idx_rt_expires (expires_at),
  CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users (user_id)
) ENGINE=InnoDB;

-- 3. Spring Modulith JDBC Event Publication Registry (MySQL 8)
CREATE TABLE IF NOT EXISTS event_publication (
  id               VARCHAR(36)   NOT NULL,
  listener_id      VARCHAR(512)  NOT NULL,
  event_type       VARCHAR(512)  NOT NULL,
  serialized_event VARCHAR(4000) NOT NULL,
  publication_date TIMESTAMP(6)  NOT NULL,
  completion_date  TIMESTAMP(6)  NULL,
  PRIMARY KEY (id),
  INDEX event_publication_serialized_event_hash_idx USING HASH (serialized_event(255)),
  INDEX event_publication_by_completion_date_idx (completion_date)
) ENGINE=InnoDB;
