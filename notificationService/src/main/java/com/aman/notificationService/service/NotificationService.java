package com.aman.notificationService.service;

import com.aman.notificationService.entity.Notification;
import com.aman.notificationService.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    private final NotificationRepository notificationRepository;

    public void addNotification(Notification notification){
        log.info("Adding  notification to DB  {}",notification);
        notification = notificationRepository.save(notification);

        // sendMailer to send email

        // FCM


    }
}
