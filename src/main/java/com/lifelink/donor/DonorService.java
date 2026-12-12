package com.lifelink.donor;

import com.lifelink.common.exceptions.ResourceNotFoundException;
import com.lifelink.donor.dto.DonorProfileResponse;
import com.lifelink.donor.dto.DonorRegisterRequest;
import com.lifelink.donor.dto.DonorUpdateRequest;
import com.lifelink.user.Role;
import com.lifelink.user.User;
import com.lifelink.user.UserAccountService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DonorService {

    private final DonorRepository donorRepository;
    private final UserAccountService userAccountService;

    public DonorService(DonorRepository donorRepository, UserAccountService userAccountService) {
        this.donorRepository = donorRepository;
        this.userAccountService = userAccountService;
    }

    @Transactional
    public DonorProfileResponse register(DonorRegisterRequest request) {
        User user = userAccountService.createUser(request.email(), request.password(), Role.DONOR);
        Donor donor = new Donor(
                user,
                request.fullName(),
                request.phone(),
                request.bloodGroup(),
                request.latitude(),
                request.longitude()
        );
        Donor saved = donorRepository.save(donor);
        return DonorProfileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public DonorProfileResponse getProfile(Long donorId) {
        return DonorProfileResponse.from(findOrThrow(donorId));
    }

    @Transactional
    public DonorProfileResponse updateProfile(Long donorId, DonorUpdateRequest request) {
        Donor donor = findOrThrow(donorId);
        donor.setFullName(request.fullName());
        donor.setPhone(request.phone());
        donor.setBloodGroup(request.bloodGroup());
        donor.setLatitude(request.latitude());
        donor.setLongitude(request.longitude());
        donor.setLastDonationDate(request.lastDonationDate());
        return DonorProfileResponse.from(donor);
    }

    @Transactional
    public DonorProfileResponse setAvailability(Long donorId, boolean available) {
        Donor donor = findOrThrow(donorId);
        donor.setAvailable(available);
        return DonorProfileResponse.from(donor);
    }

    private Donor findOrThrow(Long donorId) {
        return donorRepository.findById(donorId)
                .orElseThrow(() -> new ResourceNotFoundException("Donor not found: " + donorId));
    }
}
