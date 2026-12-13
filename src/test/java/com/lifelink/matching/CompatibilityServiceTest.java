package com.lifelink.matching;

import com.lifelink.common.BloodGroup;
import org.junit.jupiter.api.Test;

import static com.lifelink.common.BloodGroup.A_NEGATIVE;
import static com.lifelink.common.BloodGroup.A_POSITIVE;
import static com.lifelink.common.BloodGroup.AB_NEGATIVE;
import static com.lifelink.common.BloodGroup.AB_POSITIVE;
import static com.lifelink.common.BloodGroup.B_NEGATIVE;
import static com.lifelink.common.BloodGroup.B_POSITIVE;
import static com.lifelink.common.BloodGroup.O_NEGATIVE;
import static com.lifelink.common.BloodGroup.O_POSITIVE;
import static org.assertj.core.api.Assertions.assertThat;

/** Asserts the exact compatibility table from the spec, recipient by recipient. */
class CompatibilityServiceTest {

    private final CompatibilityService service = new CompatibilityService();

    @Test
    void oNegativeOnlyAcceptsFromItself() {
        assertThat(service.compatibleDonorGroups(O_NEGATIVE)).containsExactly(O_NEGATIVE);
    }

    @Test
    void oPositiveAcceptsFromOGroups() {
        assertThat(service.compatibleDonorGroups(O_POSITIVE)).containsExactlyInAnyOrder(O_NEGATIVE, O_POSITIVE);
    }

    @Test
    void aNegativeAcceptsFromONegativeAndANegative() {
        assertThat(service.compatibleDonorGroups(A_NEGATIVE)).containsExactlyInAnyOrder(O_NEGATIVE, A_NEGATIVE);
    }

    @Test
    void aPositiveAcceptsFromOAndAGroups() {
        assertThat(service.compatibleDonorGroups(A_POSITIVE))
                .containsExactlyInAnyOrder(O_NEGATIVE, O_POSITIVE, A_NEGATIVE, A_POSITIVE);
    }

    @Test
    void bNegativeAcceptsFromONegativeAndBNegative() {
        assertThat(service.compatibleDonorGroups(B_NEGATIVE)).containsExactlyInAnyOrder(O_NEGATIVE, B_NEGATIVE);
    }

    @Test
    void bPositiveAcceptsFromOAndBGroups() {
        assertThat(service.compatibleDonorGroups(B_POSITIVE))
                .containsExactlyInAnyOrder(O_NEGATIVE, O_POSITIVE, B_NEGATIVE, B_POSITIVE);
    }

    @Test
    void abNegativeAcceptsFromNegativeGroupsAndItself() {
        assertThat(service.compatibleDonorGroups(AB_NEGATIVE))
                .containsExactlyInAnyOrder(O_NEGATIVE, A_NEGATIVE, B_NEGATIVE, AB_NEGATIVE);
    }

    @Test
    void abPositiveAcceptsFromEveryGroup() {
        assertThat(service.compatibleDonorGroups(AB_POSITIVE)).containsExactlyInAnyOrder(BloodGroup.values());
    }

    @Test
    void isCompatibleMatchesCompatibleDonorGroups() {
        assertThat(service.isCompatible(O_NEGATIVE, AB_POSITIVE)).isTrue();
        assertThat(service.isCompatible(AB_POSITIVE, O_NEGATIVE)).isFalse();
        assertThat(service.isCompatible(A_POSITIVE, A_NEGATIVE)).isFalse();
        assertThat(service.isCompatible(A_NEGATIVE, A_POSITIVE)).isTrue();
    }
}
