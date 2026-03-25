package com.inventory.service;

import com.inventory.domain.entity.Dealer;
import com.inventory.domain.entity.Vehicle;
import com.inventory.domain.enums.SubscriptionType;
import com.inventory.domain.enums.VehicleStatus;
import com.inventory.dto.*;
import com.inventory.infrastructure.exception.BadRequestException;
import com.inventory.infrastructure.exception.CrossTenantAccessException;
import com.inventory.infrastructure.exception.ResourceNotFoundException;
import com.inventory.infrastructure.tenant.TenantContext;
import com.inventory.repository.DealerRepository;
import com.inventory.repository.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final DealerRepository dealerRepository;

    @Transactional
    public VehicleResponse create(CreateVehicleRequest request) {
        String tenantId = TenantContext.getTenantId();

        if (!dealerRepository.existsByIdAndTenantId(request.getDealerId(), tenantId)) {
            throw new ResourceNotFoundException(
                    "Dealer not found in your tenant: " + request.getDealerId());
        }

        Vehicle vehicle = Vehicle.builder()
                .tenantId(tenantId)
                .dealerId(request.getDealerId())
                .model(request.getModel())
                .price(request.getPrice())
                .status(request.getStatus())
                .build();

        vehicle = vehicleRepository.save(vehicle);
        return toResponse(vehicle);
    }

    @Transactional(readOnly = true)
    public VehicleResponse getById(UUID id) {
        String tenantId = TenantContext.getTenantId();
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + id));

        if (!vehicle.getTenantId().equals(tenantId)) {
            throw new CrossTenantAccessException("Access denied: cross-tenant access is not allowed");
        }
        return toResponse(vehicle);
    }

    @Transactional(readOnly = true)
    public Page<VehicleResponse> getAll(String model, VehicleStatus status,
                                         BigDecimal priceMin, BigDecimal priceMax,
                                         String subscriptionRaw, Pageable pageable) {
        String tenantId = TenantContext.getTenantId();
        SubscriptionType subscriptionFilter = parseSubscriptionFilter(subscriptionRaw);
        Specification<Vehicle> spec = buildSpecification(
                tenantId, model, status, priceMin, priceMax, subscriptionFilter);
        return vehicleRepository.findAll(spec, pageable).map(this::toResponse);
    }

    /**
     * Parses optional query param {@code subscription}. Empty/absent → no filter.
     * Uses explicit parsing so filtering is never skipped due to MVC enum binding quirks.
     */
    private static SubscriptionType parseSubscriptionFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase();
        try {
            return SubscriptionType.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid subscription: must be BASIC or PREMIUM");
        }
    }

    @Transactional
    public VehicleResponse update(UUID id, UpdateVehicleRequest request) {
        String tenantId = TenantContext.getTenantId();
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + id));

        if (!vehicle.getTenantId().equals(tenantId)) {
            throw new CrossTenantAccessException("Access denied: cross-tenant access is not allowed");
        }

        if (request.getModel() != null) {
            vehicle.setModel(request.getModel());
        }
        if (request.getPrice() != null) {
            vehicle.setPrice(request.getPrice());
        }
        if (request.getStatus() != null) {
            vehicle.setStatus(request.getStatus());
        }

        vehicle = vehicleRepository.save(vehicle);
        return toResponse(vehicle);
    }

    @Transactional
    public void delete(UUID id) {
        String tenantId = TenantContext.getTenantId();
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + id));

        if (!vehicle.getTenantId().equals(tenantId)) {
            throw new CrossTenantAccessException("Access denied: cross-tenant access is not allowed");
        }

        vehicleRepository.delete(vehicle);
    }

    private Specification<Vehicle> buildSpecification(String tenantId, String model,
                                                       VehicleStatus status,
                                                       BigDecimal priceMin,
                                                       BigDecimal priceMax,
                                                       SubscriptionType subscriptionFilter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("tenantId"), tenantId));

            if (subscriptionFilter != null) {
                Subquery<UUID> dealerIds = query.subquery(UUID.class);
                Root<Dealer> dealer = dealerIds.from(Dealer.class);
                dealerIds.select(dealer.get("id"));
                dealerIds.where(
                        cb.equal(dealer.get("tenantId"), tenantId),
                        cb.equal(dealer.get("subscriptionType"), subscriptionFilter));
                predicates.add(root.get("dealerId").in(dealerIds));
            }

            if (model != null && !model.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("model")),
                        "%" + model.toLowerCase() + "%"));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priceMin != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), priceMin));
            }
            if (priceMax != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), priceMax));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private VehicleResponse toResponse(Vehicle vehicle) {
        return VehicleResponse.builder()
                .id(vehicle.getId())
                .tenantId(vehicle.getTenantId())
                .dealerId(vehicle.getDealerId())
                .model(vehicle.getModel())
                .price(vehicle.getPrice())
                .status(vehicle.getStatus())
                .build();
    }
}
