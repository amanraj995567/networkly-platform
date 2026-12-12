package com.aman.userservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KafkaConfig {

    public static final String USER_CREATED_TOPIC = "user_created_topic";

    @Bean
    public NewTopic userCreated() {
        return new NewTopic(USER_CREATED_TOPIC, 3, (short) 1);
    }
}
