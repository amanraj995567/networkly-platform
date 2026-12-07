package com.aman.postservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PostCreateRequestDto {

  @NotBlank(message = "Post content must not be blank")
  @Size(max = 255, message = "Post content must be at most 255 characters")
  private String content;
}
