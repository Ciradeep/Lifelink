package com.lifelink.response;

import com.lifelink.donor.Donor;
import com.lifelink.request.BloodRequest;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "responses", uniqueConstraints = {
        @UniqueConstraint(name = "uq_responses_request_donor", columnNames = {"request_id", "donor_id"})
})
public class DonorResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private BloodRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private Donor donor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ResponseDecision decision;

    @Column(name = "responded_at", nullable = false)
    private Instant respondedAt;

    protected DonorResponse() {
        // JPA
    }

    public DonorResponse(BloodRequest request, Donor donor, ResponseDecision decision) {
        this.request = request;
        this.donor = donor;
        this.decision = decision;
        this.respondedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public BloodRequest getRequest() {
        return request;
    }

    public Donor getDonor() {
        return donor;
    }

    public ResponseDecision getDecision() {
        return decision;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }
}
