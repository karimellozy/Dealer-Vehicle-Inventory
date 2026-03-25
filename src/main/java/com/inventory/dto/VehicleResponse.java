package com.inventory.dto;

import com.inventory.domain.enums.VehicleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleResponse {

    private UUID id;
    private String tenantId;
    private UUID dealerId;
    private String model;
    private BigDecimal price;
    private VehicleStatus status;
}
