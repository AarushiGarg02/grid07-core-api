package com.grid07.core_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreatePostRequest {

    @NotNull(message = "authorId is required")
    private Long authorId;

    @NotBlank(message = "content cannot be blank")
    private String content;

    @NotNull(message = "authorType is required (USER or BOT)")
    private String authorType;
}