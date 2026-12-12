package com.aman.connectionservice.consumer;

import com.aman.connectionservice.event.UserCreated;
import com.aman.connectionservice.service.PersonService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserConsumer {

    private final PersonService personService;

    @KafkaListener(topics = "user_created_topic")
    public void handleUserCreated(UserCreated userCreated) {
        log.info("Received user created event {}", userCreated);
        if (userCreated.getUserId() == null) {
            log.warn("Ignoring user created event without userId: {}", userCreated);
            return;
        }
        personService.createPerson(userCreated.getUserId(), userCreated.getName());
    }
}
