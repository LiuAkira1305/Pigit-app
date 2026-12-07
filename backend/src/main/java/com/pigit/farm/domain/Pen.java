package com.pigit.farm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "pens")
public class Pen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pen_id")
    private Long penId;

    @Column(name = "farm_id", nullable = false)
    private Long farmId;

    @Column(name = "pen_name", nullable = false, length = 50)
    private String penName;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = Boolean.TRUE;

    protected Pen() {
    }

    public Pen(Long farmId, String penName) {
        this.farmId = farmId;
        this.penName = penName;
        this.isActive = Boolean.TRUE;
    }

    @PrePersist
    void onCreate() {
        if (this.isActive == null) {
            this.isActive = Boolean.TRUE;
        }
    }

    public Long getPenId() {
        return penId;
    }

    public Long getFarmId() {
        return farmId;
    }

    public String getPenName() {
        return penName;
    }

    public Boolean getIsActive() {
        return isActive;
    }
}
