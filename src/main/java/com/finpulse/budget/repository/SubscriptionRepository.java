package com.finpulse.budget.repository;

import com.finpulse.budget.model.Subscription;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    List<Subscription> findByActiveTrue();

    List<Subscription> findAllByOrderByActiveDescNextRenewalDateAsc();
}
