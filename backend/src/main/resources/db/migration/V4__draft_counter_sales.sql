-- Counter-sale drafts: Senior records walk-in purchase while Admin is away.
-- On Admin confirm → order + stock FIFO + DEBT (+ PAYMENT if cash).

ALTER TABLE draft_ledgers
  ADD COLUMN draft_kind VARCHAR(20) NOT NULL DEFAULT 'MANUAL'
    COMMENT 'MANUAL | COUNTER_SALE'
    AFTER note;

CREATE TABLE IF NOT EXISTS draft_counter_sales (
  draft_id     BIGINT NOT NULL PRIMARY KEY,
  cash_amount  BIGINT NOT NULL DEFAULT 0,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_dcs_cash CHECK (cash_amount >= 0),
  CONSTRAINT fk_dcs_draft FOREIGN KEY (draft_id) REFERENCES draft_ledgers (draft_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS draft_counter_sale_items (
  item_id     BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  draft_id    BIGINT NOT NULL,
  product_id  BIGINT NOT NULL,
  qty         INT    NOT NULL,
  unit_price  BIGINT NOT NULL,
  KEY idx_dcsi_draft (draft_id),
  CONSTRAINT chk_dcsi_qty CHECK (qty > 0 AND unit_price >= 0),
  CONSTRAINT fk_dcsi_draft   FOREIGN KEY (draft_id)   REFERENCES draft_ledgers (draft_id) ON DELETE CASCADE,
  CONSTRAINT fk_dcsi_product FOREIGN KEY (product_id) REFERENCES products (product_id)
) ENGINE=InnoDB;
