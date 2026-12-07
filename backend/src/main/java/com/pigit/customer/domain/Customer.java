package com.pigit.customer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "address_text", nullable = false, length = 500)
    private String addressText;

    @Column(name = "user_id", unique = true)
    private Long userId;

    @Column(name = "credit_limit", nullable = false)
    private Long creditLimit = 80_000_000L;

    @Column(name = "tier", nullable = false, length = 60)
    private String tier = "Hộ chăn nuôi lẻ";

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = Boolean.TRUE;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Customer() {
    }

    public Customer(String fullName, String phone, String addressText, Long creditLimit, String tier, String note) {
        this.fullName = fullName;
        this.phone = phone;
        this.addressText = addressText;
        this.creditLimit = creditLimit != null ? creditLimit : 50_000_000L;
        this.tier = (tier != null && !tier.isBlank()) ? tier : "Hộ chăn nuôi lẻ";
        this.note = note;
        this.isActive = Boolean.TRUE;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.isActive == null) {
            this.isActive = Boolean.TRUE;
        }
        if (this.creditLimit == null) {
            this.creditLimit = 80_000_000L;
        }
        if (this.tier == null || this.tier.isBlank()) {
            this.tier = "Hộ chăn nuôi lẻ";
        }
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddressText() {
        return addressText;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(Long creditLimit) {
        this.creditLimit = creditLimit;
    }

    public String getTier() {
        return tier;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public String getNote() {
        return note;
    }
}
