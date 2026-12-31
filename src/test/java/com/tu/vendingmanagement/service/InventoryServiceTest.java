
package com.tu.vendingmanagement.service;

import com.tu.vendingmanagement.dto.RestockRequest;
import com.tu.vendingmanagement.exception.BadRequestException;
import com.tu.vendingmanagement.exception.ConflictException;
import com.tu.vendingmanagement.mapper.InventoryMapper;
import com.tu.vendingmanagement.model.*;
import com.tu.vendingmanagement.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private MachineRepository machineRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private RestockTaskRepository restockTaskRepository;

    @Mock
    private StockEventRepository stockEventRepository;

    @Mock
    private InventoryMapper inventoryMapper;

    @InjectMocks
    private InventoryService inventoryService;

    private InventoryItem item;

    @BeforeEach
    void setUp() {
        VendingMachine machine = new VendingMachine(
                "VM-001",
                "Test Machine",
                "Sofia",
                new BigDecimal("42.6977"),
                new BigDecimal("23.3219")
        );

        Product product = new Product(
                "SKU-001",
                "Water",
                new BigDecimal("1.50")
        );

        item = new InventoryItem(
                machine,
                product,
                5,
                10,
                3,
                2
        );

        ReflectionTestUtils.setField(item, "id", 1L);

        when(inventoryRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(item));
    }

    @Test
    void sellProductSuccessfully() {
        inventoryService.sell(1L, 1);

        assertEquals(4, item.getQuantity());

        verify(inventoryRepository).save(item);

        ArgumentCaptor<StockEvent> captor =
                ArgumentCaptor.forClass(StockEvent.class);

        verify(stockEventRepository).save(captor.capture());

        StockEvent event = captor.getValue();

        assertEquals(StockEvent.Type.SALE, event.getType());
        assertEquals(-1, event.getQuantityChange());

        verify(restockTaskRepository, never())
                .save(any(RestockTask.class));

        verify(inventoryMapper).toResponse(item);
    }

    @Test
    void sellMoreThanAvailableThrowsException() {
        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> inventoryService.sell(1L, 6)
        );

        assertEquals(
                "Insufficient stock; available: 5",
                exception.getMessage()
        );

        assertEquals(5, item.getQuantity());

        verify(inventoryRepository, never())
                .save(any(InventoryItem.class));

        verifyNoInteractions(stockEventRepository);
        verifyNoInteractions(restockTaskRepository);
    }

    @ParameterizedTest
    @EnumSource(value = MachineStatus.class, names = "ACTIVE", mode = EnumSource.Mode.EXCLUDE)
    void sellFromNonActiveMachineLeavesStockUnchanged(MachineStatus status) {
        item.getMachine().setStatus(status);

        assertThrows(ConflictException.class, () -> inventoryService.sell(1L, 1));

        assertEquals(5, item.getQuantity());
        verify(inventoryRepository, never()).save(any(InventoryItem.class));
        verifyNoInteractions(stockEventRepository, restockTaskRepository);
    }

    @Test
    void restockProductSuccessfully() {
        when(restockTaskRepository
                .findByStatusOrderByRecommendedByAsc(
                        RestockTask.Status.OPEN))
                .thenReturn(List.of());

        inventoryService.restock(
                1L,
                new RestockRequest(4, "Scheduled refill")
        );

        assertEquals(9, item.getQuantity());

        verify(inventoryRepository).save(item);

        ArgumentCaptor<StockEvent> captor =
                ArgumentCaptor.forClass(StockEvent.class);

        verify(stockEventRepository).save(captor.capture());

        StockEvent event = captor.getValue();

        assertEquals(StockEvent.Type.RESTOCK, event.getType());
        assertEquals(4, event.getQuantityChange());
        assertEquals("Scheduled refill", event.getNote());

        verify(inventoryMapper).toResponse(item);
    }

    @Test
    void restockAboveCapacityThrowsException() {
        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> inventoryService.restock(
                        1L,
                        new RestockRequest(6, "Refill")
                )
        );

        assertEquals(
                "Restock exceeds slot capacity",
                exception.getMessage()
        );

        assertEquals(5, item.getQuantity());

        verify(inventoryRepository, never())
                .save(any(InventoryItem.class));

        verifyNoInteractions(stockEventRepository);
        verifyNoInteractions(restockTaskRepository);
    }

    @Test
    void saleReachingThresholdCreatesRestockTask() {
        when(restockTaskRepository
                .existsByInventoryItemIdAndStatus(
                        1L, RestockTask.Status.OPEN))
                .thenReturn(false);

        inventoryService.sell(1L, 2);

        assertEquals(3, item.getQuantity());

        ArgumentCaptor<RestockTask> captor =
                ArgumentCaptor.forClass(RestockTask.class);

        verify(restockTaskRepository).save(captor.capture());

        RestockTask task = captor.getValue();

        assertSame(item, task.getInventoryItem());
        assertEquals(RestockTask.Status.OPEN, task.getStatus());
    }
}
