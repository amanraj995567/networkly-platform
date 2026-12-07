package com.aman.postservice.repository;

import com.aman.postservice.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    boolean existsByUserIdAndPostId(Long userId, Long postId);

    long deleteByUserIdAndPostId(Long userId, Long postId);

    long deleteByPostId(Long postId);

    long countByPostId(Long postId);

    List<PostLike> findByPostIdOrderByCreatedAtDesc(Long postId);
}
