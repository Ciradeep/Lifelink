package com.lifelink.hospital.dto;

import com.lifelink.hospital.ApprovalStatus;
import com.lifelink.hospital.Hospital;

import java.math.BigDecimal;

public record HospitalProfileResponse(
        Long id,
        String email,
        String name,
        String address,
        String phone,
        BigDecimal latitude,
        BigDecimal longitude,
        String licenseNo,
        ApprovalStatus approvalStatus
) {
    public static HospitalProfileResponse from(Hospital hospital) {
        return new HospitalProfileResponse(
                hospital.getUserId(),
                hospital.getUser().getEmail(),
                hospital.getName(),
                hospital.getAddress(),
                hospital.getPhone(),
                hospital.getLatitude(),
                hospital.getLongitude(),
                hospital.getLicenseNo(),
                hospital.getApprovalStatus()
        );
    }
}
