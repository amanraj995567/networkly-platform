package com.aman.postservice.event;


import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PostCreated {
    private Long ownerUserId;
    private Long postId;
    private String content;
    private  Long userId;
}
