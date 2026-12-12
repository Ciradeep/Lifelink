package com.lifelink.request.dto;

import com.lifelink.common.BloodGroup;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateRequestRequest(
        @NotNull BloodGroup bloodGroup,
        @Positive @Max(100) int unitsNeeded,
        @DecimalMin("0.1") @DecimalMax("500") BigDecimal radiusKm,
        @Size(max = 500) String notes,
        @Positive @Max(720) Integer expiresInHours
) {
}
