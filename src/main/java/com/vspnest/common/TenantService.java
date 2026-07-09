package com.vspnest.common;

import com.vspnest.user.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class TenantService {

    /**
     * Returns the effective tenant ID for the given user.
     * - For SUPER_ADMIN users: their own ID (they ARE the tenant)
     * - For all other roles: their superAdminId
     */
    public Long getTenantId(User user) {
        if (user == null) return null;
        return user.getTenantId();
    }

    /**
     * Returns the currently authenticated user from SecurityContextHolder.
     */
    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof User) {
            return (User) auth.getPrincipal();
        }
        return null;
    }

    /**
     * Whether the given user can access data belonging to the given tenant.
     */
    public boolean isAccessible(User user, Long targetTenantId) {
        Long tenantId = getTenantId(user);
        return tenantId != null && tenantId.equals(targetTenantId);
    }
}