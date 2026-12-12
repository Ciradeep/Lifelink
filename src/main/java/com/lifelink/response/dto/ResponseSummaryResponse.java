package com.lifelink.response.dto;

import com.lifelink.common.BloodGroup;
import com.lifelink.response.DonorResponse;
import com.lifelink.response.ResponseDecision;

import java.time.Instant;

/** Hospital-facing view of a donor's response - phone shown only once accepted. */
public record ResponseSummaryResponse(
        Long responseId,
        Long donorId,
        String donorName,
        BloodGroup donorBloodGroup,
        String donorPhone,
        ResponseDecision decision,
        Instant respondedAt
) {
    public static ResponseSummaryResponse from(DonorResponse response) {
        boolean accepted = response.getDecision() == ResponseDecision.ACCEPTED;
        return new ResponseSummaryResponse(
                response.getId(),
                response.getDonor().getUserId(),
                response.getDonor().getFullName(),
                response.getDonor().getBloodGroup(),
                accepted ? response.getDonor().getPhone() : null,
                response.getDecision(),
                response.getRespondedAt()
        );
    }
}
