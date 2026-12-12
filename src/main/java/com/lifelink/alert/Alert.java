package com.lifelink.alert;

import com.lifelink.donor.Donor;
import com.lifelink.request.BloodRequest;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "alerts", uniqueConstraints = {
        @UniqueConstraint(name = "uq_alerts_request_donor", columnNames = {"request_id", "donor_id"})
})
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private BloodRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private Donor donor;

    @Column(name = "delivered_live", nullable = false)
    private boolean deliveredLive = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Alert() {
        // JPA
    }

    public Alert(BloodRequest request, Donor donor) {
        this.request = request;
        this.donor = donor;
        this.deliveredLive = false;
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

    public boolean isDeliveredLive() {
        return deliveredLive;
    }

    public void setDeliveredLive(boolean deliveredLive) {
        this.deliveredLive = deliveredLive;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
