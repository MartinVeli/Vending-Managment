package com.tu.vendingmanagement.dto;

import com.tu.vendingmanagement.model.MachineStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MachineResponse(
        Long id,
        String code,
        String name,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        MachineStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
