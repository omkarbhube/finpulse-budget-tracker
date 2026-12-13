package com.finpulse.budget.service;

import com.finpulse.budget.dto.CategoryAnalytics;
import com.finpulse.budget.dto.CategorySpend;
import com.finpulse.budget.dto.DashboardResponse;
import com.finpulse.budget.dto.KpiSummary;
import com.finpulse.budget.dto.ScoreBreakdown;
import com.finpulse.budget.dto.SubscriptionLeak;
import com.finpulse.budget.dto.UpcomingRenewal;
import com.finpulse.budget.dto.VelocityAlert;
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
import java.text.NumberFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The three financial analysis engines that power the dashboard:
 * <ol>
 *     <li>Budget Health Score (0-100) with grade + breakdown</li>
 *     <li>Spending velocity / safe daily spend calculator</li>
 *     <li>Subscription leak &amp; renewal detector</li>
 * </ol>
 */
@Service
public class AnalyticsService {

    /** Percentage points a category may run ahead of the elapsed month before it is flagged. */
    private static final double VELOCITY_BUFFER_PERCENT = 15.0;
    /** Subscription load above this share of income is considered a leak. */
    private static final double HIGH_BURDEN_SHARE_PERCENT = 15.0;
    /** Renewals within this many days are surfaced as "due soon". */
    private static final int RENEWAL_WINDOW_DAYS = 7;
    /** Elapsed-month fallback used on day 1 to avoid a near-zero baseline. */
    private static final double DAY_ONE_ELAPSED_PERCENT = 50.0;

    private static final double SAVINGS_MAX_DEDUCTION = 35.0;
    private static final double CATEGORY_MAX_DEDUCTION = 35.0;
    private static final double SUBSCRIPTION_MAX_DEDUCTION = 30.0;

    private static final double OVERSPENT_PENALTY = 10.0;
    private static final double HIGH_VELOCITY_PENALTY = 5.0;
    private static final double LEAK_PENALTY = 10.0;

    private static final NumberFormat AMOUNT_FORMAT = NumberFormat.getIntegerInstance(new Locale("en", "IN"));

    private final MonthlyBudgetRepository monthlyBudgetRepository;
    private final CategoryLimitRepository categoryLimitRepository;
    private final ExpenseRepository expenseRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final Clock clock;

    public AnalyticsService(MonthlyBudgetRepository monthlyBudgetRepository,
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

    /**
     * Builds the complete dashboard payload for the supplied {@code yyyy-MM} month
     * (defaults to the current month when {@code month} is null/blank).
     */
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(String month) {
        YearMonth yearMonth = (month == null || month.isBlank())
                ? YearMonth.now(clock)
                : Months.parseMonth(month);
        String monthKey = yearMonth.toString();
        LocalDate today = LocalDate.now(clock);
        YearMonth currentMonth = YearMonth.from(today);

        MonthlyBudget budget = monthlyBudgetRepository.findByMonthYear(monthKey).orElse(null);
        double income = budget == null || budget.getMonthlyIncome() == null ? 0.0 : budget.getMonthlyIncome();
        double savingsTarget = budget == null || budget.getSavingsTargetPercent() == null
                ? 20.0
                : budget.getSavingsTargetPercent();

        List<CategoryLimit> limits = categoryLimitRepository.findByMonthYear(monthKey);
        List<Expense> expenses = expenseRepository
                .findByExpenseDateBetweenOrderByExpenseDateDesc(yearMonth.atDay(1), yearMonth.atEndOfMonth());
        List<Subscription> activeSubscriptions = subscriptionRepository.findByActiveTrue();

        int daysInMonth = yearMonth.lengthOfMonth();
        int daysRemaining = computeDaysRemaining(yearMonth, currentMonth, today, daysInMonth);

        // ---- 1. Summary & safe daily spend ----------------------------------------------------
        double subscriptionMonthly = activeSubscriptions.stream().mapToDouble(Subscription::monthlyCost).sum();
        double expenseOnly = expenses.stream().mapToDouble(Expense::getAmount).sum();
        double totalExpenses = expenseOnly + subscriptionMonthly;
        double remainingBudget = income - totalExpenses;
        double safeDailySpend = daysRemaining > 0
                ? Math.max(0.0, remainingBudget / daysRemaining)
                : Math.max(0.0, remainingBudget);

        double savingsRatePercent = income > 0 ? (income - totalExpenses) / income * 100.0 : 0.0;
        double expensePercentOfIncome = income > 0 ? totalExpenses / income * 100.0 : 0.0;
        double subscriptionIncomeShare = income > 0 ? subscriptionMonthly / income * 100.0 : 0.0;

        KpiSummary kpis = new KpiSummary(
                round2(income),
                round2(totalExpenses),
                round2(expenseOnly),
                round2(subscriptionMonthly),
                round2(remainingBudget),
                round2(safeDailySpend),
                round2(savingsRatePercent),
                round2(expensePercentOfIncome),
                round2(subscriptionIncomeShare),
                daysInMonth,
                daysRemaining
        );

        // ---- 2. Spending velocity per category ------------------------------------------------
        double elapsedPercent = computeElapsedPercent(yearMonth, currentMonth, today, daysInMonth);
        Map<ExpenseCategory, Double> spentByCategory = expenses.stream()
                .collect(Collectors.groupingBy(Expense::getCategory, Collectors.summingDouble(Expense::getAmount)));

        List<CategoryAnalytics> categoryAnalytics = new ArrayList<>();
        List<VelocityAlert> velocityAlerts = new ArrayList<>();
        int overspentCount = 0;
        int highVelocityCount = 0;

        for (CategoryLimit limit : limits.stream()
                .sorted(Comparator.comparing(CategoryLimit::getCategory))
                .toList()) {
            double allocated = limit.getAllocatedAmount() == null ? 0.0 : limit.getAllocatedAmount();
            double spent = spentByCategory.getOrDefault(limit.getCategory(), 0.0);
            double spentPercent = allocated > 0 ? spent / allocated * 100.0 : (spent > 0 ? 100.0 : 0.0);
            String status = velocityStatus(spentPercent, elapsedPercent);

            if (VELOCITY_OVERSPENT.equals(status)) {
                overspentCount++;
                velocityAlerts.add(new VelocityAlert(limit.getCategory().name(), status,
                        overspentMessage(limit.getCategory(), spentPercent, allocated, spent),
                        round2(spentPercent), round2(elapsedPercent)));
            } else if (VELOCITY_HIGH.equals(status)) {
                highVelocityCount++;
                velocityAlerts.add(new VelocityAlert(limit.getCategory().name(), status,
                        highVelocityMessage(limit.getCategory(), spentPercent, elapsedPercent),
                        round2(spentPercent), round2(elapsedPercent)));
            }

            categoryAnalytics.add(new CategoryAnalytics(
                    limit.getCategory().name(),
                    round2(allocated),
                    round2(spent),
                    round2(allocated - spent),
                    round2(spentPercent),
                    round2(elapsedPercent),
                    status
            ));
        }

        // ---- 3. Subscription leaks & renewals -------------------------------------------------
        List<SubscriptionLeak> subscriptionLeaks = detectLeaks(activeSubscriptions, subscriptionMonthly, subscriptionIncomeShare);
        List<UpcomingRenewal> upcomingRenewals = detectRenewals(activeSubscriptions, today);
        List<CategorySpend> expenseBreakdown = buildBreakdown(expenses, expenseOnly);

        // ---- 4. Budget health score -----------------------------------------------------------
        double savingsDeduction = 0.0;
        if (income > 0 && savingsTarget > 0 && savingsRatePercent < savingsTarget) {
            double shortfallRatio = (savingsTarget - savingsRatePercent) / savingsTarget;
            savingsDeduction = Math.min(SAVINGS_MAX_DEDUCTION, Math.max(0.0, shortfallRatio * SAVINGS_MAX_DEDUCTION));
        }
        double categoryDeduction = Math.min(CATEGORY_MAX_DEDUCTION,
                overspentCount * OVERSPENT_PENALTY + highVelocityCount * HIGH_VELOCITY_PENALTY);
        double subscriptionDeduction = Math.min(SUBSCRIPTION_MAX_DEDUCTION, subscriptionLeaks.size() * LEAK_PENALTY);
        double totalDeduction = savingsDeduction + categoryDeduction + subscriptionDeduction;
        int healthScore = (int) Math.round(clamp(100.0 - totalDeduction, 0.0, 100.0));
        String healthGrade = gradeFor(healthScore);

        ScoreBreakdown scoreBreakdown = new ScoreBreakdown(
                round2(savingsDeduction),
                round2(categoryDeduction),
                round2(subscriptionDeduction),
                round2(totalDeduction),
                round2(savingsRatePercent),
                round2(savingsTarget),
                overspentCount,
                highVelocityCount,
                subscriptionLeaks.size()
        );

        return new DashboardResponse(
                monthKey,
                kpis,
                healthScore,
                healthGrade,
                insightFor(healthGrade),
                scoreBreakdown,
                categoryAnalytics,
                velocityAlerts,
                subscriptionLeaks,
                upcomingRenewals,
                expenseBreakdown
        );
    }

    // ---------------------------------------------------------------------------------------
    // Pure calculation helpers (also exercised directly by the unit tests)
    // ---------------------------------------------------------------------------------------

    static final String VELOCITY_OVERSPENT = "OVERSPENT";
    static final String VELOCITY_HIGH = "HIGH_VELOCITY";
    static final String VELOCITY_ON_TRACK = "ON_TRACK";

    /**
     * Classifies a category: {@code OVERSPENT} at 100%+, {@code HIGH_VELOCITY} when running
     * more than {@value #VELOCITY_BUFFER_PERCENT} points ahead of the elapsed month.
     */
    public static String velocityStatus(double spentPercent, double monthElapsedPercent) {
        if (spentPercent >= 100.0) {
            return VELOCITY_OVERSPENT;
        }
        if (spentPercent > monthElapsedPercent + VELOCITY_BUFFER_PERCENT) {
            return VELOCITY_HIGH;
        }
        return VELOCITY_ON_TRACK;
    }

    /**
     * Percentage of the month that has elapsed for velocity comparison.
     * Past months are 100%, future months 0%, and day 1 of the current month falls back to 50%.
     */
    public static double monthElapsedPercent(YearMonth targetMonth, YearMonth currentMonth,
                                             int currentDayOfMonth, int daysInMonth) {
        if (targetMonth.isBefore(currentMonth)) {
            return 100.0;
        }
        if (targetMonth.isAfter(currentMonth)) {
            return 0.0;
        }
        if (currentDayOfMonth <= 1) {
            return DAY_ONE_ELAPSED_PERCENT;
        }
        return currentDayOfMonth / (double) daysInMonth * 100.0;
    }

    /**
     * Number of days the remaining budget must cover. For the current month this is the
     * inclusive count of days left (today counts), otherwise the whole month.
     */
    public static int daysDivisor(YearMonth targetMonth, YearMonth currentMonth,
                                  int currentDayOfMonth, int daysInMonth) {
        if (targetMonth.equals(currentMonth)) {
            return Math.max(1, daysInMonth - currentDayOfMonth + 1);
        }
        return daysInMonth;
    }

    /**
     * The exact safe daily allowance given a remaining budget and the divisor above.
     */
    public static double safeDailySpend(double remainingBudget, int divisor) {
        if (divisor <= 0) {
            return Math.max(0.0, remainingBudget);
        }
        return Math.max(0.0, remainingBudget / divisor);
    }

    /**
     * Maps a 0-100 score to its qualitative grade.
     */
    public static String gradeFor(int score) {
        if (score >= 80) {
            return "EXCELLENT";
        }
        if (score >= 60) {
            return "HEALTHY";
        }
        if (score >= 40) {
            return "AT_RISK";
        }
        return "CRITICAL";
    }

    // ---------------------------------------------------------------------------------------
    // Internals
    // ---------------------------------------------------------------------------------------

    private int computeDaysRemaining(YearMonth targetMonth, YearMonth currentMonth, LocalDate today, int daysInMonth) {
        return daysDivisor(targetMonth, currentMonth, today.getDayOfMonth(), daysInMonth);
    }

    private double computeElapsedPercent(YearMonth targetMonth, YearMonth currentMonth, LocalDate today, int daysInMonth) {
        return monthElapsedPercent(targetMonth, currentMonth, today.getDayOfMonth(), daysInMonth);
    }

    private List<CategorySpend> buildBreakdown(List<Expense> expenses, double total) {
        Map<ExpenseCategory, Double> totals = expenses.stream()
                .collect(Collectors.groupingBy(Expense::getCategory, TreeMap::new, Collectors.summingDouble(Expense::getAmount)));
        return totals.entrySet().stream()
                .map(entry -> new CategorySpend(
                        entry.getKey().name(),
                        round2(entry.getValue()),
                        total > 0 ? round2(entry.getValue() / total * 100.0) : 0.0))
                .sorted(Comparator.comparingDouble(CategorySpend::amount).reversed())
                .toList();
    }

    private List<SubscriptionLeak> detectLeaks(List<Subscription> activeSubscriptions,
                                               double monthlyTotal, double incomeSharePercent) {
        List<SubscriptionLeak> leaks = new ArrayList<>();

        Map<SubscriptionCategory, List<Subscription>> byCategory = activeSubscriptions.stream()
                .collect(Collectors.groupingBy(Subscription::getCategory, TreeMap::new, Collectors.toList()));

        for (Map.Entry<SubscriptionCategory, List<Subscription>> entry : byCategory.entrySet()) {
            List<Subscription> group = entry.getValue();
            if (group.size() >= 2) {
                double impact = group.stream().mapToDouble(Subscription::monthlyCost).sum();
                List<String> names = group.stream().map(Subscription::getName).sorted().toList();
                String message = "Duplicate " + pretty(entry.getKey()) + " subscriptions detected: "
                        + String.join(" + ", names) + " \u2014 combined cost "
                        + AMOUNT_FORMAT.format(impact) + "/month.";
                leaks.add(new SubscriptionLeak("DUPLICATE_CATEGORY", entry.getKey().name(), message,
                        round2(impact), names));
            }
        }

        if (incomeSharePercent > HIGH_BURDEN_SHARE_PERCENT) {
            List<String> names = activeSubscriptions.stream().map(Subscription::getName).sorted().toList();
            String message = "Subscriptions consume " + round2(incomeSharePercent)
                    + "% of your income (above the 15% healthy ceiling): "
                    + AMOUNT_FORMAT.format(monthlyTotal) + "/month.";
            leaks.add(new SubscriptionLeak("HIGH_BURDEN", null, message, round2(monthlyTotal), names));
        }

        return leaks;
    }

    private List<UpcomingRenewal> detectRenewals(List<Subscription> activeSubscriptions, LocalDate today) {
        return activeSubscriptions.stream()
                .filter(subscription -> subscription.getNextRenewalDate() != null)
                .map(subscription -> new RenewalCandidate(subscription,
                        ChronoUnit.DAYS.between(today, subscription.getNextRenewalDate())))
                .filter(candidate -> candidate.daysUntil() >= 0 && candidate.daysUntil() <= RENEWAL_WINDOW_DAYS)
                .sorted(Comparator.comparingLong(RenewalCandidate::daysUntil))
                .map(candidate -> new UpcomingRenewal(
                        candidate.subscription().getId(),
                        candidate.subscription().getName(),
                        candidate.subscription().getCategory().name(),
                        round2(candidate.subscription().getAmount()),
                        candidate.subscription().getBillingCycle().name(),
                        candidate.subscription().getNextRenewalDate().toString(),
                        candidate.daysUntil(),
                        round2(candidate.subscription().monthlyCost())))
                .toList();
    }

    private String overspentMessage(ExpenseCategory category, double spentPercent,
                                    double allocated, double spent) {
        double overBy = spent - allocated;
        return category.name() + " is over budget: " + Math.round(spentPercent) + "% of the "
                + AMOUNT_FORMAT.format(allocated) + " limit used (over by "
                + AMOUNT_FORMAT.format(Math.max(0.0, overBy)) + ").";
    }

    private String highVelocityMessage(ExpenseCategory category, double spentPercent, double elapsedPercent) {
        return category.name() + " is at " + Math.round(spentPercent) + "% spent while only "
                + Math.round(elapsedPercent) + "% of the month has passed \u2014 burning budget too fast.";
    }

    private String pretty(SubscriptionCategory category) {
        return switch (category) {
            case STREAMING -> "streaming";
            case MUSIC -> "music";
            case CLOUD -> "cloud";
            case FITNESS -> "fitness";
            case SOFTWARE -> "software";
            case OTHER -> "other";
        };
    }

    private String insightFor(String grade) {
        return switch (grade) {
            case "EXCELLENT" -> "Excellent \u2014 you are comfortably ahead of your savings goal.";
            case "HEALTHY" -> "Healthy budget, but a few leaks are worth tightening up.";
            case "AT_RISK" -> "At risk \u2014 spending is outpacing your plan this month.";
            default -> "Critical \u2014 overspending and leaks need immediate attention.";
        };
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private record RenewalCandidate(Subscription subscription, long daysUntil) {
    }
}
