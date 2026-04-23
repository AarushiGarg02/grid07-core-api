package com.grid07.core_api.config;

public final class RedisKeys {

    private RedisKeys() {}

    public static String viralityScore(Long postId) {
        return "post:" + postId + ":virality_score";
    }

    public static String botCount(Long postId) {
        return "post:" + postId + ":bot_count";
    }

    public static String cooldown(Long botId, Long humanId) {
        return "cooldown:bot_" + botId + ":human_" + humanId;
    }

    public static String notifCooldown(Long userId) {
        return "notif:cooldown:" + userId;
    }

    public static String pendingNotifs(Long userId) {
        return "user:" + userId + ":pending_notifs";
    }
}