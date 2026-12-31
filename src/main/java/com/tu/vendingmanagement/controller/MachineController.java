package com.tu.vendingmanagement.controller;

import com.tu.vendingmanagement.dto.MachineRequest;
import com.tu.vendingmanagement.dto.MachineResponse;
import com.tu.vendingmanagement.service.MachineService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/machines")
public class MachineController {

    private final MachineService machineService;

    public MachineController(MachineService service) {
        this.machineService = service;
    }

    @GetMapping
    public List<MachineResponse> all() {
        return machineService.all();
    }

    @GetMapping("/{id}")
    public MachineResponse get(@PathVariable Long id) {
        return machineService.get(id);
    }

    @PostMapping
    public MachineResponse create(@Valid @RequestBody MachineRequest request) {
        return machineService.create(request);
    }

    @PutMapping("/{id}")
    public MachineResponse updateMachine(
            @PathVariable Long id,
            @Valid @RequestBody MachineRequest updatedMachine
    ) {
        return machineService.updateMachine(id, updatedMachine);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMachine(@PathVariable Long id) {
        machineService.deprecate(id);
        return ResponseEntity.noContent().build();
    }
}
