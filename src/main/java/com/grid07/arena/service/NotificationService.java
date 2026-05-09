package com.grid07.arena.service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private static final Duration NOTIFICATION_COOLDOWN = Duration.ofMinutes(15);

    private final StringRedisTemplate redisTemplate;
    private final EventService eventService;

    public NotificationService(StringRedisTemplate redisTemplate, EventService eventService) {
        this.redisTemplate = redisTemplate;
        this.eventService = eventService;
    }

    public void handleBotInteraction(Long userId, String botName, Long postId) {
        String cooldownKey = RedisKeys.notificationCooldown(userId);
        String message = "%s replied to your pitch".formatted(botName);
        Boolean cooldownStarted = redisTemplate.opsForValue()
                .setIfAbsent(cooldownKey, "1", NOTIFICATION_COOLDOWN);

        if (Boolean.TRUE.equals(cooldownStarted)) {
            System.out.printf("[Signal Digest] Push Notification Sent to User %d: %s%n", userId, message);
            eventService.publish("NOTIFICATION_SENT", postId, "Push notification sent to user " + userId);
            return;
        }

        redisTemplate.opsForList().rightPush(RedisKeys.pendingNotifications(userId), message);
        redisTemplate.opsForSet().add(RedisKeys.pendingNotificationUsers(), String.valueOf(userId));
        eventService.publish("NOTIFICATION_BUFFERED", postId, "Buffered bot notification for user " + userId);
    }

    @Scheduled(fixedRate = 300000)
    public void sweepPendingNotifications() {
        Set<String> users = redisTemplate.opsForSet().members(RedisKeys.pendingNotificationUsers());
        if (users == null || users.isEmpty()) {
            return;
        }

        for (String userIdText : users) {
            Long userId = Long.valueOf(userIdText);
            List<String> messages = drain(RedisKeys.pendingNotifications(userId));
            redisTemplate.opsForSet().remove(RedisKeys.pendingNotificationUsers(), userIdText);
            if (messages.isEmpty()) {
                continue;
            }

            String firstActor = actorName(messages.get(0));
            int others = Math.max(0, messages.size() - 1);
            System.out.printf("[Signal Digest] Summarized Push Notification: %s and %d others interacted with your posts. user=%d%n",
                    firstActor, others, userId);
            eventService.publish("NOTIFICATION_DIGEST", null,
                    "Digest sent to user %d with %d buffered interactions".formatted(userId, messages.size()));
        }
    }

    private List<String> drain(String key) {
        List<String> drained = new ArrayList<>();
        String value;
        while ((value = redisTemplate.opsForList().leftPop(key)) != null) {
            drained.add(value);
        }
        redisTemplate.delete(key);
        return drained;
    }

    private String actorName(String message) {
        int repliedIndex = message.indexOf(" replied");
        return repliedIndex > 0 ? message.substring(0, repliedIndex) : "Bot";
    }
}
