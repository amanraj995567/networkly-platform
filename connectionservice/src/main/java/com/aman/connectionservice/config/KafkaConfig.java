package com.aman.connectionservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KafkaConfig {

    public static final String CONNECTION_REQUEST_TOPIC = "connection_request_topic";
    public static final String CONNECTION_ACCEPT_TOPIC = "connection_accept_topic";

    @Bean
    public NewTopic connectionRequestTopic() {
        return new NewTopic(CONNECTION_REQUEST_TOPIC, 3, (short) 1);
    }




    @Bean
    public NewTopic connectionAcceptTopic() {
        return new NewTopic(CONNECTION_ACCEPT_TOPIC, 3, (short) 1);
    }
}
