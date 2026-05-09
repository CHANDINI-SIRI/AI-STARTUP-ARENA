package com.grid07.arena.api.dto;

import com.grid07.arena.domain.AuthorType;
import java.time.Instant;
import java.util.List;

public final class Responses {
    private Responses() {
    }

    public record UserResponse(Long id, String username, boolean premium) {
    }

    public record BotResponse(Long id, String name, String personaDescription) {
    }

    public record PostResponse(
            Long id,
            AuthorType authorType,
            Long authorId,
            String content,
            Instant createdAt,
            long viralityScore,
            long botReplyCount,
            long likeCount
    ) {
    }

    public record CommentResponse(
            Long id,
            Long postId,
            Long parentCommentId,
            AuthorType authorType,
            Long authorId,
            String content,
            int depthLevel,
            Instant createdAt
    ) {
    }

    public record MetricsResponse(
            Long postId,
            long viralityScore,
            long botReplyCount,
            long likeCount,
            long commentCount
    ) {
    }

    public record DashboardResponse(List<PostResponse> posts) {
    }
}
