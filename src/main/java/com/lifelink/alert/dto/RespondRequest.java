package com.lifelink.alert.dto;

import com.lifelink.response.ResponseDecision;
import jakarta.validation.constraints.NotNull;

public record RespondRequest(
        @NotNull ResponseDecision decision
) {
}
