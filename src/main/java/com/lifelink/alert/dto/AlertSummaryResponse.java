package com.lifelink.alert.dto;

import com.lifelink.common.BloodGroup;
import com.lifelink.request.RequestStatus;

import java.time.Instant;

public record AlertSummaryResponse(
        Long alertId,
        Long requestId,
        String hospitalName,
        BloodGroup bloodGroup,
        int unitsNeeded,
        double distanceKm,
        RequestStatus requestStatus,
        boolean canRespond,
        Instant createdAt
) {
}
