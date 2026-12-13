package com.finpulse.budget.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Monthly income and savings target for a given {@code monthYear} (format {@code yyyy-MM}).
 */
@Entity
@Table(name = "monthly_budget", uniqueConstraints = @UniqueConstraint(columnNames = "month_year"))
@Getter
@Setter
@NoArgsConstructor
public class MonthlyBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "month_year", nullable = false, length = 7)
    private String monthYear;

    @Column(nullable = false)
    private Double monthlyIncome = 0.0;

    @Column(nullable = false)
    private Double savingsTargetPercent = 20.0;

    public MonthlyBudget(String monthYear, Double monthlyIncome, Double savingsTargetPercent) {
        this.monthYear = monthYear;
        this.monthlyIncome = monthlyIncome;
        this.savingsTargetPercent = savingsTargetPercent;
    }
}
