package com.grid07.core_api.service;

import com.grid07.core_api.config.RedisKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final long NOTIF_COOLDOWN_SECONDS = 900; // 15 minutes

    public void handleBotInteraction(Long botId, Long userId, String botName) {
        String cooldownKey = RedisKeys.notifCooldown(userId);
        String pendingKey = RedisKeys.pendingNotifs(userId);
        String notifMessage = "Bot " + botName + " (id:" + botId + ") replied to your post";

        Boolean isOnCooldown = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(isOnCooldown)) {
            // User already got a notification recently — queue it
            redisTemplate.opsForList().rightPush(pendingKey, notifMessage);
            log.info("[NOTIF] User {} is on cooldown. Queued notification: {}", userId, notifMessage);
        } else {
            // Send immediately and set cooldown
            log.info("[NOTIF] Push Notification Sent to User {}: {}", userId, notifMessage);
            redisTemplate.opsForValue().set(cooldownKey, "1", Duration.ofSeconds(NOTIF_COOLDOWN_SECONDS));
        }
    }

    public List<String> popAllPendingNotifications(Long userId) {
        String pendingKey = RedisKeys.pendingNotifs(userId);
        Long size = redisTemplate.opsForList().size(pendingKey);

        if (size == null || size == 0) return List.of();

        List<String> notifications = redisTemplate.opsForList().range(pendingKey, 0, -1);
        redisTemplate.delete(pendingKey);
        return notifications == null ? List.of() : notifications;
    }
}