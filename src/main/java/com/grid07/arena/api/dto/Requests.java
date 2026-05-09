package com.grid07.arena.api.dto;

import com.grid07.arena.domain.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class Requests {
    private Requests() {
    }

    public record CreateUserRequest(
            @NotBlank String username,
            boolean premium
    ) {
    }

    public record CreateBotRequest(
            @NotBlank String name,
            @NotBlank String personaDescription
    ) {
    }

    public record CreatePostRequest(
            @NotNull AuthorType authorType,
            @NotNull Long authorId,
            @NotBlank String content
    ) {
    }

    public record CreateCommentRequest(
            @NotNull AuthorType authorType,
            @NotNull Long authorId,
            Long parentCommentId,
            @NotBlank String content
    ) {
    }

    public record LikePostRequest(
            @NotNull Long userId
    ) {
    }
}
