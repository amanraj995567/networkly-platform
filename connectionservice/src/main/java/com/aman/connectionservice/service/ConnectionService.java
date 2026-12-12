package com.aman.connectionservice.service;


import com.aman.connectionservice.config.KafkaConfig;
import com.aman.connectionservice.entity.Person;
import com.aman.connectionservice.event.ConnectionAccepted;
import com.aman.connectionservice.event.ConnectionRequested;
import com.aman.connectionservice.exception.BadRequestException;
import com.aman.connectionservice.exception.ResourceNotFoundException;
import com.aman.connectionservice.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConnectionService {

    private final PersonRepository personRepository;
    private final KafkaTemplate<Long, ConnectionRequested> connectionRequestedKafkaTemplate;
    private final KafkaTemplate<Long, ConnectionAccepted> connectionAcceptedKafkaTemplate;

    @Transactional(readOnly = true)
    public List<Person> getFirstDegreeConnections(Long userId) {
        return personRepository.getFirstDegreeConnections(userId);
    }

    @Transactional(readOnly = true)
    public List<Person> getPendingRequests(Long userId) {
        return personRepository.getPendingRequests(userId);
    }

    @Transactional
    public void sendConnectionRequest(Long senderId, Long receiverId) {
        log.info("User {} sending connection request to user {}", senderId, receiverId);

        if (senderId.equals(receiverId)) {
            throw new BadRequestException("You cannot send a connection request to yourself");
        }
        assertPersonExists(senderId);
        assertPersonExists(receiverId);

        if (personRepository.alreadyConnected(senderId, receiverId)) {
            throw new BadRequestException("You are already connected with user " + receiverId);
        }
        if (personRepository.connectionRequestExists(senderId, receiverId)) {
            throw new BadRequestException("Connection request already sent to user " + receiverId);
        }
        if (personRepository.connectionRequestExists(receiverId, senderId)) {
            throw new BadRequestException("User " + receiverId + " has already sent you a request; accept it instead");
        }

        personRepository.addConnectionRequest(senderId, receiverId);

        ConnectionRequested event = ConnectionRequested.builder()
                .senderId(senderId)
                .receiverId(receiverId)
                .build();
        // keyed by the user to be notified
        connectionRequestedKafkaTemplate.send(KafkaConfig.CONNECTION_REQUEST_TOPIC, receiverId, event);
    }

    /** receiverId (the current user) accepts the request that senderId sent them. */
    @Transactional
    public void acceptConnectionRequest(Long senderId, Long receiverId) {
        log.info("User {} accepting connection request from user {}", receiverId, senderId);
        assertRequestExists(senderId, receiverId);

        personRepository.acceptConnectionRequest(senderId, receiverId);

        ConnectionAccepted event = ConnectionAccepted.builder()
                .senderId(senderId)
                .receiverId(receiverId)
                .build();
        // keyed by the user to be notified: the one who sent the request
        connectionAcceptedKafkaTemplate.send(KafkaConfig.CONNECTION_ACCEPT_TOPIC, senderId, event);
    }

    /** receiverId (the current user) rejects the request that senderId sent them. */
    @Transactional
    public void rejectConnectionRequest(Long senderId, Long receiverId) {
        log.info("User {} rejecting connection request from user {}", receiverId, senderId);
        assertRequestExists(senderId, receiverId);
        personRepository.rejectConnectionRequest(senderId, receiverId);
    }

    private void assertPersonExists(Long userId) {
        if (!personRepository.existsByUserId(userId)) {
            throw new ResourceNotFoundException("User not found with id: " + userId);
        }
    }

    private void assertRequestExists(Long senderId, Long receiverId) {
        if (!personRepository.connectionRequestExists(senderId, receiverId)) {
            throw new ResourceNotFoundException("No pending connection request from user " + senderId);
        }
    }
}
