package com.aman.postservice.service;

import com.aman.postservice.client.ConnectionServiceClient;
import com.aman.postservice.dto.PersonDto;
import com.aman.postservice.dto.PostLikeDto;
import com.aman.postservice.entity.PostLike;
import com.aman.postservice.event.PostLiked;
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
public class PostLikeService {

    private final PostLikeRepository postLikeRepository;
    private final PostRepository postRepository;
    private final ModelMapper modelMapper;
    private final KafkaTemplate<Long, PostLiked> postLikedKafkaTemplate;
    private final ConnectionServiceClient connectionServiceClient;

    @Transactional
    public void likePost(Long postId, Long userId) {
        log.info("User {} liking post {}", userId, postId);
        assertPostExists(postId);

        if (postLikeRepository.existsByUserIdAndPostId(userId, postId)) {
            throw new BadRequestException("Post " + postId + " is already liked by user " + userId);
        }

        PostLike postLike = new PostLike();
        postLike.setPostId(postId);
        postLike.setUserId(userId);
        postLikeRepository.save(postLike);

        // notify all first-degree connections of the user who liked the post
        List<PersonDto> connections = connectionServiceClient.getFirstDegreeConnections(userId);
        for (PersonDto connection : connections) {
            PostLiked event = PostLiked.builder()
                    .postId(postId)
                    .likedByUserId(userId)
                    .ownerUserId(connection.getUserId())
                    .build();
            postLikedKafkaTemplate.send("post_liked_topic", event);
        }
    }

    @Transactional
    public void unlikePost(Long postId, Long userId) {
        log.info("User {} unliking post {}", userId, postId);
        assertPostExists(postId);

        long deleted = postLikeRepository.deleteByUserIdAndPostId(userId, postId);
        if (deleted == 0) {
            throw new BadRequestException("Post " + postId + " is not liked by user " + userId);
        }
    }

    @Transactional(readOnly = true)
    public long getLikeCount(Long postId) {
        assertPostExists(postId);
        return postLikeRepository.countByPostId(postId);
    }

    @Transactional(readOnly = true)
    public List<PostLikeDto> getLikesOfPost(Long postId) {
        assertPostExists(postId);
        return postLikeRepository.findByPostIdOrderByCreatedAtDesc(postId).stream()
                .map(like -> modelMapper.map(like, PostLikeDto.class))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isLikedByUser(Long postId, Long userId) {
        assertPostExists(postId);
        return postLikeRepository.existsByUserIdAndPostId(userId, postId);
    }

    private void assertPostExists(Long postId) {
        if (!postRepository.existsById(postId)) {
            throw new ResourceNotFoundException("Post not found with id: " + postId);
        }
    }
}
