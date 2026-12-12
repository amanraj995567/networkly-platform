package com.aman.connectionservice.controller;


import com.aman.connectionservice.auth.AuthContextHolder;
import com.aman.connectionservice.entity.Person;
import com.aman.connectionservice.service.ConnectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/core")
public class ConnectionController {
    private final ConnectionService connectionService;

    // used by post-service (Feign) to fan out notifications
    @GetMapping("/{userId}/first-degree")
    public ResponseEntity<List<Person>> getFirstDegreeConnections(@PathVariable Long userId) {
        return ResponseEntity.ok(connectionService.getFirstDegreeConnections(userId));
    }

    // people who have sent the current user a connection request
    @GetMapping("/requests")
    public ResponseEntity<List<Person>> getPendingRequests() {
        return ResponseEntity.ok(connectionService.getPendingRequests(AuthContextHolder.requireUserId()));
    }

    // current user sends a request to userId
    @PostMapping("/request/{userId}")
    public ResponseEntity<Void> sendConnectionRequest(@PathVariable Long userId) {
        connectionService.sendConnectionRequest(AuthContextHolder.requireUserId(), userId);
        return ResponseEntity.noContent().build();
    }

    // current user accepts the request userId sent them
    @PostMapping("/accept/{userId}")
    public ResponseEntity<Void> acceptConnectionRequest(@PathVariable Long userId) {
        connectionService.acceptConnectionRequest(userId, AuthContextHolder.requireUserId());
        return ResponseEntity.noContent().build();
    }

    // current user rejects the request userId sent them
    @PostMapping("/reject/{userId}")
    public ResponseEntity<Void> rejectConnectionRequest(@PathVariable Long userId) {
        connectionService.rejectConnectionRequest(userId, AuthContextHolder.requireUserId());
        return ResponseEntity.noContent().build();
    }
}
