package com.aman.notificationService.consumer;


import com.aman.notificationService.entity.Notification;
import com.aman.notificationService.event.PostCreated;
import com.aman.notificationService.event.PostLiked;
import com.aman.notificationService.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostConsumer {
    private final NotificationService notificationService;

    @KafkaListener(topics = "post_create_topic")
    public void handlePostCreated(PostCreated postCreated) {
        log.info("Received post created event {}", postCreated);
        String message = String.format("Your connection with id: %d created this post: %s",
                postCreated.getOwnerUserId(), postCreated.getContent());

        Notification notification = Notification.builder()
                .message(message)
                .userId(postCreated.getUserId())
                .build();

        notificationService.addNotification(notification);
    }


    @KafkaListener(topics = "post_liked_topic")
    public void handlePostLiked(PostLiked postLiked) {
        log.info("Received post liked event {}", postLiked);

        String message = String.format("Your post with id: %d was liked by user with id: %d",
                postLiked.getPostId(), postLiked.getLikedByUserId());

        Notification notification = Notification.builder()
                .message(message)
                .userId(postLiked.getOwnerUserId())
                .build();

        notificationService.addNotification(notification);
    }
}
