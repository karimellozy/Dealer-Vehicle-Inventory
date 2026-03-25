package com.inventory.service;

import com.inventory.domain.entity.Dealer;
import com.inventory.domain.enums.Role;
import com.inventory.domain.enums.SubscriptionType;
import com.inventory.dto.*;
import com.inventory.infrastructure.exception.AccessDeniedException;
import com.inventory.infrastructure.exception.CrossTenantAccessException;
import com.inventory.infrastructure.exception.ResourceNotFoundException;
import com.inventory.infrastructure.tenant.TenantContext;
import com.inventory.repository.DealerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DealerService {

    private final DealerRepository dealerRepository;

    @Transactional
    public DealerResponse create(CreateDealerRequest request) {
        String tenantId = TenantContext.getTenantId();

        Dealer dealer = Dealer.builder()
                .tenantId(tenantId)
                .name(request.getName())
                .email(request.getEmail())
                .subscriptionType(request.getSubscriptionType())
                .build();

        dealer = dealerRepository.save(dealer);
        return toResponse(dealer);
    }

    @Transactional(readOnly = true)
    public DealerResponse getById(UUID id) {
        String tenantId = TenantContext.getTenantId();
        Dealer dealer = dealerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dealer not found: " + id));

        if (!dealer.getTenantId().equals(tenantId)) {
            throw new CrossTenantAccessException("Access denied: cross-tenant access is not allowed");
        }
        return toResponse(dealer);
    }

    @Transactional(readOnly = true)
    public Page<DealerResponse> getAll(Pageable pageable) {
        String tenantId = TenantContext.getTenantId();
        return dealerRepository.findAllByTenantId(tenantId, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public DealerResponse update(UUID id, UpdateDealerRequest request) {
        String tenantId = TenantContext.getTenantId();
        Dealer dealer = dealerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dealer not found: " + id));

        if (!dealer.getTenantId().equals(tenantId)) {
            throw new CrossTenantAccessException("Access denied: cross-tenant access is not allowed");
        }

        if (request.getName() != null) {
            dealer.setName(request.getName());
        }
        if (request.getEmail() != null) {
            dealer.setEmail(request.getEmail());
        }
        if (request.getSubscriptionType() != null) {
            dealer.setSubscriptionType(request.getSubscriptionType());
        }

        dealer = dealerRepository.save(dealer);
        return toResponse(dealer);
    }

    @Transactional
    public void delete(UUID id) {
        String tenantId = TenantContext.getTenantId();
        Dealer dealer = dealerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dealer not found: " + id));

        if (!dealer.getTenantId().equals(tenantId)) {
            throw new CrossTenantAccessException("Access denied: cross-tenant access is not allowed");
        }

        dealerRepository.delete(dealer);
    }

    /**
     * Overall (cross-tenant) count of dealers grouped by subscription type.
     * Requires GLOBAL_ADMIN role.
     */
    @Transactional(readOnly = true)
    public Map<String, Long> countBySubscription() {
        if (TenantContext.getRole() != Role.GLOBAL_ADMIN) {
            throw new AccessDeniedException("Only GLOBAL_ADMIN can access this endpoint");
        }

        List<Object[]> rows = dealerRepository.countBySubscriptionTypeGlobal();
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put(SubscriptionType.BASIC.name(), 0L);
        counts.put(SubscriptionType.PREMIUM.name(), 0L);

        for (Object[] row : rows) {
            SubscriptionType type = (SubscriptionType) row[0];
            Long count = (Long) row[1];
            counts.put(type.name(), count);
        }
        return counts;
    }

    private DealerResponse toResponse(Dealer dealer) {
        return DealerResponse.builder()
                .id(dealer.getId())
                .tenantId(dealer.getTenantId())
                .name(dealer.getName())
                .email(dealer.getEmail())
                .subscriptionType(dealer.getSubscriptionType())
                .build();
    }
}
