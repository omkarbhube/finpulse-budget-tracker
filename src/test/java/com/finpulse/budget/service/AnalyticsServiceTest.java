package com.finpulse.budget.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.finpulse.budget.dto.DashboardResponse;
import com.finpulse.budget.dto.KpiSummary;
import com.finpulse.budget.dto.SubscriptionLeak;
import com.finpulse.budget.dto.UpcomingRenewal;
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
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    private static final String MONTH = "2026-12";
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    /** 2026-12-13 10:00 IST -> day 13 of a 31 day month. */
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-12-13T04:30:00Z"), ZONE);

    @Mock
    private MonthlyBudgetRepository monthlyBudgetRepository;
    @Mock
    private CategoryLimitRepository categoryLimitRepository;
    @Mock
    private ExpenseRepository expenseRepository;
    @Mock
    private SubscriptionRepository subscriptionRepository;

    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        analyticsService = new AnalyticsService(monthlyBudgetRepository, categoryLimitRepository,
                expenseRepository, subscriptionRepository, FIXED_CLOCK);
    }

    // ------------------------------------------------------------------ pure helpers

    @Nested
    @DisplayName("velocity status thresholds")
    class VelocityStatus {

        @Test
        @DisplayName("100% or more is OVERSPENT")
        void overspent() {
            assertEquals(AnalyticsService.VELOCITY_OVERSPENT, AnalyticsService.velocityStatus(100.0, 40.0));
            assertEquals(AnalyticsService.VELOCITY_OVERSPENT, AnalyticsService.velocityStatus(135.0, 40.0));
        }

        @Test
        @DisplayName("more than elapsed + 15 points is HIGH_VELOCITY")
        void highVelocity() {
            assertEquals(AnalyticsService.VELOCITY_HIGH, AnalyticsService.velocityStatus(60.0, 42.0));
            assertEquals(AnalyticsService.VELOCITY_HIGH, AnalyticsService.velocityStatus(57.5, 42.0));
        }

        @Test
        @DisplayName("exactly elapsed + 15 is still ON_TRACK (boundary is exclusive)")
        void onTrackBoundary() {
            assertEquals(AnalyticsService.VELOCITY_ON_TRACK, AnalyticsService.velocityStatus(57.0, 42.0));
            assertEquals(AnalyticsService.VELOCITY_ON_TRACK, AnalyticsService.velocityStatus(40.0, 42.0));
        }
    }

    @Nested
    @DisplayName("grades and month math")
    class GradesAndMonths {

        @Test
        @DisplayName("score boundaries map to the right grade")
        void grades() {
            assertEquals("EXCELLENT", AnalyticsService.gradeFor(100));
            assertEquals("EXCELLENT", AnalyticsService.gradeFor(80));
            assertEquals("HEALTHY", AnalyticsService.gradeFor(79));
            assertEquals("HEALTHY", AnalyticsService.gradeFor(60));
            assertEquals("AT_RISK", AnalyticsService.gradeFor(59));
            assertEquals("AT_RISK", AnalyticsService.gradeFor(40));
            assertEquals("CRITICAL", AnalyticsService.gradeFor(39));
            assertEquals("CRITICAL", AnalyticsService.gradeFor(0));
        }

        @Test
        @DisplayName("current month uses inclusive remaining days, past/future use whole month")
        void daysDivisor() {
            YearMonth current = YearMonth.of(2026, 12);
            assertEquals(19, AnalyticsService.daysDivisor(current, current, 13, 31));
            assertEquals(31, AnalyticsService.daysDivisor(YearMonth.of(2026, 11), current, 13, 31));
            assertEquals(31, AnalyticsService.daysDivisor(YearMonth.of(2027, 1), current, 13, 31));
        }

        @Test
        @DisplayName("elapsed percent: past=100, future=0, day-1 fallback=50")
        void elapsedPercent() {
            YearMonth current = YearMonth.of(2026, 12);
            assertEquals(100.0, AnalyticsService.monthElapsedPercent(YearMonth.of(2026, 11), current, 13, 31));
            assertEquals(0.0, AnalyticsService.monthElapsedPercent(YearMonth.of(2027, 1), current, 13, 31));
            assertEquals(50.0, AnalyticsService.monthElapsedPercent(current, current, 1, 31));
            assertEquals(13.0 / 31.0 * 100.0, AnalyticsService.monthElapsedPercent(current, current, 13, 31), 0.0001);
        }

        @Test
        @DisplayName("safe daily spend never goes negative and handles a zero divisor")
        void safeDailySpend() {
            assertEquals(1000.0, AnalyticsService.safeDailySpend(19_000.0, 19), 0.0001);
            assertEquals(0.0, AnalyticsService.safeDailySpend(-500.0, 10), 0.0001);
            assertEquals(2_500.0, AnalyticsService.safeDailySpend(2_500.0, 0), 0.0001);
        }
    }

    // ------------------------------------------------------------------ full pipeline

    @Nested
    @DisplayName("dashboard pipeline")
    class DashboardPipeline {

        private List<Expense> expenses;
        private List<Subscription> subscriptions;

        @BeforeEach
        void arrange() {
            expenses = List.of(
                    expense("House Rent", 18_000.0, ExpenseCategory.RENT, 1),
                    expense("Groceries", 2_200.0, ExpenseCategory.FOOD, 3),
                    expense("Dinner", 1_400.0, ExpenseCategory.FOOD, 5),
                    expense("Swiggy", 1_800.0, ExpenseCategory.FOOD, 8),
                    expense("Chai & snacks", 1_000.0, ExpenseCategory.FOOD, 11)
            );
            subscriptions = List.of(
                    subscription("Netflix", SubscriptionCategory.STREAMING, 649.0, BillingCycle.MONTHLY, 3),
                    subscription("Prime Video", SubscriptionCategory.STREAMING, 299.0, BillingCycle.MONTHLY, 12),
                    subscription("Google One", SubscriptionCategory.CLOUD, 130.0, BillingCycle.MONTHLY, 6)
            );

            when(monthlyBudgetRepository.findByMonthYear(MONTH))
                    .thenReturn(Optional.of(new MonthlyBudget(MONTH, 65_000.0, 20.0)));
            when(categoryLimitRepository.findByMonthYear(MONTH)).thenReturn(List.of(
                    new CategoryLimit(MONTH, ExpenseCategory.FOOD, 10_000.0),
                    new CategoryLimit(MONTH, ExpenseCategory.RENT, 18_000.0)
            ));
            when(expenseRepository.findByExpenseDateBetweenOrderByExpenseDateDesc(any(), any()))
                    .thenReturn(expenses);
            when(subscriptionRepository.findByActiveTrue()).thenReturn(subscriptions);
        }

        @Test
        @DisplayName("computes KPIs, safe daily spend and a bounded health score")
        void computesKpisAndScore() {
            DashboardResponse dashboard = analyticsService.getDashboard(MONTH);
            KpiSummary kpis = dashboard.kpis();

            double subscriptionMonthly = 649.0 + 299.0 + 130.0;
            double expenseOnly = 18_000.0 + 2_200.0 + 1_400.0 + 1_800.0 + 1_000.0;
            double totalExpenses = expenseOnly + subscriptionMonthly;

            assertEquals(65_000.0, kpis.totalIncome(), 0.001);
            assertEquals(expenseOnly, kpis.expenseOnly(), 0.001);
            assertEquals(subscriptionMonthly, kpis.subscriptionMonthly(), 0.001);
            assertEquals(totalExpenses, kpis.totalExpenses(), 0.001);
            assertEquals(65_000.0 - totalExpenses, kpis.remainingBudget(), 0.001);
            assertEquals(19, kpis.daysRemainingInMonth());

            double expectedSafeDaily = (65_000.0 - totalExpenses) / 19.0;
            assertEquals(expectedSafeDaily, kpis.safeDailySpend(), 0.01);

            // FOOD @64% is HIGH_VELOCITY (5), RENT @100% is OVERSPENT (10), one leak (10) -> 25 off.
            assertEquals(75, dashboard.healthScore());
            assertEquals("HEALTHY", dashboard.healthGrade());
            assertTrue(dashboard.scoreBreakdown().totalDeduction() > 0.0);
        }

        @Test
        @DisplayName("flags duplicate streaming subscriptions as a leak")
        void detectsDuplicateStreamingLeak() {
            DashboardResponse dashboard = analyticsService.getDashboard(MONTH);

            SubscriptionLeak duplicate = dashboard.subscriptionLeaks().stream()
                    .filter(leak -> "DUPLICATE_CATEGORY".equals(leak.type()))
                    .findFirst()
                    .orElseThrow();
            assertEquals("STREAMING", duplicate.category());
            assertEquals(948.0, duplicate.monthlyImpact(), 0.001);
            assertTrue(duplicate.subscriptions().containsAll(List.of("Netflix", "Prime Video")));
            assertEquals(1, dashboard.scoreBreakdown().leakCount());
        }

        @Test
        @DisplayName("lists renewals due within the next seven days")
        void detectsUpcomingRenewals() {
            DashboardResponse dashboard = analyticsService.getDashboard(MONTH);

            List<UpcomingRenewal> renewals = dashboard.upcomingRenewals();
            assertEquals(2, renewals.size());
            assertEquals("Netflix", renewals.get(0).name());
            assertEquals(3, renewals.get(0).daysUntil());
            assertEquals("Google One", renewals.get(1).name());
            assertEquals(6, renewals.get(1).daysUntil());
        }

        @Test
        @DisplayName("health score is always clamped between 0 and 100")
        void scoreStaysBounded() {
            DashboardResponse dashboard = analyticsService.getDashboard(MONTH);
            assertTrue(dashboard.healthScore() >= 0 && dashboard.healthScore() <= 100);
            assertEquals(AnalyticsService.gradeFor(dashboard.healthScore()), dashboard.healthGrade());
            assertFalse(dashboard.categoryAnalytics().isEmpty());
        }
    }

    // ------------------------------------------------------------------ fixtures

    private static Expense expense(String title, double amount, ExpenseCategory category, int day) {
        return new Expense(title, amount, category, LocalDate.of(2026, 12, day), null);
    }

    private static Subscription subscription(String name, SubscriptionCategory category, double amount,
                                             BillingCycle cycle, int renewalInDays) {
        return new Subscription(name, category, amount, cycle, LocalDate.of(2026, 12, 13).plusDays(renewalInDays), true);
    }
}
