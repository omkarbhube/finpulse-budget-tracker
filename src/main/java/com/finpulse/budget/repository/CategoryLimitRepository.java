package com.finpulse.budget.repository;

import com.finpulse.budget.model.CategoryLimit;
import com.finpulse.budget.model.ExpenseCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryLimitRepository extends JpaRepository<CategoryLimit, Long> {

    List<CategoryLimit> findByMonthYear(String monthYear);

    Optional<CategoryLimit> findByMonthYearAndCategory(String monthYear, ExpenseCategory category);

    void deleteByMonthYear(String monthYear);
}
