package com.lifelink.response.dto;

import com.lifelink.response.DonorResponse;
import com.lifelink.response.ResponseDecision;
import com.lifelink.request.RequestStatus;

import java.time.Instant;

public record DonorResponseHistoryItem(
        Long responseId,
        Long requestId,
        String hospitalName,
        ResponseDecision decision,
        RequestStatus requestStatus,
        Instant respondedAt
) {
    public static DonorResponseHistoryItem from(DonorResponse response) {
        return new DonorResponseHistoryItem(
                response.getId(),
                response.getRequest().getId(),
                response.getRequest().getHospital().getName(),
                response.getDecision(),
                response.getRequest().getStatus(),
                response.getRespondedAt()
        );
    }
}
