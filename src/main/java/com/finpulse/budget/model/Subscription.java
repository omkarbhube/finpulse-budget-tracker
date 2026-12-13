package com.finpulse.budget.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A recurring charge such as an OTT plan or a cloud subscription.
 */
@Entity
@Table(name = "subscription")
@Getter
@Setter
@NoArgsConstructor
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SubscriptionCategory category;

    @Column(nullable = false)
    private Double amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_cycle", nullable = false, length = 16)
    private BillingCycle billingCycle;

    @Column(name = "next_renewal_date")
    private LocalDate nextRenewalDate;

    @Column(nullable = false)
    private boolean active = true;

    public Subscription(String name, SubscriptionCategory category, Double amount,
                        BillingCycle billingCycle, LocalDate nextRenewalDate, boolean active) {
        this.name = name;
        this.category = category;
        this.amount = amount;
        this.billingCycle = billingCycle;
        this.nextRenewalDate = nextRenewalDate;
        this.active = active;
    }

    /**
     * Normalises the charge to a monthly cost (yearly plans are divided by 12).
     */
    public double monthlyCost() {
        if (amount == null) {
            return 0.0;
        }
        return billingCycle == BillingCycle.YEARLY ? amount / 12.0 : amount;
    }
}
