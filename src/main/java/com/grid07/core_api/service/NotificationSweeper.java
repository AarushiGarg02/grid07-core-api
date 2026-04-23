package com.grid07.core_api.service;

import com.grid07.core_api.config.RedisKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationSweeper {

    private final RedisTemplate<String, String> redisTemplate;
    private final NotificationService notificationService;

    // Runs every 5 minutes
    @Scheduled(fixedRate = 300000)
    public void sweep() {
        log.info("[SWEEPER] Starting notification sweep...");

        // Find all pending notification keys
        Set<String> keys = redisTemplate.keys("user:*:pending_notifs");

        if (keys == null || keys.isEmpty()) {
            log.info("[SWEEPER] No pending notifications found.");
            return;
        }

        for (String key : keys) {
            // Extract userId from key pattern "user:{id}:pending_notifs"
            String[] parts = key.split(":");
            if (parts.length < 2) continue;

            Long userId;
            try {
                userId = Long.parseLong(parts[1]);
            } catch (NumberFormatException e) {
                log.warn("[SWEEPER] Could not parse userId from key: {}", key);
                continue;
            }

            List<String> notifications = notificationService.popAllPendingNotifications(userId);

            if (notifications.isEmpty()) continue;

            // Build summarized message
            String first = notifications.get(0);
            int others = notifications.size() - 1;

            // Extract bot name from first message
            String summary;
            if (others > 0) {
                summary = first + " and " + others + " others interacted with your posts.";
            } else {
                summary = first;
            }

            log.info("[SWEEPER] Summarized Push Notification for User {}: {}", userId, summary);
        }

        log.info("[SWEEPER] Sweep complete.");
    }
}