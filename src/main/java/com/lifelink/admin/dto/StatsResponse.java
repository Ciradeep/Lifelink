package com.lifelink.admin.dto;

public record StatsResponse(
        long totalDonors,
        long totalHospitals,
        long pendingHospitals,
        long approvedHospitals,
        long blockedHospitals
) {
}
