package com.tu.vendingmanagement;

import com.tu.vendingmanagement.dto.InventoryCreateRequest;
import com.tu.vendingmanagement.dto.InventoryResponse;
import com.tu.vendingmanagement.dto.RestockRequest;
import com.tu.vendingmanagement.exception.BadRequestException;
import com.tu.vendingmanagement.model.Product;
import com.tu.vendingmanagement.model.RestockTask;
import com.tu.vendingmanagement.model.VendingMachine;
import com.tu.vendingmanagement.repository.InventoryRepository;
import com.tu.vendingmanagement.repository.MachineRepository;
import com.tu.vendingmanagement.repository.ProductRepository;
import com.tu.vendingmanagement.repository.RestockTaskRepository;
import com.tu.vendingmanagement.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class InventoryBusinessFlowTest {
    @Autowired InventoryService inventoryService;
    @Autowired MachineRepository machineRepository;
    @Autowired ProductRepository productRepository;
    @Autowired InventoryRepository inventoryRepository;
    @Autowired RestockTaskRepository restockTaskRepository;

    @Test
    @Transactional
    void saleThatCrossesThresholdCreatesRestockTaskAndRestockClosesIt() {
        InventoryResponse created = createInventory("FLOW", 5);

        InventoryResponse afterSale = inventoryService.sell(created.id(), 2);

        assertThat(afterSale.quantity()).isEqualTo(3);
        assertThat(afterSale.lowStock()).isTrue();
        assertThat(restockTaskRepository.existsByInventoryItemIdAndStatus(
                created.id(), RestockTask.Status.OPEN
        )).isTrue();

        InventoryResponse afterRestock = inventoryService.restock(
                created.id(), new RestockRequest(4, "Scheduled refill")
        );

        assertThat(afterRestock.quantity()).isEqualTo(7);
        assertThat(restockTaskRepository.existsByInventoryItemIdAndStatus(
                created.id(), RestockTask.Status.COMPLETED
        )).isTrue();
    }

    @Test
    void concurrentSalesForTheLastUnitOnlySucceedOnce() throws Exception {
        InventoryResponse created = createInventory("CONCURRENT", 1);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<Boolean> sellLastUnit = () -> {
            ready.countDown();
            assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
            try {
                inventoryService.sell(created.id(), 1);
                return true;
            } catch (BadRequestException ex) {
                assertThat(ex).hasMessage("Insufficient stock; available: 0");
                return false;
            }
        };

        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> firstSale = workers.submit(sellLastUnit);
            Future<Boolean> secondSale = workers.submit(sellLastUnit);
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            assertThat(List.of(
                    firstSale.get(10, TimeUnit.SECONDS),
                    secondSale.get(10, TimeUnit.SECONDS)
            )).containsExactlyInAnyOrder(true, false);
        } finally {
            workers.shutdownNow();
        }

        assertThat(inventoryRepository.findById(created.id()).orElseThrow().getQuantity()).isZero();
        assertThat(inventoryService.stockEventsByMachine(created.machineId()))
                .singleElement()
                .satisfies(event -> {
                    assertThat(event.type()).isEqualTo("SALE");
                    assertThat(event.quantityChange()).isEqualTo(-1);
                });
    }

    private InventoryResponse createInventory(String suffix, int quantity) {
        VendingMachine machine = machineRepository.save(new VendingMachine(
                "VM-TEST-" + suffix, "Test machine", "Sofia",
                new BigDecimal("42.6977"), new BigDecimal("23.3219")
        ));
        Product product = productRepository.save(new Product(
                "SKU-TEST-" + suffix, "Water", new BigDecimal("1.50")
        ));
        return inventoryService.create(new InventoryCreateRequest(
                machine.getId(), product.getId(), quantity, 10, 3, 2
        ));
    }
}
