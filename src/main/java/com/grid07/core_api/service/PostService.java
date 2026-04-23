package com.grid07.core_api.service;

import com.grid07.core_api.config.RedisKeys;
import com.grid07.core_api.dto.CreateCommentRequest;
import com.grid07.core_api.dto.CreatePostRequest;
import com.grid07.core_api.entity.Comment;
import com.grid07.core_api.entity.Post;
import com.grid07.core_api.enums.AuthorType;
import com.grid07.core_api.exception.GuardrailException;
import com.grid07.core_api.repository.CommentRepository;
import com.grid07.core_api.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.script.RedisScript;
import java.util.List;

import com.grid07.core_api.service.NotificationService;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final NotificationService notificationService;
    private final RedisScript<Long> incrementIfBelowCapScript;

    private static final int MAX_BOT_REPLIES = 100;
    private static final int MAX_DEPTH_LEVEL = 20;
    private static final long COOLDOWN_SECONDS = 600; // 10 minutes

    // Create Post
    @Transactional
    public Post createPost(CreatePostRequest request) {
        AuthorType authorType = parseAuthorType(request.getAuthorType());

        Post post = Post.builder()
                .authorId(request.getAuthorId())
                .authorType(authorType)
                .content(request.getContent())
                .build();

        return postRepository.save(post);
    }

    // Like Post
    @Transactional
    public void likePost(Long postId, Long userId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new GuardrailException("Post not found", HttpStatus.NOT_FOUND));

        // +20 points for human like
        redisTemplate.opsForValue().increment(RedisKeys.viralityScore(postId), 20);
        log.info("Human like on post {}. Virality score incremented by 20.", postId);
    }

    //  Add Comment
    @Transactional
    public Comment addComment(Long postId, CreateCommentRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new GuardrailException("Post not found", HttpStatus.NOT_FOUND));

        AuthorType authorType = parseAuthorType(request.getAuthorType());

        // ── Guardrail: Vertical Cap ──
        if (request.getDepthLevel() > MAX_DEPTH_LEVEL) {
            throw new GuardrailException(
                    "Comment thread too deep. Maximum depth is " + MAX_DEPTH_LEVEL,
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        // ── Guardrail: Bot-specific checks ──
        if (authorType == AuthorType.BOT) {
            enforceHorizontalCap(postId);
            enforceCooldownCap(postId, request.getAuthorId(), post.getAuthorId());

            // +1 point for bot reply
            redisTemplate.opsForValue().increment(RedisKeys.viralityScore(postId), 1);
            log.info("Bot reply on post {}. Virality score incremented by 1.", postId);
        } else {
            // +50 points for human comment
            redisTemplate.opsForValue().increment(RedisKeys.viralityScore(postId), 50);
            log.info("Human comment on post {}. Virality score incremented by 50.", postId);
        }

        Comment comment = Comment.builder()
                .postId(postId)
                .authorId(request.getAuthorId())
                .authorType(authorType)
                .content(request.getContent())
                .depthLevel(request.getDepthLevel())
                .build();

        Comment saved = commentRepository.save(comment);

// Trigger notification if bot interaction
        if (authorType == AuthorType.BOT) {
            notificationService.handleBotInteraction(
                    request.getAuthorId(),
                    post.getAuthorId(),
                    "Bot-" + request.getAuthorId()
            );
        }

        return saved;
    }

    //  Guardrail: Horizontal Cap
    private void enforceHorizontalCap(Long postId) {
        String key = RedisKeys.botCount(postId);

        Long result = redisTemplate.execute(
                incrementIfBelowCapScript,
                List.of(key),
                String.valueOf(MAX_BOT_REPLIES)
        );

        if (result == null || result == -1L) {
            throw new GuardrailException(
                    "Bot reply limit reached for this post. Maximum is " + MAX_BOT_REPLIES,
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }
    }

    // Guardrail: Cooldown Cap
    private void enforceCooldownCap(Long postId, Long botId, Long humanId) {
        String key = RedisKeys.cooldown(botId, humanId);
        Boolean exists = redisTemplate.hasKey(key);

        if (Boolean.TRUE.equals(exists)) {
            throw new GuardrailException(
                    "Bot " + botId + " is on cooldown for this user. Try again in 10 minutes.",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        redisTemplate.opsForValue().set(key, "1", Duration.ofSeconds(COOLDOWN_SECONDS));
    }

    //  Helper
    private AuthorType parseAuthorType(String type) {
        try {
            return AuthorType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new GuardrailException("Invalid authorType. Must be USER or BOT", HttpStatus.BAD_REQUEST);
        }
    }
}