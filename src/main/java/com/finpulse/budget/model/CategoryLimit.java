package com.finpulse.budget.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Amount allocated to a single {@link ExpenseCategory} within a given month.
 */
@Entity
@Table(name = "category_limit", uniqueConstraints = @UniqueConstraint(columnNames = {"month_year", "category"}))
@Getter
@Setter
@NoArgsConstructor
public class CategoryLimit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "month_year", nullable = false, length = 7)
    private String monthYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ExpenseCategory category;

    @Column(nullable = false)
    private Double allocatedAmount = 0.0;

    public CategoryLimit(String monthYear, ExpenseCategory category, Double allocatedAmount) {
        this.monthYear = monthYear;
        this.category = category;
        this.allocatedAmount = allocatedAmount;
    }
}
