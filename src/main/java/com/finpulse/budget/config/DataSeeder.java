package com.finpulse.budget.config;

import com.finpulse.budget.model.BillingCycle;
import com.finpulse.budget.model.CategoryLimit;
import com.finpulse.budget.model.Expense;
import com.finpulse.budget.model.ExpenseCategory;
import com.finpulse.budget.model.MonthlyBudget;
import com.finpulse.budget.model.Subscription;
import com.finpulse.budget.model.SubscriptionCategory;
import com.finpulse.budget.repository.CategoryLimitRepository;
import com.finpulse.budget.repository.ExpenseRepository;
import com.finpulse.budget.repository.MonthlyBudgetRepository;
import com.finpulse.budget.repository.SubscriptionRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds realistic Indian young-professional data for the current month so the dashboard is
 * immediately meaningful: a FOOD category that trips HIGH_VELOCITY, a fully-used RENT
 * category, and duplicate STREAMING subscriptions that trigger the leak detector.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final MonthlyBudgetRepository monthlyBudgetRepository;
    private final CategoryLimitRepository categoryLimitRepository;
    private final ExpenseRepository expenseRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final Clock clock;

    public DataSeeder(MonthlyBudgetRepository monthlyBudgetRepository,
                      CategoryLimitRepository categoryLimitRepository,
                      ExpenseRepository expenseRepository,
                      SubscriptionRepository subscriptionRepository,
                      Clock clock) {
        this.monthlyBudgetRepository = monthlyBudgetRepository;
        this.categoryLimitRepository = categoryLimitRepository;
        this.expenseRepository = expenseRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        if (monthlyBudgetRepository.count() > 0 || expenseRepository.count() > 0) {
            log.info("Seed data already present - skipping seeding.");
            return;
        }

        LocalDate today = LocalDate.now(clock);
        YearMonth month = YearMonth.from(today);
        String monthKey = month.toString();

        monthlyBudgetRepository.save(new MonthlyBudget(monthKey, 65_000.0, 20.0));

        categoryLimitRepository.saveAll(List.of(
                new CategoryLimit(monthKey, ExpenseCategory.FOOD, 10_000.0),
                new CategoryLimit(monthKey, ExpenseCategory.RENT, 18_000.0),
                new CategoryLimit(monthKey, ExpenseCategory.TRAVEL, 8_000.0),
                new CategoryLimit(monthKey, ExpenseCategory.SHOPPING, 8_000.0),
                new CategoryLimit(monthKey, ExpenseCategory.ENTERTAINMENT, 5_000.0),
                new CategoryLimit(monthKey, ExpenseCategory.UTILITIES, 5_000.0),
                new CategoryLimit(monthKey, ExpenseCategory.HEALTH, 2_000.0)
        ));

        expenseRepository.saveAll(List.of(
                expense(month, 1, "House Rent - Koramangala", 18_000.0, ExpenseCategory.RENT, "Monthly rent"),
                expense(month, 2, "Metro Card Recharge", 1_500.0, ExpenseCategory.TRAVEL, "Namma Metro top-up"),
                expense(month, 3, "BigBasket Groceries", 2_200.0, ExpenseCategory.FOOD, "Weekly grocery run"),
                expense(month, 4, "Electricity Bill - BESCOM", 1_400.0, ExpenseCategory.UTILITIES, null),
                expense(month, 5, "Dinner at Social", 1_400.0, ExpenseCategory.FOOD, "Friends catch-up"),
                expense(month, 6, "Bluetooth Headphones", 2_999.0, ExpenseCategory.SHOPPING, "boAt Airdopes"),
                expense(month, 7, "Broadband Bill - ACT Fibernet", 1_000.0, ExpenseCategory.UTILITIES, null),
                expense(month, 8, "Swiggy Weekly Orders", 1_800.0, ExpenseCategory.FOOD, "4 deliveries"),
                expense(month, 9, "Cab to Airport", 1_100.0, ExpenseCategory.TRAVEL, "Ola ride"),
                expense(month, 10, "PVR Movie Night", 1_900.0, ExpenseCategory.ENTERTAINMENT, "2 tickets + snacks"),
                expense(month, 11, "Chai, Snacks & Cafes", 1_000.0, ExpenseCategory.FOOD, "Weekend outings"),
                expense(month, 12, "Pharmacy - Apollo", 600.0, ExpenseCategory.HEALTH, "Cold & fever meds")
        ));

        subscriptionRepository.saveAll(List.of(
                new Subscription("Netflix", SubscriptionCategory.STREAMING, 649.0, BillingCycle.MONTHLY,
                        today.plusDays(3), true),
                new Subscription("Prime Video", SubscriptionCategory.STREAMING, 299.0, BillingCycle.MONTHLY,
                        today.plusDays(12), true),
                new Subscription("Spotify Premium", SubscriptionCategory.MUSIC, 119.0, BillingCycle.MONTHLY,
                        today.plusDays(20), true),
                new Subscription("Google One 100GB", SubscriptionCategory.CLOUD, 130.0, BillingCycle.MONTHLY,
                        today.plusDays(6), true),
                new Subscription("Cult.fit Elite", SubscriptionCategory.FITNESS, 1_499.0, BillingCycle.MONTHLY,
                        today.plusDays(9), true)
        ));

        log.info("Seeded FinPulse demo data for {} (income Rs. 65,000, {} expenses, 5 subscriptions).",
                monthKey, expenseRepository.count());
    }

    private Expense expense(YearMonth month, int day, String title, double amount,
                            ExpenseCategory category, String notes) {
        LocalDate date = month.atDay(Math.min(day, month.lengthOfMonth()));
        return new Expense(title, amount, category, date, notes);
    }
}
