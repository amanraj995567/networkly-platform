package com.aman.connectionservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Published when senderId sends a connection request to receiverId. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConnectionRequested {
    private Long senderId;
    private Long receiverId;
}
