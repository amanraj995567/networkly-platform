package com.aman.connectionservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Published when receiverId accepts the connection request that senderId sent. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConnectionAccepted {
    private Long senderId;
    private Long receiverId;
}
