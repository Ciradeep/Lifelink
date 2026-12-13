package com.lifelink.config;

import com.lifelink.donor.DonorService;
import com.lifelink.donor.dto.DonorRegisterRequest;
import com.lifelink.hospital.ApprovalStatus;
import com.lifelink.hospital.Hospital;
import com.lifelink.hospital.HospitalRepository;
import com.lifelink.hospital.HospitalService;
import com.lifelink.hospital.dto.HospitalRegisterRequest;
import com.lifelink.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Dummy donors and hospitals for local manual testing, so a fresh dev database
 * isn't an empty one. Dev-profile only, and idempotent - safe to restart the
 * app against the same database any number of times.
 */
@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final DonorService donorService;
    private final HospitalService hospitalService;
    private final HospitalRepository hospitalRepository;

    public DevDataSeeder(UserRepository userRepository, DonorService donorService,
                          HospitalService hospitalService, HospitalRepository hospitalRepository) {
        this.userRepository = userRepository;
        this.donorService = donorService;
        this.hospitalService = hospitalService;
        this.hospitalRepository = hospitalRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Bengaluru city-center coordinates, spread a few km apart, so the seeded
        // donors sit inside a seeded hospital's default 10km matching radius.
        seedDonor("seed.donor.opos@example.com", "Asha Rao", "9810000001", "O+",
                "12.9716", "77.5946", null);
        seedDonor("seed.donor.oneg@example.com", "Vikram Shah", "9810000002", "O-",
                "12.9800", "77.6000", null);
        seedDonor("seed.donor.apos@example.com", "Priya Nair", "9810000003", "A+",
                "12.9600", "77.5900", null);
        seedDonor("seed.donor.abneg@example.com", "Rahul Verma", "9810000004", "AB-",
                "13.0100", "77.5700", "2026-11-01"); // recently donated - in cooldown on purpose

        Long approvedHospitalId = seedHospital("seed.hospital.approved@example.com", "City Central Hospital",
                "MG Road, Bengaluru", "9820000001", "12.9716", "77.5946", "LIC-SEED-1");
        if (approvedHospitalId != null) {
            hospitalRepository.findById(approvedHospitalId).ifPresent(h -> h.setApprovalStatus(ApprovalStatus.APPROVED));
        }

        seedHospital("seed.hospital.pending@example.com", "Lakeside Clinic",
                "Lakeside Road, Bengaluru", "9820000002", "12.9500", "77.6200", "LIC-SEED-2");

        log.info("Dev seed data ready (all passwords: SeedPass123!)");
    }

    private void seedDonor(String email, String fullName, String phone, String bloodGroupCode,
                            String latitude, String longitude, String lastDonationIso) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        var profile = donorService.register(new DonorRegisterRequest(
                email, "SeedPass123!", fullName, phone,
                com.lifelink.common.BloodGroup.fromCode(bloodGroupCode),
                new BigDecimal(latitude), new BigDecimal(longitude)));

        if (lastDonationIso != null) {
            donorService.updateProfile(profile.id(), new com.lifelink.donor.dto.DonorUpdateRequest(
                    fullName, phone, com.lifelink.common.BloodGroup.fromCode(bloodGroupCode),
                    new BigDecimal(latitude), new BigDecimal(longitude),
                    java.time.LocalDate.parse(lastDonationIso)));
        }
    }

    private Long seedHospital(String email, String name, String address, String phone,
                               String latitude, String longitude, String licenseNo) {
        if (userRepository.existsByEmail(email)) {
            return null;
        }
        var profile = hospitalService.register(new HospitalRegisterRequest(
                email, "SeedPass123!", name, address, phone,
                new BigDecimal(latitude), new BigDecimal(longitude), licenseNo));
        return profile.id();
    }
}
