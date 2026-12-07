package com.pigit.warehouse.application;

import com.pigit.warehouse.infrastructure.InventoryRepository;
import com.pigit.warehouse.web.dto.response.WarehouseOverviewResponse;
import org.springframework.stereotype.Service;

@Service
public class WarehouseOverviewService {

    private final InventoryRepository inventoryRepository;

    public WarehouseOverviewService(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    public WarehouseOverviewResponse overview() {
        return new WarehouseOverviewResponse(
                inventoryRepository.listActiveProductsOverview(),
                inventoryRepository.listRemainingLotsOverview(),
                inventoryRepository.listCategories(),
                inventoryRepository.listSuppliers(),
                inventoryRepository.listActiveFarms()
        );
    }
}
