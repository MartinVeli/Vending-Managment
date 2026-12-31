
package com.tu.vendingmanagement.service;

import com.tu.vendingmanagement.dto.MachineRequest;
import com.tu.vendingmanagement.dto.MachineResponse;
import com.tu.vendingmanagement.exception.BadRequestException;
import com.tu.vendingmanagement.exception.NotFoundException;
import com.tu.vendingmanagement.mapper.MachineMapper;
import com.tu.vendingmanagement.model.MachineStatus;
import com.tu.vendingmanagement.model.VendingMachine;
import com.tu.vendingmanagement.repository.MachineRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MachineServiceTest {

    @Mock
    private MachineRepository machineRepository;

    @Spy
    private MachineMapper machineMapper;

    @InjectMocks
    private MachineService machineService;

    @Test
    void createMachineSuccessfully() {
        MachineRequest request = mock(MachineRequest.class);

        MachineStatus status = Arrays.stream(MachineStatus.values())
                .filter(s -> s != MachineStatus.DEPRECATED)
                .findFirst()
                .orElseThrow();

        when(request.code()).thenReturn("VM-001");
        when(request.name()).thenReturn("Test Machine");
        when(request.address()).thenReturn("Sofia");
        when(request.latitude()).thenReturn(new BigDecimal("42.6977"));
        when(request.longitude()).thenReturn(new BigDecimal("23.3219"));
        when(request.status()).thenReturn(status);

        when(machineRepository.existsByCode("VM-001"))
                .thenReturn(false);

        when(machineRepository.save(any(VendingMachine.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MachineResponse result = machineService.create(request);

        assertEquals("VM-001", result.code());
        assertEquals("Test Machine", result.name());
        assertEquals(status, result.status());

        verify(machineRepository).save(any(VendingMachine.class));
    }

    @Test
    void createMachineWithDuplicateCodeThrowsException() {
        MachineRequest request = mock(MachineRequest.class);

        when(request.code()).thenReturn("VM-001");

        when(machineRepository.existsByCode("VM-001"))
                .thenReturn(true);

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> machineService.create(request)
        );

        assertEquals("Machine code already exists", exception.getMessage());

        verify(machineRepository, never())
                .save(any(VendingMachine.class));
    }

    @Test
    void getNonExistingMachineThrowsException() {
        when(machineRepository.findById(99L))
                .thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> machineService.get(99L)
        );

        assertEquals("Machine not found", exception.getMessage());
    }
}
