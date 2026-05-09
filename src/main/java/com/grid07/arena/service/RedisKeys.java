package com.grid07.arena.service;

public final class RedisKeys {
    private RedisKeys() {
    }

    public static String viralityScore(Long postId) {
        return "post:%d:virality_score".formatted(postId);
    }

    public static String botCount(Long postId) {
        return "post:%d:bot_count".formatted(postId);
    }

    public static String cooldown(Long botId, Long humanId) {
        return "cooldown:bot_%d:human_%d".formatted(botId, humanId);
    }

    public static String notificationCooldown(Long userId) {
        return "user:%d:notif_cooldown".formatted(userId);
    }

    public static String pendingNotifications(Long userId) {
        return "user:%d:pending_notifs".formatted(userId);
    }

    public static String pendingNotificationUsers() {
        return "arena:pending_notification_users";
    }
}
