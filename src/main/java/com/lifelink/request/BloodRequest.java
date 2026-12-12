package com.lifelink.request;

import com.lifelink.common.BloodGroup;
import com.lifelink.hospital.Hospital;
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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "requests")
public class BloodRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hospital_id", nullable = false)
    private Hospital hospital;

    @Column(name = "blood_group", nullable = false, length = 3)
    private BloodGroup bloodGroup;

    @Column(name = "units_needed", nullable = false)
    private int unitsNeeded;

    @Column(name = "radius_km", nullable = false, precision = 5, scale = 2)
    private BigDecimal radiusKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status = RequestStatus.OPEN;

    @Column(length = 500)
    private String notes;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BloodRequest() {
        // JPA
    }

    public BloodRequest(Hospital hospital, BloodGroup bloodGroup, int unitsNeeded,
                         BigDecimal radiusKm, String notes, Instant expiresAt) {
        this.hospital = hospital;
        this.bloodGroup = bloodGroup;
        this.unitsNeeded = unitsNeeded;
        this.radiusKm = radiusKm;
        this.notes = notes;
        this.expiresAt = expiresAt;
        this.status = RequestStatus.OPEN;
    }

    public Long getId() {
        return id;
    }

    public Hospital getHospital() {
        return hospital;
    }

    public BloodGroup getBloodGroup() {
        return bloodGroup;
    }

    public int getUnitsNeeded() {
        return unitsNeeded;
    }

    public BigDecimal getRadiusKm() {
        return radiusKm;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
