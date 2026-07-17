package com.workpulse.common.security;

public final class TenantContext {

    private static final ThreadLocal<TenantInfo> CURRENT_USER =
            new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setCurrentUser(TenantInfo tenantInfo) {
        CURRENT_USER.set(tenantInfo);
    }

    public static TenantInfo getCurrentUser() {
        return CURRENT_USER.get();
    }

    public static void clear() {
        CURRENT_USER.remove();
    }

}