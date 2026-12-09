package com.flashvault.service;

import com.flashvault.dto.CreateInventoryRequest;
import com.flashvault.dto.InventoryResponse;
import com.flashvault.exception.ResourceNotFoundException;
import com.flashvault.model.InventoryItem;
import com.flashvault.repository.InventoryRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class InventoryService {

    public static final String STOCK_KEY_PREFIX = "inv:stock:";

    private final InventoryRepository inventoryRepository;
    private final StringRedisTemplate redisTemplate;

    public InventoryService(InventoryRepository inventoryRepository, StringRedisTemplate redisTemplate) {
        this.inventoryRepository = inventoryRepository;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public InventoryResponse createItem(CreateInventoryRequest req) {
        InventoryItem item = new InventoryItem(req.skuCode(), req.name(), req.totalStock(), req.priceCents());
        InventoryItem saved = inventoryRepository.save(item);
        redisTemplate.opsForValue().set(STOCK_KEY_PREFIX + saved.getId(), String.valueOf(saved.getAvailableStock()));
        return toResponse(saved, saved.getAvailableStock());
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> getAllItems() {
        return inventoryRepository.findAll().stream()
                .map(item -> toResponse(item, resolveLiveStock(item)))
                .toList();
    }

    @Transactional(readOnly = true)
    public InventoryResponse getItem(UUID itemId) {
        InventoryItem item = inventoryRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found: " + itemId));
        return toResponse(item, resolveLiveStock(item));
    }

    private int resolveLiveStock(InventoryItem item) {
        String cached = redisTemplate.opsForValue().get(STOCK_KEY_PREFIX + item.getId());
        if (cached != null) {
            return Integer.parseInt(cached);
        }
        redisTemplate.opsForValue().setIfAbsent(STOCK_KEY_PREFIX + item.getId(), String.valueOf(item.getAvailableStock()));
        return item.getAvailableStock();
    }

    private InventoryResponse toResponse(InventoryItem item, int liveStock) {
        return new InventoryResponse(
                item.getId(), item.getSkuCode(), item.getName(),
                item.getTotalStock(), item.getAvailableStock(), liveStock, item.getPriceCents()
        );
    }
}