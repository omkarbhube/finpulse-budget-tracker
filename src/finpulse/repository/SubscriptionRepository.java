package finpulse.repository;

import finpulse.model.Subscription;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    List<Subscription> findByActiveTrue();

    List<Subscription> findAllByOrderByActiveDescNextRenewalDateAsc();
}
