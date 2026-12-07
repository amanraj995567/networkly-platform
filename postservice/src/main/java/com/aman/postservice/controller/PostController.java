package com.aman.postservice.controller;


import com.aman.postservice.dto.PostCreateRequestDto;
import com.aman.postservice.dto.PostDto;
import com.aman.postservice.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/core")
public class PostController {

    // TODO: replace with the authenticated user's id once auth (userservice / gateway) is in place
    private static final Long CURRENT_USER_ID = 1L;

    private final PostService postService;

    // create post
    @PostMapping
    public ResponseEntity<PostDto> createPost(@Valid @RequestBody PostCreateRequestDto postCreateRequestDto) {
        PostDto postDto = postService.createPost(postCreateRequestDto, CURRENT_USER_ID);
        return new ResponseEntity<>(postDto, HttpStatus.CREATED);
    }

    // getPostById
    @GetMapping("/{postId}")
    public ResponseEntity<PostDto> getPostById(@PathVariable Long postId) {
        return ResponseEntity.ok(postService.getPostById(postId));
    }

    // getAllPostsOfUser
    @GetMapping("/users/{userId}/allPosts")
    public ResponseEntity<List<PostDto>> getAllPostsOfUser(@PathVariable Long userId) {
        return ResponseEntity.ok(postService.getAllPostsOfUser(userId));
    }

    // update post
    @PutMapping("/{postId}")
    public ResponseEntity<PostDto> updatePost(@PathVariable Long postId,
                                              @Valid @RequestBody PostCreateRequestDto updateRequest) {
        return ResponseEntity.ok(postService.updatePost(postId, updateRequest, CURRENT_USER_ID));
    }

    // delete post
    @DeleteMapping("/{postId}")
    public ResponseEntity<Void> deletePost(@PathVariable Long postId) {
        postService.deletePost(postId, CURRENT_USER_ID);
        return ResponseEntity.noContent().build();
    }
}
