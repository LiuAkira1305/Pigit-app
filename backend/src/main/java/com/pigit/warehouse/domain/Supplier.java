package com.pigit.warehouse.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "suppliers")
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "supplier_id")
    private Long supplierId;

    @Column(name = "supplier_name", nullable = false, unique = true, length = 150)
    private String supplierName;

    @Column(name = "phone", length = 20)
    private String phone;

    protected Supplier() {
    }

    public static Supplier create(String supplierName, String phone) {
        if (supplierName == null || supplierName.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên nhà cung cấp không được để trống.");
        }
        Supplier s = new Supplier();
        s.supplierName = supplierName.trim();
        s.phone = normalize(phone);
        return s;
    }

    public void update(String supplierName, String phone) {
        if (supplierName == null || supplierName.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên nhà cung cấp không được để trống.");
        }
        this.supplierName = supplierName.trim();
        this.phone = normalize(phone);
    }

    private static String normalize(String v) {
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        return v.trim();
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public String getPhone() {
        return phone;
    }
}
