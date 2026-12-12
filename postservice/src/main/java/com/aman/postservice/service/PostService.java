package com.aman.postservice.service;


import com.aman.postservice.client.ConnectionServiceClient;
import com.aman.postservice.dto.PersonDto;
import com.aman.postservice.dto.PostCreateRequestDto;
import com.aman.postservice.dto.PostDto;
import com.aman.postservice.entity.Post;
import com.aman.postservice.event.PostCreated;
import com.aman.postservice.exception.BadRequestException;
import com.aman.postservice.exception.ResourceNotFoundException;
import com.aman.postservice.repository.PostLikeRepository;
import com.aman.postservice.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final ModelMapper modelMapper;
    private final ConnectionServiceClient connectionServiceClient;
    private final KafkaTemplate<Long, PostCreated> postCreatedKafkaTemplate;


    @Transactional
    public PostDto createPost(PostCreateRequestDto postCreateRequestDto, Long userId) {
        log.info("Creating post for user {}", userId);
        Post post = modelMapper.map(postCreateRequestDto, Post.class);
        post.setUserId(userId);
        post = postRepository.save(post);

        // we have to fetch its first degree connection of this userId  to send events
       List<PersonDto> personDtoList = connectionServiceClient.getFirstDegreeConnections(userId);

       for(PersonDto personDto : personDtoList){
           PostCreated postCreated = PostCreated.builder()
                   .postId(post.getId())
                   .content(post.getContent())
                   .ownerUserId(userId)
                   .userId(personDto.getUserId())
                   .build();
           postCreatedKafkaTemplate.send("post_create_topic", postCreated);
       }
        return modelMapper.map(post, PostDto.class);
    }

    @Transactional(readOnly = true)
    public PostDto getPostById(Long postId) {
        log.debug("Fetching post with id {}", postId);
        return modelMapper.map(findPostOrThrow(postId), PostDto.class);
    }

    @Transactional(readOnly = true)
    public List<PostDto> getAllPostsOfUser(Long userId) {
        log.debug("Fetching all posts of user {}", userId);
        return postRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(post -> modelMapper.map(post, PostDto.class))
                .toList();
    }

    @Transactional
    public PostDto updatePost(Long postId, PostCreateRequestDto updateRequest, Long userId) {
        log.info("User {} updating post {}", userId, postId);
        Post post = findPostOrThrow(postId);
        assertOwner(post, userId);
        post.setContent(updateRequest.getContent());
        post = postRepository.save(post);
        return modelMapper.map(post, PostDto.class);
    }

    @Transactional
    public void deletePost(Long postId, Long userId) {
        log.info("User {} deleting post {}", userId, postId);
        Post post = findPostOrThrow(postId);
        assertOwner(post, userId);
        postLikeRepository.deleteByPostId(postId);
        postRepository.delete(post);
    }

    Post findPostOrThrow(Long postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found with id: " + postId));
    }

    private void assertOwner(Post post, Long userId) {
        if (!post.getUserId().equals(userId)) {
            throw new BadRequestException("User " + userId + " is not the owner of post " + post.getId());
        }
    }
}
