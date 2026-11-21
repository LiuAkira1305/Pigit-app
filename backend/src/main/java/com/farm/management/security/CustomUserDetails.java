package com.farm.management.security;

import com.farm.management.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;

@Getter
public class CustomUserDetails implements UserDetails {

    private final Long userId;
    private final String fullName;
    private final String phone;
    private final String password;
    private final String roleCode;
    private final boolean active;
    private final LocalDateTime lockedUntil;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        this.userId = user.getUserId();
        this.fullName = user.getFullName();
        this.phone = user.getPhone();
        this.password = user.getPasswordHash();
        this.roleCode = user.getRole() != null ? user.getRole().getRoleCode() : "CUSTOMER";
        this.active = Boolean.TRUE.equals(user.getIsActive());
        this.lockedUntil = user.getLockedUntil();
        this.authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + this.roleCode)
        );
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return phone;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        if (lockedUntil == null) {
            return true;
        }
        return LocalDateTime.now().isAfter(lockedUntil);
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
