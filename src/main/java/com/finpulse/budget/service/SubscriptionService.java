package com.finpulse.budget.service;

import com.finpulse.budget.dto.SubscriptionRequest;
import com.finpulse.budget.dto.SubscriptionResponse;
import com.finpulse.budget.exception.ResourceNotFoundException;
import com.finpulse.budget.model.BillingCycle;
import com.finpulse.budget.model.Subscription;
import com.finpulse.budget.model.SubscriptionCategory;
import com.finpulse.budget.repository.SubscriptionRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD and lifecycle operations for recurring subscriptions.
 */
@Service
public class SubscriptionService {

    private static final int DUE_SOON_WINDOW_DAYS = 7;

    private final SubscriptionRepository subscriptionRepository;
    private final Clock clock;

    public SubscriptionService(SubscriptionRepository subscriptionRepository, Clock clock) {
        this.subscriptionRepository = subscriptionRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<SubscriptionResponse> listSubscriptions() {
        LocalDate today = LocalDate.now(clock);
        return subscriptionRepository.findAllByOrderByActiveDescNextRenewalDateAsc()
                .stream()
                .map(subscription -> toResponse(subscription, today))
                .toList();
    }

    @Transactional
    public SubscriptionResponse createSubscription(SubscriptionRequest request) {
        Subscription subscription = new Subscription(
                request.name().trim(),
                SubscriptionCategory.from(request.category()),
                request.amount(),
                BillingCycle.from(request.billingCycle()),
                Months.parseDate(request.nextRenewalDate(), "nextRenewalDate"),
                request.active() == null || request.active()
        );
        return toResponse(subscriptionRepository.save(subscription), LocalDate.now(clock));
    }

    @Transactional
    public SubscriptionResponse toggleSubscription(Long id) {
        Subscription subscription = subscriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription " + id + " was not found"));
        subscription.setActive(!subscription.isActive());
        return toResponse(subscriptionRepository.save(subscription), LocalDate.now(clock));
    }

    @Transactional
    public void deleteSubscription(Long id) {
        if (!subscriptionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Subscription " + id + " was not found");
        }
        subscriptionRepository.deleteById(id);
    }

    static SubscriptionResponse toResponse(Subscription subscription, LocalDate today) {
        long daysUntil = subscription.getNextRenewalDate() == null
                ? Long.MAX_VALUE
                : ChronoUnit.DAYS.between(today, subscription.getNextRenewalDate());
        boolean dueSoon = subscription.isActive() && daysUntil >= 0 && daysUntil <= DUE_SOON_WINDOW_DAYS;
        return new SubscriptionResponse(
                subscription.getId(),
                subscription.getName(),
                subscription.getCategory().name(),
                subscription.getAmount(),
                subscription.getBillingCycle().name(),
                subscription.getNextRenewalDate() == null ? null : subscription.getNextRenewalDate().toString(),
                subscription.isActive(),
                dueSoon,
                daysUntil == Long.MAX_VALUE ? -1 : daysUntil,
                round2(subscription.monthlyCost())
        );
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
