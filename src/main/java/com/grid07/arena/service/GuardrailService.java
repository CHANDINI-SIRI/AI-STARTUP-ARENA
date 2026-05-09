package com.grid07.arena.service;

import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class GuardrailService {
    private static final int MAX_BOT_REPLIES_PER_POST = 100;
    private static final int COOLDOWN_SECONDS = 600;

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> botGateScript;

    public GuardrailService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.botGateScript = new DefaultRedisScript<>("""
                if redis.call('EXISTS', KEYS[2]) == 1 then
                  return -2
                end
                local current = tonumber(redis.call('GET', KEYS[1]) or '0')
                if current >= tonumber(ARGV[1]) then
                  return -1
                end
                local next_count = redis.call('INCR', KEYS[1])
                if next_count > tonumber(ARGV[1]) then
                  redis.call('DECR', KEYS[1])
                  return -1
                end
                redis.call('SET', KEYS[2], '1', 'EX', ARGV[2])
                return next_count
                """, Long.class);
    }

    public long reserveBotReply(Long postId, Long botId, Long humanId) {
        Long result = redisTemplate.execute(
                botGateScript,
                List.of(RedisKeys.botCount(postId), RedisKeys.cooldown(botId, humanId)),
                String.valueOf(MAX_BOT_REPLIES_PER_POST),
                String.valueOf(COOLDOWN_SECONDS)
        );
        long code = result == null ? -99L : result;
        if (code == -1L) {
            throw new ArenaException(HttpStatus.TOO_MANY_REQUESTS, "Horizontal cap reached: this pitch already has 100 bot replies.");
        }
        if (code == -2L) {
            throw new ArenaException(HttpStatus.TOO_MANY_REQUESTS, "Cooldown cap active: this bot already interacted with this human in the last 10 minutes.");
        }
        return code;
    }

    public void releaseBotReply(Long postId, Long botId, Long humanId) {
        redisTemplate.opsForValue().decrement(RedisKeys.botCount(postId));
        redisTemplate.delete(RedisKeys.cooldown(botId, humanId));
    }

    public long botReplyCount(Long postId) {
        String value = redisTemplate.opsForValue().get(RedisKeys.botCount(postId));
        return value == null ? 0L : Long.parseLong(value);
    }
}
