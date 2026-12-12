package com.lifelink.admin.dto;

import com.lifelink.hospital.ApprovalStatus;
import com.lifelink.hospital.Hospital;

public record HospitalSummaryResponse(
        Long id,
        String email,
        String name,
        String licenseNo,
        ApprovalStatus approvalStatus
) {
    public static HospitalSummaryResponse from(Hospital hospital) {
        return new HospitalSummaryResponse(
                hospital.getUserId(),
                hospital.getUser().getEmail(),
                hospital.getName(),
                hospital.getLicenseNo(),
                hospital.getApprovalStatus()
        );
    }
}
