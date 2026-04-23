package com.grid07.core_api.controller;

import com.grid07.core_api.dto.ApiResponse;
import com.grid07.core_api.dto.CreateCommentRequest;
import com.grid07.core_api.dto.CreatePostRequest;
import com.grid07.core_api.dto.LikeRequest;
import com.grid07.core_api.entity.Comment;
import com.grid07.core_api.entity.Post;
import com.grid07.core_api.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @PostMapping
    public ResponseEntity<ApiResponse<Post>> createPost(@Valid @RequestBody CreatePostRequest request) {
        Post post = postService.createPost(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Post created successfully", post));
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<ApiResponse<Comment>> addComment(
            @PathVariable Long postId,
            @Valid @RequestBody CreateCommentRequest request) {
        Comment comment = postService.addComment(postId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Comment added successfully", comment));
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<ApiResponse<Void>> likePost(
            @PathVariable Long postId,
            @Valid @RequestBody LikeRequest request) {
        postService.likePost(postId, request.getUserId());
        return ResponseEntity.ok(ApiResponse.success("Post liked successfully", null));
    }
}