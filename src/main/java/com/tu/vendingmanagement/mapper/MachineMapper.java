package com.tu.vendingmanagement.mapper;

import com.tu.vendingmanagement.dto.MachineResponse;
import com.tu.vendingmanagement.model.VendingMachine;
import org.springframework.stereotype.Component;

@Component
public class MachineMapper {

    public MachineResponse toResponse(VendingMachine machine) {
        return new MachineResponse(
                machine.getId(),
                machine.getCode(),
                machine.getName(),
                machine.getAddress(),
                machine.getLatitude(),
                machine.getLongitude(),
                machine.getStatus(),
                machine.getCreatedAt(),
                machine.getUpdatedAt()
        );
    }
}
