package com.tu.vendingmanagement.service;

import com.tu.vendingmanagement.dto.MachineRequest;
import com.tu.vendingmanagement.dto.MachineResponse;
import com.tu.vendingmanagement.exception.BadRequestException;
import com.tu.vendingmanagement.exception.ConflictException;
import com.tu.vendingmanagement.exception.NotFoundException;
import com.tu.vendingmanagement.mapper.MachineMapper;
import com.tu.vendingmanagement.model.MachineStatus;
import com.tu.vendingmanagement.model.VendingMachine;
import com.tu.vendingmanagement.repository.MachineRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MachineService {

    private final MachineRepository machineRepository;
    private final MachineMapper mapper;

    public MachineService(MachineRepository machineRepository, MachineMapper mapper) {
        this.machineRepository = machineRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<MachineResponse> all() {
        return machineRepository.findByStatusNot(MachineStatus.DEPRECATED).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MachineResponse get(Long id) {
        return mapper.toResponse(findMachine(id));
    }

    @Transactional
    public MachineResponse create(MachineRequest request) {
        validateUniqueCode(request.code());

        VendingMachine machine = new VendingMachine(
                request.code(),
                request.name(),
                request.address(),
                request.latitude(),
                request.longitude()
        );

        machine.setStatus(request.status());

        return mapper.toResponse(machineRepository.save(machine));
    }

    @Transactional
    public MachineResponse updateMachine(Long id, MachineRequest request) {
        VendingMachine machine = findMachine(id);

        if (!machine.getCode().equals(request.code())) {
            validateUniqueCode(request.code());
        }

        machine.setCode(request.code());
        machine.setName(request.name());
        machine.setAddress(request.address());
        machine.setLatitude(request.latitude());
        machine.setLongitude(request.longitude());
        machine.setStatus(request.status());

        return mapper.toResponse(machineRepository.saveAndFlush(machine));
    }

    @Transactional
    public void deprecate(Long id) {
        VendingMachine machine = findMachine(id);

        if (machine.getStatus() == MachineStatus.DEPRECATED) {
            throw new ConflictException("Machine is already deprecated");
        }

        machine.setStatus(MachineStatus.DEPRECATED);
        machineRepository.save(machine);
    }

    private VendingMachine findMachine(Long id) {
        return machineRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Machine not found"));
    }

    private void validateUniqueCode(String code) {
        if (machineRepository.existsByCode(code)) {
            throw new BadRequestException("Machine code already exists");
        }
    }
}
