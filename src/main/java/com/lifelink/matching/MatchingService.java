package com.lifelink.matching;

import com.lifelink.donor.Donor;
import com.lifelink.donor.DonorRepository;
import com.lifelink.request.BloodRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Finds donors eligible to be alerted for a request: compatible blood group,
 * available, not in cooldown, and within the request's radius.
 */
@Service
public class MatchingService {

    private final DonorRepository donorRepository;
    private final CompatibilityService compatibilityService;
    private final DistanceService distanceService;
    private final int cooldownDays;

    public MatchingService(
            DonorRepository donorRepository,
            CompatibilityService compatibilityService,
            DistanceService distanceService,
            @Value("${app.matching.cooldown-days}") int cooldownDays
    ) {
        this.donorRepository = donorRepository;
        this.compatibilityService = compatibilityService;
        this.distanceService = distanceService;
        this.cooldownDays = cooldownDays;
    }

    public List<Donor> findMatchingDonors(BloodRequest request) {
        var compatibleGroups = compatibilityService.compatibleDonorGroups(request.getBloodGroup());
        List<Donor> candidates = donorRepository.findByAvailableTrueAndBloodGroupIn(compatibleGroups);
        LocalDate cooldownCutoff = LocalDate.now().minusDays(cooldownDays);
        double radiusKm = request.getRadiusKm().doubleValue();

        return candidates.stream()
                .filter(donor -> donor.getLastDonationDate() == null
                        || !donor.getLastDonationDate().isAfter(cooldownCutoff))
                .filter(donor -> distanceService.distanceKm(
                        request.getHospital().getLatitude(), request.getHospital().getLongitude(),
                        donor.getLatitude(), donor.getLongitude()) <= radiusKm)
                .toList();
    }
}
