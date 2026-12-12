package com.lifelink.admin;

import com.lifelink.admin.dto.HospitalSummaryResponse;
import com.lifelink.admin.dto.StatsResponse;
import com.lifelink.common.dto.PageResponse;
import com.lifelink.common.exceptions.ResourceNotFoundException;
import com.lifelink.donor.DonorRepository;
import com.lifelink.hospital.ApprovalStatus;
import com.lifelink.hospital.Hospital;
import com.lifelink.hospital.HospitalRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final HospitalRepository hospitalRepository;
    private final DonorRepository donorRepository;

    public AdminService(HospitalRepository hospitalRepository, DonorRepository donorRepository) {
        this.hospitalRepository = hospitalRepository;
        this.donorRepository = donorRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<HospitalSummaryResponse> listHospitals(ApprovalStatus status, Pageable pageable) {
        Page<Hospital> page = status == null
                ? hospitalRepository.findAll(pageable)
                : hospitalRepository.findByApprovalStatus(status, pageable);
        return PageResponse.of(page.map(HospitalSummaryResponse::from));
    }

    @Transactional
    public HospitalSummaryResponse approveHospital(Long hospitalId) {
        Hospital hospital = findOrThrow(hospitalId);
        hospital.setApprovalStatus(ApprovalStatus.APPROVED);
        return HospitalSummaryResponse.from(hospital);
    }

    @Transactional
    public HospitalSummaryResponse blockHospital(Long hospitalId) {
        Hospital hospital = findOrThrow(hospitalId);
        hospital.setApprovalStatus(ApprovalStatus.BLOCKED);
        return HospitalSummaryResponse.from(hospital);
    }

    @Transactional(readOnly = true)
    public StatsResponse getStats() {
        return new StatsResponse(
                donorRepository.count(),
                hospitalRepository.count(),
                hospitalRepository.countByApprovalStatus(ApprovalStatus.PENDING),
                hospitalRepository.countByApprovalStatus(ApprovalStatus.APPROVED),
                hospitalRepository.countByApprovalStatus(ApprovalStatus.BLOCKED)
        );
    }

    private Hospital findOrThrow(Long hospitalId) {
        return hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));
    }
}
