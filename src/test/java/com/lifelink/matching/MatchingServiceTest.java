package com.lifelink.matching;

import com.lifelink.common.BloodGroup;
import com.lifelink.donor.Donor;
import com.lifelink.donor.DonorRepository;
import com.lifelink.hospital.Hospital;
import com.lifelink.request.BloodRequest;
import com.lifelink.user.Role;
import com.lifelink.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit test: only DonorRepository is mocked (the real I/O boundary).
 * CompatibilityService and DistanceService are real - they're pure, fast,
 * and this is exactly where we want their combined behavior checked.
 */
@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    private static final int COOLDOWN_DAYS = 120;

    @Mock
    private DonorRepository donorRepository;

    private MatchingService matchingService;
    private Hospital hospital;

    @BeforeEach
    void setUp() {
        matchingService = new MatchingService(
                donorRepository, new CompatibilityService(), new DistanceService(), COOLDOWN_DAYS);

        User hospitalUser = new User("hospital@example.com", "hash", Role.HOSPITAL);
        hospital = new Hospital(hospitalUser, "Test Hospital", "Addr", "000",
                BigDecimal.ZERO, BigDecimal.ZERO, "LIC-1");
    }

    private Donor donorAt(BigDecimal lat, BigDecimal lng, LocalDate lastDonationDate) {
        User user = new User("donor@example.com", "hash", Role.DONOR);
        Donor donor = new Donor(user, "Donor", "111", BloodGroup.O_POSITIVE, lat, lng);
        donor.setLastDonationDate(lastDonationDate);
        return donor;
    }

    private BloodRequest requestWithRadius(double radiusKm) {
        return new BloodRequest(hospital, BloodGroup.O_POSITIVE, 1,
                BigDecimal.valueOf(radiusKm), null, Instant.now().plusSeconds(3600));
    }

    @Test
    void donorWithinRadiusAndNoCooldownIsMatched() {
        Donor nearDonor = donorAt(new BigDecimal("0.05"), BigDecimal.ZERO, null);
        when(donorRepository.findByAvailableTrueAndBloodGroupIn(any())).thenReturn(List.of(nearDonor));

        List<Donor> matches = matchingService.findMatchingDonors(requestWithRadius(10));

        assertThat(matches).containsExactly(nearDonor);
    }

    @Test
    void donorOutsideRadiusIsExcluded() {
        // 1 degree of latitude is roughly 111km - well outside a 10km radius.
        Donor farDonor = donorAt(BigDecimal.ONE, BigDecimal.ZERO, null);
        when(donorRepository.findByAvailableTrueAndBloodGroupIn(any())).thenReturn(List.of(farDonor));

        List<Donor> matches = matchingService.findMatchingDonors(requestWithRadius(10));

        assertThat(matches).isEmpty();
    }

    @Test
    void donorInCooldownIsExcluded() {
        Donor recentDonor = donorAt(new BigDecimal("0.05"), BigDecimal.ZERO, LocalDate.now().minusDays(30));
        when(donorRepository.findByAvailableTrueAndBloodGroupIn(any())).thenReturn(List.of(recentDonor));

        List<Donor> matches = matchingService.findMatchingDonors(requestWithRadius(10));

        assertThat(matches).isEmpty();
    }

    @Test
    void donorExactlyAtCooldownBoundaryIsEligible() {
        // "donated in the last 120 days" excludes - a donation exactly 120 days ago
        // should already be eligible again (the cutoff is the boundary, not past it).
        Donor boundaryDonor = donorAt(new BigDecimal("0.05"), BigDecimal.ZERO,
                LocalDate.now().minusDays(COOLDOWN_DAYS));
        when(donorRepository.findByAvailableTrueAndBloodGroupIn(any())).thenReturn(List.of(boundaryDonor));

        List<Donor> matches = matchingService.findMatchingDonors(requestWithRadius(10));

        assertThat(matches).containsExactly(boundaryDonor);
    }

    @Test
    void donorWhoNeverDonatedIsNotExcludedByCooldown() {
        Donor neverDonated = donorAt(new BigDecimal("0.05"), BigDecimal.ZERO, null);
        when(donorRepository.findByAvailableTrueAndBloodGroupIn(any())).thenReturn(List.of(neverDonated));

        List<Donor> matches = matchingService.findMatchingDonors(requestWithRadius(10));

        assertThat(matches).containsExactly(neverDonated);
    }

    @Test
    void queriesRepositoryWithTheRequestsCompatibleDonorGroups() {
        BloodRequest abPositiveRequest = new BloodRequest(hospital, BloodGroup.AB_POSITIVE, 1,
                BigDecimal.TEN, null, Instant.now().plusSeconds(3600));
        when(donorRepository.findByAvailableTrueAndBloodGroupIn(any())).thenReturn(List.of());

        matchingService.findMatchingDonors(abPositiveRequest);

        // AB+ accepts every group - exactly BloodGroup.values() should have been queried for.
        org.mockito.Mockito.verify(donorRepository)
                .findByAvailableTrueAndBloodGroupIn(eq(java.util.EnumSet.allOf(BloodGroup.class)));
    }
}
