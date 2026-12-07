package com.aman.postservice.controller;


import com.aman.postservice.dto.PostLikeDto;
import com.aman.postservice.service.PostLikeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@RequestMapping("/likes")
@RestController
public class PostLikesController {

    // TODO: replace with the authenticated user's id once auth (userservice / gateway) is in place
    private static final Long CURRENT_USER_ID = 1L;

    private final PostLikeService postLikeService;

    // like a post
    @PostMapping("/{postId}")
    public ResponseEntity<Void> likePost(@PathVariable Long postId) {
        postLikeService.likePost(postId, CURRENT_USER_ID);
        return ResponseEntity.noContent().build();
    }

    // unlike a post
    @DeleteMapping("/{postId}")
    public ResponseEntity<Void> unlikePost(@PathVariable Long postId) {
        postLikeService.unlikePost(postId, CURRENT_USER_ID);
        return ResponseEntity.noContent().build();
    }

    // all likes of a post
    @GetMapping("/{postId}")
    public ResponseEntity<List<PostLikeDto>> getLikesOfPost(@PathVariable Long postId) {
        return ResponseEntity.ok(postLikeService.getLikesOfPost(postId));
    }

    // like count of a post
    @GetMapping("/{postId}/count")
    public ResponseEntity<Map<String, Long>> getLikeCount(@PathVariable Long postId) {
        return ResponseEntity.ok(Map.of("postId", postId, "likeCount", postLikeService.getLikeCount(postId)));
    }

    // has the current user liked this post
    @GetMapping("/{postId}/me")
    public ResponseEntity<Map<String, Object>> isLikedByCurrentUser(@PathVariable Long postId) {
        return ResponseEntity.ok(Map.of("postId", postId, "liked", postLikeService.isLikedByUser(postId, CURRENT_USER_ID)));
    }
}
