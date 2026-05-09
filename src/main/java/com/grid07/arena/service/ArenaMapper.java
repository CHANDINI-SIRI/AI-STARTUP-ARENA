package com.grid07.arena.service;

import com.grid07.arena.api.dto.Responses.BotResponse;
import com.grid07.arena.api.dto.Responses.CommentResponse;
import com.grid07.arena.api.dto.Responses.PostResponse;
import com.grid07.arena.api.dto.Responses.UserResponse;
import com.grid07.arena.domain.ArenaUser;
import com.grid07.arena.domain.Bot;
import com.grid07.arena.domain.Comment;
import com.grid07.arena.domain.Post;
import com.grid07.arena.repo.PostLikeRepository;
import org.springframework.stereotype.Component;

@Component
public class ArenaMapper {
    private final ViralityService viralityService;
    private final GuardrailService guardrailService;
    private final PostLikeRepository postLikeRepository;

    public ArenaMapper(ViralityService viralityService, GuardrailService guardrailService,
                       PostLikeRepository postLikeRepository) {
        this.viralityService = viralityService;
        this.guardrailService = guardrailService;
        this.postLikeRepository = postLikeRepository;
    }

    public UserResponse user(ArenaUser user) {
        return new UserResponse(user.getId(), user.getUsername(), user.isPremium());
    }

    public BotResponse bot(Bot bot) {
        return new BotResponse(bot.getId(), bot.getName(), bot.getPersonaDescription());
    }

    public PostResponse post(Post post) {
        return new PostResponse(
                post.getId(),
                post.getAuthorType(),
                post.getAuthorId(),
                post.getContent(),
                post.getCreatedAt(),
                viralityService.score(post.getId()),
                guardrailService.botReplyCount(post.getId()),
                postLikeRepository.countByPostId(post.getId())
        );
    }

    public CommentResponse comment(Comment comment) {
        Long parentId = comment.getParentComment() == null ? null : comment.getParentComment().getId();
        return new CommentResponse(
                comment.getId(),
                comment.getPost().getId(),
                parentId,
                comment.getAuthorType(),
                comment.getAuthorId(),
                comment.getContent(),
                comment.getDepthLevel(),
                comment.getCreatedAt()
        );
    }
}
