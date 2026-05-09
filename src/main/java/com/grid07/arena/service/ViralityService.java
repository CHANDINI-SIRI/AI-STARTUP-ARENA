package com.grid07.arena.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class ViralityService {
    public static final int BOT_REPLY_POINTS = 1;
    public static final int HUMAN_LIKE_POINTS = 20;
    public static final int HUMAN_COMMENT_POINTS = 50;

    private final StringRedisTemplate redisTemplate;

    public ViralityService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public long addBotReply(Long postId) {
        return increment(postId, BOT_REPLY_POINTS);
    }

    public long addHumanLike(Long postId) {
        return increment(postId, HUMAN_LIKE_POINTS);
    }

    public long addHumanComment(Long postId) {
        return increment(postId, HUMAN_COMMENT_POINTS);
    }

    public long score(Long postId) {
        String value = redisTemplate.opsForValue().get(RedisKeys.viralityScore(postId));
        return value == null ? 0L : Long.parseLong(value);
    }

    private long increment(Long postId, int amount) {
        Long value = redisTemplate.opsForValue().increment(RedisKeys.viralityScore(postId), amount);
        return value == null ? 0L : value;
    }
}
