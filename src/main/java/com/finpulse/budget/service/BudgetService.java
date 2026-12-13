package com.finpulse.budget.service;

import com.finpulse.budget.dto.BudgetResponse;
import com.finpulse.budget.dto.BudgetUpdateRequest;
import com.finpulse.budget.dto.CategoryLimitRequest;
import com.finpulse.budget.dto.CategoryLimitResponse;
import com.finpulse.budget.model.CategoryLimit;
import com.finpulse.budget.model.ExpenseCategory;
import com.finpulse.budget.model.MonthlyBudget;
import com.finpulse.budget.repository.CategoryLimitRepository;
import com.finpulse.budget.repository.MonthlyBudgetRepository;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read and upsert operations for a month's overall budget and its category allocations.
 */
@Service
public class BudgetService {

    private static final double DEFAULT_SAVINGS_TARGET = 20.0;

    private final MonthlyBudgetRepository monthlyBudgetRepository;
    private final CategoryLimitRepository categoryLimitRepository;

    public BudgetService(MonthlyBudgetRepository monthlyBudgetRepository,
                         CategoryLimitRepository categoryLimitRepository) {
        this.monthlyBudgetRepository = monthlyBudgetRepository;
        this.categoryLimitRepository = categoryLimitRepository;
    }

    @Transactional(readOnly = true)
    public BudgetResponse getBudget(String month) {
        YearMonth ym = Months.parseMonth(month);
        String key = ym.toString();
        MonthlyBudget budget = monthlyBudgetRepository.findByMonthYear(key).orElse(null);
        double income = budget == null || budget.getMonthlyIncome() == null ? 0.0 : budget.getMonthlyIncome();
        double target = budget == null || budget.getSavingsTargetPercent() == null
                ? DEFAULT_SAVINGS_TARGET
                : budget.getSavingsTargetPercent();
        return toResponse(key, income, target, categoryLimitRepository.findByMonthYear(key));
    }

    @Transactional
    public BudgetResponse updateBudget(BudgetUpdateRequest request) {
        YearMonth ym = Months.parseMonth(request.monthYear());
        String key = ym.toString();

        MonthlyBudget budget = monthlyBudgetRepository.findByMonthYear(key)
                .orElseGet(() -> new MonthlyBudget(key, 0.0, DEFAULT_SAVINGS_TARGET));
        budget.setMonthlyIncome(request.monthlyIncome());
        budget.setSavingsTargetPercent(request.savingsTargetPercent());
        monthlyBudgetRepository.save(budget);

        if (request.categoryLimits() != null) {
            for (CategoryLimitRequest limitRequest : request.categoryLimits()) {
                ExpenseCategory category = ExpenseCategory.from(limitRequest.category());
                CategoryLimit limit = categoryLimitRepository.findByMonthYearAndCategory(key, category)
                        .orElseGet(() -> new CategoryLimit(key, category, 0.0));
                limit.setAllocatedAmount(limitRequest.allocatedAmount());
                categoryLimitRepository.save(limit);
            }
        }
        return getBudget(key);
    }

    private static BudgetResponse toResponse(String monthYear, double income, double target,
                                             List<CategoryLimit> limits) {
        List<CategoryLimitResponse> responses = limits.stream()
                .sorted(Comparator.comparing(CategoryLimit::getCategory))
                .map(limit -> new CategoryLimitResponse(limit.getCategory().name(),
                        limit.getAllocatedAmount() == null ? 0.0 : limit.getAllocatedAmount()))
                .toList();
        double totalAllocated = responses.stream().mapToDouble(CategoryLimitResponse::allocatedAmount).sum();
        return new BudgetResponse(monthYear, income, target, Math.round(totalAllocated * 100.0) / 100.0, responses);
    }
}
