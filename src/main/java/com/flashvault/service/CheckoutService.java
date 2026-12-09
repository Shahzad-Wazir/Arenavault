package com.flashvault.service;

import com.flashvault.dto.ConfirmOrderRequest;
import com.flashvault.dto.HoldPayload;
import com.flashvault.dto.OrderResponse;
import com.flashvault.exception.HoldExpiredException;
import com.flashvault.exception.ResourceNotFoundException;
import com.flashvault.exception.StockExhaustedException;
import com.flashvault.model.InventoryItem;
import com.flashvault.model.Order;
import com.flashvault.model.OrderStatus;
import com.flashvault.repository.InventoryRepository;
import com.flashvault.repository.OrderRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
public class CheckoutService {

    public static final String IDEMP_KEY_PREFIX = "idemp:";
    private static final Duration IDEMP_TTL = Duration.ofHours(24);
    private static final int MAX_OPTIMISTIC_RETRIES = 8;

    private final StringRedisTemplate redisTemplate;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    public CheckoutService(
            StringRedisTemplate redisTemplate,
            InventoryRepository inventoryRepository,
            OrderRepository orderRepository,
            ObjectMapper objectMapper,
            TransactionTemplate transactionTemplate) {
        this.redisTemplate = redisTemplate;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.objectMapper = objectMapper;
        this.transactionTemplate = transactionTemplate;
    }

    public List<OrderResponse> getOrdersByUser(String userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public OrderResponse confirmOrder(String idempotencyKey, ConfirmOrderRequest req, String authenticatedUser) {
        String idempRedisKey = IDEMP_KEY_PREFIX + idempotencyKey;

        String cachedJson = redisTemplate.opsForValue().get(idempRedisKey);
        if (cachedJson != null) {
            OrderResponse cached = objectMapper.readValue(cachedJson, OrderResponse.class);
            if (!cached.userId().equalsIgnoreCase(authenticatedUser)) {
                throw new AccessDeniedException("Idempotency key belongs to another user");
            }
            return cached;
        }

        Optional<Order> existingOrder = orderRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOrder.isPresent()) {
            OrderResponse response = toResponse(existingOrder.get());
            if (!response.userId().equalsIgnoreCase(authenticatedUser)) {
                throw new AccessDeniedException("Order belongs to another user");
            }
            cacheIdempotency(idempRedisKey, response);
            return response;
        }

        String holdKey = ReservationService.HOLD_KEY_PREFIX + req.holdId();
        String shadowKey = ReservationService.SHADOW_KEY_PREFIX + req.holdId();

        String holdJson = redisTemplate.opsForValue().get(holdKey);
        if (holdJson == null) {
            throw new HoldExpiredException("Hold expired or not found: " + req.holdId());
        }

        HoldPayload payload = objectMapper.readValue(holdJson, HoldPayload.class);
        if (!payload.userId().equalsIgnoreCase(authenticatedUser)) {
            throw new AccessDeniedException("This reservation hold belongs to another user");
        }

        String consumed = redisTemplate.opsForValue().getAndDelete(holdKey);
        if (consumed == null) {
            throw new HoldExpiredException("Hold already consumed or expired: " + req.holdId());
        }
        redisTemplate.delete(shadowKey);

        for (int attempt = 1; attempt <= MAX_OPTIMISTIC_RETRIES; attempt++) {
            try {
                OrderResponse response = transactionTemplate.execute(status -> commitOrder(idempotencyKey, payload));
                cacheIdempotency(idempRedisKey, response);
                return response;
            } catch (OptimisticLockingFailureException ex) {
                if (attempt == MAX_OPTIMISTIC_RETRIES) {
                    restoreRedisStock(payload);
                    throw ex;
                }
                try {
                    Thread.sleep(10L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    restoreRedisStock(payload);
                    throw ex;
                }
            } catch (RuntimeException ex) {
                restoreRedisStock(payload);
                throw ex;
            }
        }
        throw new IllegalStateException("Unexpected checkout failure");
    }

    private OrderResponse commitOrder(String idempotencyKey, HoldPayload payload) {
        InventoryItem item = inventoryRepository.findById(payload.itemId())
                .orElseThrow(() -> new ResourceNotFoundException("Item not found: " + payload.itemId()));

        if (item.getAvailableStock() < payload.quantity()) {
            throw new StockExhaustedException("Insufficient durable stock for item: " + payload.itemId());
        }

        item.setAvailableStock(item.getAvailableStock() - payload.quantity());
        inventoryRepository.saveAndFlush(item);

        Order order = new Order(
                payload.userId(),
                item,
                payload.quantity(),
                OrderStatus.CONFIRMED,
                idempotencyKey
        );
        Order savedOrder = orderRepository.saveAndFlush(order);
        return toResponse(savedOrder);
    }

    private void restoreRedisStock(HoldPayload payload) {
        redisTemplate.opsForValue().increment(
                InventoryService.STOCK_KEY_PREFIX + payload.itemId(),
                payload.quantity()
        );
    }

    private void cacheIdempotency(String redisKey, OrderResponse response) {
        redisTemplate.opsForValue().set(redisKey, objectMapper.writeValueAsString(response), IDEMP_TTL);
    }

    private OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getItem().getId(),
                order.getItem().getName(),
                order.getQuantity(),
                order.getStatus().name(),
                order.getIdempotencyKey(),
                order.getCreatedAt()
        );
    }
}