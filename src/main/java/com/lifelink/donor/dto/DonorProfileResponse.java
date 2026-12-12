package com.lifelink.donor.dto;

import com.lifelink.common.BloodGroup;
import com.lifelink.donor.Donor;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DonorProfileResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        BloodGroup bloodGroup,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean available,
        LocalDate lastDonationDate
) {
    public static DonorProfileResponse from(Donor donor) {
        return new DonorProfileResponse(
                donor.getUserId(),
                donor.getUser().getEmail(),
                donor.getFullName(),
                donor.getPhone(),
                donor.getBloodGroup(),
                donor.getLatitude(),
                donor.getLongitude(),
                donor.isAvailable(),
                donor.getLastDonationDate()
        );
    }
}
