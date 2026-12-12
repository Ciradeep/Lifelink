package com.lifelink.request.dto;

import com.lifelink.common.BloodGroup;
import com.lifelink.request.BloodRequest;
import com.lifelink.request.RequestStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record RequestResponse(
        Long id,
        Long hospitalId,
        String hospitalName,
        BloodGroup bloodGroup,
        int unitsNeeded,
        BigDecimal radiusKm,
        RequestStatus status,
        String notes,
        Instant expiresAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static RequestResponse from(BloodRequest request) {
        return new RequestResponse(
                request.getId(),
                request.getHospital().getUserId(),
                request.getHospital().getName(),
                request.getBloodGroup(),
                request.getUnitsNeeded(),
                request.getRadiusKm(),
                request.getStatus(),
                request.getNotes(),
                request.getExpiresAt(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
