package com.flashvault.service;

import com.flashvault.dto.HoldPayload;
import com.flashvault.dto.ReserveRequest;
import com.flashvault.dto.ReserveResponse;
import com.flashvault.exception.ResourceNotFoundException;
import com.flashvault.exception.StockExhaustedException;
import com.flashvault.model.InventoryItem;
import com.flashvault.repository.InventoryRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ReservationService {

    public static final String HOLD_KEY_PREFIX = "hold:";
    public static final String SHADOW_KEY_PREFIX = "hold:shadow:";
    public static final long HOLD_TTL_SECONDS = 300L;
    public static final long SHADOW_TTL_SECONDS = 310L;

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> reserveStockScript;
    private final InventoryRepository inventoryRepository;
    private final ObjectMapper objectMapper;

    public ReservationService(
            StringRedisTemplate redisTemplate,
            DefaultRedisScript<Long> reserveStockScript,
            InventoryRepository inventoryRepository,
            ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.reserveStockScript = reserveStockScript;
        this.inventoryRepository = inventoryRepository;
        this.objectMapper = objectMapper;
    }

    public ReserveResponse reserve(ReserveRequest req) {
        UUID holdId = UUID.randomUUID();
        String stockKey = InventoryService.STOCK_KEY_PREFIX + req.itemId();
        String holdKey = HOLD_KEY_PREFIX + holdId;
        String shadowKey = SHADOW_KEY_PREFIX + holdId;

        String payloadJson = objectMapper.writeValueAsString(
                new HoldPayload(req.userId(), req.itemId(), req.quantity())
        );

        List<String> keys = List.of(stockKey, holdKey, shadowKey);
        Long result = executeReserve(keys, req.quantity(), payloadJson);

        // Cache miss: warm Redis from Postgres once and retry
        if (result != null && result == -1L) {
            InventoryItem item = inventoryRepository.findById(req.itemId())
                    .orElseThrow(() -> new ResourceNotFoundException("Item not found: " + req.itemId()));
            redisTemplate.opsForValue().setIfAbsent(stockKey, String.valueOf(item.getAvailableStock()));
            result = executeReserve(keys, req.quantity(), payloadJson);
        }

        if (result == null || result == 0L) {
            throw new StockExhaustedException("Out of stock for item: " + req.itemId());
        }

        return new ReserveResponse(holdId, req.itemId(), req.quantity(), Instant.now().plusSeconds(HOLD_TTL_SECONDS));
    }

    private Long executeReserve(List<String> keys, int quantity, String payloadJson) {
        return redisTemplate.execute(
                reserveStockScript,
                keys,
                String.valueOf(quantity),
                payloadJson,
                String.valueOf(HOLD_TTL_SECONDS),
                String.valueOf(SHADOW_TTL_SECONDS)
        );
    }
}