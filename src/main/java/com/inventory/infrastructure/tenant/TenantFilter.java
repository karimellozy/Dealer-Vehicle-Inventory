package com.inventory.infrastructure.tenant;

import com.inventory.domain.enums.Role;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Servlet filter that extracts X-Tenant-Id and X-Role headers from every request,
 * stores them in {@link TenantContext}, and rejects requests missing a tenant ID
 * with 400 Bad Request.
 */
@Component
@Order(1)
public class TenantFilter implements Filter {

    private static final String TENANT_HEADER = "X-Tenant-Id";
    private static final String ROLE_HEADER = "X-Role";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpRes = (HttpServletResponse) response;

        String path = httpReq.getRequestURI();
        if (path.startsWith("/h2-console")) {
            chain.doFilter(request, response);
            return;
        }

        String tenantId = httpReq.getHeader(TENANT_HEADER);
        if (tenantId == null || tenantId.isBlank()) {
            httpRes.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            httpRes.setContentType("application/json");
            httpRes.getWriter().write("{\"error\":\"Missing required header: X-Tenant-Id\"}");
            return;
        }

        TenantContext.setTenantId(tenantId.trim());

        String roleHeader = httpReq.getHeader(ROLE_HEADER);
        if (roleHeader != null && !roleHeader.isBlank()) {
            try {
                TenantContext.setRole(Role.valueOf(roleHeader.trim().toUpperCase()));
            } catch (IllegalArgumentException e) {
                TenantContext.setRole(Role.USER);
            }
        } else {
            TenantContext.setRole(Role.USER);
        }

        try {
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}
