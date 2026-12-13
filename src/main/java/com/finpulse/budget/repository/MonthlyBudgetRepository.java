package com.finpulse.budget.repository;

import com.finpulse.budget.model.MonthlyBudget;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MonthlyBudgetRepository extends JpaRepository<MonthlyBudget, Long> {

    Optional<MonthlyBudget> findByMonthYear(String monthYear);
}
