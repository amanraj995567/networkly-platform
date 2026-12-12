package com.aman.userservice.event;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserCreated {
    private Long userId;
    private String name;
}
