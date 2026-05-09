package com.grid07.arena.service;

import com.grid07.arena.api.dto.Requests.CreateBotRequest;
import com.grid07.arena.api.dto.Requests.CreateCommentRequest;
import com.grid07.arena.api.dto.Requests.CreatePostRequest;
import com.grid07.arena.api.dto.Requests.CreateUserRequest;
import com.grid07.arena.api.dto.Requests.LikePostRequest;
import com.grid07.arena.domain.ArenaUser;
import com.grid07.arena.domain.AuthorType;
import com.grid07.arena.domain.Bot;
import com.grid07.arena.domain.Comment;
import com.grid07.arena.domain.Post;
import com.grid07.arena.domain.PostLike;
import com.grid07.arena.repo.BotRepository;
import com.grid07.arena.repo.CommentRepository;
import com.grid07.arena.repo.PostLikeRepository;
import com.grid07.arena.repo.PostRepository;
import com.grid07.arena.repo.UserRepository;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ArenaService {
    private static final int MAX_DEPTH = 20;

    private final UserRepository userRepository;
    private final BotRepository botRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository postLikeRepository;
    private final ViralityService viralityService;
    private final GuardrailService guardrailService;
    private final NotificationService notificationService;
    private final EventService eventService;

    public ArenaService(UserRepository userRepository, BotRepository botRepository, PostRepository postRepository,
                        CommentRepository commentRepository, PostLikeRepository postLikeRepository,
                        ViralityService viralityService, GuardrailService guardrailService,
                        NotificationService notificationService, EventService eventService) {
        this.userRepository = userRepository;
        this.botRepository = botRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.postLikeRepository = postLikeRepository;
        this.viralityService = viralityService;
        this.guardrailService = guardrailService;
        this.notificationService = notificationService;
        this.eventService = eventService;
    }

    @Transactional
    public ArenaUser createUser(CreateUserRequest request) {
        ArenaUser user = new ArenaUser();
        user.setUsername(request.username());
        user.setPremium(request.premium());
        ArenaUser saved = userRepository.save(user);
        eventService.publish("USER_CREATED", null, "New founder joined: " + saved.getUsername());
        return saved;
    }

    @Transactional
    public Bot createBot(CreateBotRequest request) {
        Bot bot = new Bot();
        bot.setName(request.name());
        bot.setPersonaDescription(request.personaDescription());
        Bot saved = botRepository.save(bot);
        eventService.publish("BOT_CREATED", null, "New AI persona activated: " + saved.getName());
        return saved;
    }

    @Transactional
    public Post createPost(CreatePostRequest request) {
        validateAuthor(request.authorType(), request.authorId());
        Post post = new Post();
        post.setAuthorType(request.authorType());
        post.setAuthorId(request.authorId());
        post.setContent(request.content());
        Post saved = postRepository.save(post);
        eventService.publish("POST_CREATED", saved.getId(), "New pitch entered the arena");
        return saved;
    }

    @Transactional
    public Comment createComment(Long postId, CreateCommentRequest request) {
        validateAuthor(request.authorType(), request.authorId());
        Post post = findPost(postId);
        Comment parent = request.parentCommentId() == null ? null : findComment(request.parentCommentId());
        if (parent != null && !parent.getPost().getId().equals(postId)) {
            throw new ArenaException(HttpStatus.BAD_REQUEST, "Parent comment does not belong to this post.");
        }

        int depth = parent == null ? 1 : parent.getDepthLevel() + 1;
        if (depth > MAX_DEPTH) {
            throw new ArenaException(HttpStatus.TOO_MANY_REQUESTS, "Vertical cap reached: comment depth cannot exceed 20.");
        }

        boolean botReplyReserved = false;
        Long targetHumanId = targetHuman(post, parent);
        try {
            if (request.authorType() == AuthorType.BOT) {
                if (targetHumanId == null) {
                    throw new ArenaException(HttpStatus.BAD_REQUEST, "Bot replies need a human-owned post or parent comment target.");
                }
                guardrailService.reserveBotReply(postId, request.authorId(), targetHumanId);
                botReplyReserved = true;
            }

            Comment comment = new Comment();
            comment.setPost(post);
            comment.setParentComment(parent);
            comment.setAuthorType(request.authorType());
            comment.setAuthorId(request.authorId());
            comment.setContent(request.content());
            comment.setDepthLevel(depth);
            Comment saved = commentRepository.save(comment);

            if (request.authorType() == AuthorType.BOT) {
                Bot bot = botRepository.findById(request.authorId()).orElseThrow();
                viralityService.addBotReply(postId);
                notificationService.handleBotInteraction(targetHumanId, bot.getName(), postId);
                eventService.publish("BOT_REPLY", postId, bot.getName() + " replied under pitch " + postId);
            } else {
                viralityService.addHumanComment(postId);
                eventService.publish("HUMAN_COMMENT", postId, "Human comment added to pitch " + postId);
            }
            return saved;
        } catch (RuntimeException ex) {
            if (botReplyReserved) {
                guardrailService.releaseBotReply(postId, request.authorId(), targetHumanId);
            }
            throw ex;
        }
    }

    @Transactional
    public PostLike likePost(Long postId, LikePostRequest request) {
        userRepository.findById(request.userId())
                .orElseThrow(() -> new ArenaException(HttpStatus.NOT_FOUND, "User not found."));
        Post post = findPost(postId);
        if (postLikeRepository.existsByPostIdAndUserId(postId, request.userId())) {
            throw new ArenaException(HttpStatus.CONFLICT, "User already liked this pitch.");
        }
        PostLike like = new PostLike();
        like.setPost(post);
        like.setUserId(request.userId());
        PostLike saved = postLikeRepository.save(like);
        viralityService.addHumanLike(postId);
        eventService.publish("HUMAN_LIKE", postId, "Investor interest signal added to pitch " + postId);
        return saved;
    }

    public List<Post> posts() {
        return postRepository.findAll();
    }

    public Post findPost(Long postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new ArenaException(HttpStatus.NOT_FOUND, "Post not found."));
    }

    public List<Comment> comments(Long postId) {
        findPost(postId);
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId);
    }

    public long commentCount(Long postId) {
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId).size();
    }

    private Comment findComment(Long commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new ArenaException(HttpStatus.NOT_FOUND, "Parent comment not found."));
    }

    private void validateAuthor(AuthorType type, Long id) {
        if (type == AuthorType.USER) {
            userRepository.findById(id).orElseThrow(() -> new ArenaException(HttpStatus.NOT_FOUND, "User not found."));
            return;
        }
        botRepository.findById(id).orElseThrow(() -> new ArenaException(HttpStatus.NOT_FOUND, "Bot not found."));
    }

    private Long targetHuman(Post post, Comment parent) {
        if (parent != null && parent.getAuthorType() == AuthorType.USER) {
            return parent.getAuthorId();
        }
        if (post.getAuthorType() == AuthorType.USER) {
            return post.getAuthorId();
        }
        return null;
    }
}
