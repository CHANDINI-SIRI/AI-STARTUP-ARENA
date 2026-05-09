package com.grid07.arena.api;

import com.grid07.arena.api.dto.Requests.CreateBotRequest;
import com.grid07.arena.api.dto.Requests.CreateCommentRequest;
import com.grid07.arena.api.dto.Requests.CreatePostRequest;
import com.grid07.arena.api.dto.Requests.CreateUserRequest;
import com.grid07.arena.api.dto.Requests.LikePostRequest;
import com.grid07.arena.api.dto.Responses.BotResponse;
import com.grid07.arena.api.dto.Responses.CommentResponse;
import com.grid07.arena.api.dto.Responses.DashboardResponse;
import com.grid07.arena.api.dto.Responses.MetricsResponse;
import com.grid07.arena.api.dto.Responses.PostResponse;
import com.grid07.arena.api.dto.Responses.UserResponse;
import com.grid07.arena.domain.Comment;
import com.grid07.arena.domain.Post;
import com.grid07.arena.repo.PostLikeRepository;
import com.grid07.arena.service.ArenaMapper;
import com.grid07.arena.service.ArenaService;
import com.grid07.arena.service.EventService;
import com.grid07.arena.service.GuardrailService;
import com.grid07.arena.service.ViralityService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api")
public class ArenaController {
    private final ArenaService arenaService;
    private final ArenaMapper mapper;
    private final ViralityService viralityService;
    private final GuardrailService guardrailService;
    private final PostLikeRepository postLikeRepository;
    private final EventService eventService;

    public ArenaController(ArenaService arenaService, ArenaMapper mapper, ViralityService viralityService,
                           GuardrailService guardrailService, PostLikeRepository postLikeRepository,
                           EventService eventService) {
        this.arenaService = arenaService;
        this.mapper = mapper;
        this.viralityService = viralityService;
        this.guardrailService = guardrailService;
        this.postLikeRepository = postLikeRepository;
        this.eventService = eventService;
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return mapper.user(arenaService.createUser(request));
    }

    @PostMapping("/bots")
    @ResponseStatus(HttpStatus.CREATED)
    public BotResponse createBot(@Valid @RequestBody CreateBotRequest request) {
        return mapper.bot(arenaService.createBot(request));
    }

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse createPost(@Valid @RequestBody CreatePostRequest request) {
        return mapper.post(arenaService.createPost(request));
    }

    @GetMapping("/posts")
    public List<PostResponse> posts() {
        return arenaService.posts().stream().map(mapper::post).toList();
    }

    @GetMapping("/posts/{postId}")
    public PostResponse post(@PathVariable Long postId) {
        return mapper.post(arenaService.findPost(postId));
    }

    @PostMapping("/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse createComment(@PathVariable Long postId, @Valid @RequestBody CreateCommentRequest request) {
        return mapper.comment(arenaService.createComment(postId, request));
    }

    @GetMapping("/posts/{postId}/comments")
    public List<CommentResponse> comments(@PathVariable Long postId) {
        return arenaService.comments(postId).stream().map(mapper::comment).toList();
    }

    @PostMapping("/posts/{postId}/like")
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse likePost(@PathVariable Long postId, @Valid @RequestBody LikePostRequest request) {
        arenaService.likePost(postId, request);
        return mapper.post(arenaService.findPost(postId));
    }

    @GetMapping("/posts/{postId}/virality")
    public MetricsResponse virality(@PathVariable Long postId) {
        Post post = arenaService.findPost(postId);
        long comments = arenaService.comments(post.getId()).size();
        return new MetricsResponse(
                post.getId(),
                viralityService.score(post.getId()),
                guardrailService.botReplyCount(post.getId()),
                postLikeRepository.countByPostId(post.getId()),
                comments
        );
    }

    @GetMapping("/metrics/posts/{postId}")
    public MetricsResponse metrics(@PathVariable Long postId) {
        return virality(postId);
    }

    @GetMapping("/arena/live")
    public DashboardResponse liveArena() {
        return new DashboardResponse(arenaService.posts().stream().map(mapper::post).toList());
    }

    @GetMapping("/events/stream")
    public SseEmitter streamEvents() {
        return eventService.subscribe();
    }
}
