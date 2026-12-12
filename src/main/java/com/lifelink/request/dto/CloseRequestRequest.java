package com.lifelink.request.dto;

import com.lifelink.request.RequestStatus;
import jakarta.validation.constraints.NotNull;

public record CloseRequestRequest(
        @NotNull RequestStatus status
) {
}
