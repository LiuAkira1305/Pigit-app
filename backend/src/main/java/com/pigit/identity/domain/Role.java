package com.pigit.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles")
public class Role {

    @Id
    @Column(name = "role_id", columnDefinition = "TINYINT")
    private Short roleId;

    @Column(name = "role_code", nullable = false, unique = true, length = 20)
    private String roleCode;

    @Column(name = "role_name", nullable = false, length = 50)
    private String roleName;

    protected Role() {
    }

    public Short getRoleId() {
        return roleId;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public String getRoleName() {
        return roleName;
    }

    public boolean isUniqueRole() {
        return "ADMIN".equals(roleCode) || "SENIOR_STAFF".equals(roleCode);
    }

    public boolean isAdmin() {
        return "ADMIN".equals(roleCode);
    }
}
