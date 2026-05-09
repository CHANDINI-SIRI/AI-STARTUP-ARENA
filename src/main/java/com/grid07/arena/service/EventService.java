package com.grid07.arena.service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class EventService {
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(error -> emitters.remove(emitter));
        sendTo(emitter, "connected", new ArenaEvent("SYSTEM", null, "Arena event stream online", Instant.now()));
        return emitter;
    }

    public void publish(String type, Long postId, String message) {
        ArenaEvent event = new ArenaEvent(type, postId, message, Instant.now());
        for (SseEmitter emitter : emitters) {
            sendTo(emitter, "arena-event", event);
        }
    }

    private void sendTo(SseEmitter emitter, String name, Object payload) {
        try {
            emitter.send(SseEmitter.event().name(name).data(payload));
        } catch (IOException | IllegalStateException ex) {
            emitters.remove(emitter);
        }
    }

    public record ArenaEvent(String type, Long postId, String message, Instant at) {
    }
}
