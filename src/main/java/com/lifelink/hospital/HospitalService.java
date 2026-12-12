package com.lifelink.hospital;

import com.lifelink.common.exceptions.ResourceNotFoundException;
import com.lifelink.hospital.dto.HospitalProfileResponse;
import com.lifelink.hospital.dto.HospitalRegisterRequest;
import com.lifelink.hospital.dto.HospitalUpdateRequest;
import com.lifelink.user.Role;
import com.lifelink.user.User;
import com.lifelink.user.UserAccountService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HospitalService {

    private final HospitalRepository hospitalRepository;
    private final UserAccountService userAccountService;

    public HospitalService(HospitalRepository hospitalRepository, UserAccountService userAccountService) {
        this.hospitalRepository = hospitalRepository;
        this.userAccountService = userAccountService;
    }

    @Transactional
    public HospitalProfileResponse register(HospitalRegisterRequest request) {
        User user = userAccountService.createUser(request.email(), request.password(), Role.HOSPITAL);
        Hospital hospital = new Hospital(
                user,
                request.name(),
                request.address(),
                request.phone(),
                request.latitude(),
                request.longitude(),
                request.licenseNo()
        );
        Hospital saved = hospitalRepository.save(hospital);
        return HospitalProfileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public HospitalProfileResponse getProfile(Long hospitalId) {
        return HospitalProfileResponse.from(findOrThrow(hospitalId));
    }

    @Transactional
    public HospitalProfileResponse updateProfile(Long hospitalId, HospitalUpdateRequest request) {
        Hospital hospital = findOrThrow(hospitalId);
        hospital.setName(request.name());
        hospital.setAddress(request.address());
        hospital.setPhone(request.phone());
        hospital.setLatitude(request.latitude());
        hospital.setLongitude(request.longitude());
        hospital.setLicenseNo(request.licenseNo());
        return HospitalProfileResponse.from(hospital);
    }

    private Hospital findOrThrow(Long hospitalId) {
        return hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));
    }
}
