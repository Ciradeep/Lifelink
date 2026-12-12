package com.lifelink.admin;

import com.lifelink.admin.dto.HospitalSummaryResponse;
import com.lifelink.admin.dto.StatsResponse;
import com.lifelink.common.dto.PageResponse;
import com.lifelink.hospital.ApprovalStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/hospitals")
    public PageResponse<HospitalSummaryResponse> listHospitals(
            @RequestParam(required = false) ApprovalStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("userId").descending());
        return adminService.listHospitals(status, pageable);
    }

    @PatchMapping("/hospitals/{id}/approve")
    public HospitalSummaryResponse approve(@PathVariable Long id) {
        return adminService.approveHospital(id);
    }

    @PatchMapping("/hospitals/{id}/block")
    public HospitalSummaryResponse block(@PathVariable Long id) {
        return adminService.blockHospital(id);
    }

    @GetMapping("/stats")
    public StatsResponse stats() {
        return adminService.getStats();
    }
}
