package com.lifelink.matching;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class DistanceServiceTest {

    private final DistanceService service = new DistanceService();

    @Test
    void samePointIsZeroDistance() {
        BigDecimal lat = new BigDecimal("12.9716");
        BigDecimal lng = new BigDecimal("77.5946");

        assertThat(service.distanceKm(lat, lng, lat, lng)).isZero();
    }

    @Test
    void oneDegreeOfLatitudeAtTheEquatorIsAbout111Km() {
        // A well-known reference value for the Haversine formula: at the equator,
        // one degree of latitude is R * (pi/180) km with R = 6371 km.
        double distance = service.distanceKm(
                BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ONE, BigDecimal.ZERO);

        assertThat(distance).isCloseTo(111.19, org.assertj.core.data.Offset.offset(0.5));
    }

    @Test
    void distanceIsSymmetric() {
        BigDecimal lat1 = new BigDecimal("12.9716");
        BigDecimal lng1 = new BigDecimal("77.5946");
        BigDecimal lat2 = new BigDecimal("13.0827");
        BigDecimal lng2 = new BigDecimal("80.2707");

        double forward = service.distanceKm(lat1, lng1, lat2, lng2);
        double backward = service.distanceKm(lat2, lng2, lat1, lng1);

        assertThat(forward).isCloseTo(backward, org.assertj.core.data.Offset.offset(0.0001));
        // Bengaluru to Chennai is roughly 290km as the crow flies.
        assertThat(forward).isBetween(280.0, 300.0);
    }
}
