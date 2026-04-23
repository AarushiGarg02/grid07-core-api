package com.grid07.core_api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LikeRequest {

    @NotNull(message = "userId is required")
    private Long userId;
}