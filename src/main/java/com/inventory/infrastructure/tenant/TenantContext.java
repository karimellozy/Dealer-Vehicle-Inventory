package com.inventory.infrastructure.tenant;

import com.inventory.domain.enums.Role;

/**
 * Thread-local holder for the current request's tenant ID and role.
 * Populated by {@link TenantFilter} and cleared after each request.
 */
public final class TenantContext {

    private static final ThreadLocal<String> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<Role> ROLE = new ThreadLocal<>();

    private TenantContext() {}

    public static String getTenantId() {
        return TENANT_ID.get();
    }

    public static void setTenantId(String tenantId) {
        TENANT_ID.set(tenantId);
    }

    public static Role getRole() {
        return ROLE.get();
    }

    public static void setRole(Role role) {
        ROLE.set(role);
    }

    public static void clear() {
        TENANT_ID.remove();
        ROLE.remove();
    }
}
