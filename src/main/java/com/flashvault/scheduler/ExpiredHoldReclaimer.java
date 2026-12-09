package com.flashvault.scheduler;

import com.flashvault.dto.HoldPayload;
import com.flashvault.service.InventoryService;
import com.flashvault.service.ReservationService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

@Component
public class ExpiredHoldReclaimer implements MessageListener {

    private static final Logger log = LoggerFactory.getLogger(ExpiredHoldReclaimer.class);

    private final RedisMessageListenerContainer listenerContainer;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public ExpiredHoldReclaimer(
            RedisMessageListenerContainer listenerContainer,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper) {
        this.listenerContainer = listenerContainer;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void registerListener() {
        listenerContainer.addMessageListener(this, new PatternTopic("__keyevent@*__:expired"));
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String expiredKey = new String(message.getBody(), StandardCharsets.UTF_8);
        if (!expiredKey.startsWith(ReservationService.HOLD_KEY_PREFIX)
                || expiredKey.startsWith(ReservationService.SHADOW_KEY_PREFIX)) {
            return;
        }

        String holdId = expiredKey.substring(ReservationService.HOLD_KEY_PREFIX.length());
        String shadowKey = ReservationService.SHADOW_KEY_PREFIX + holdId;

        // Atomic GETDEL ensures only one worker reclaims a given expired hold
        String payloadJson = redisTemplate.opsForValue().getAndDelete(shadowKey);
        if (payloadJson == null) {
            return;
        }

        HoldPayload payload = objectMapper.readValue(payloadJson, HoldPayload.class);
        redisTemplate.opsForValue().increment(
                InventoryService.STOCK_KEY_PREFIX + payload.itemId(),
                payload.quantity()
        );
        log.info("Reclaimed expired hold {} -> restored {} units for item {}", holdId, payload.quantity(), payload.itemId());
    }
}