package com.finpulse.budget.controller;

import com.finpulse.budget.dto.BudgetResponse;
import com.finpulse.budget.dto.BudgetUpdateRequest;
import com.finpulse.budget.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * View and update a month's income, savings target and category limits.
 */
@RestController
@RequestMapping("/api/budget")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public BudgetResponse getBudget(@RequestParam("month") String month) {
        return budgetService.getBudget(month);
    }

    @PutMapping
    public BudgetResponse updateBudget(@Valid @RequestBody BudgetUpdateRequest request) {
        return budgetService.updateBudget(request);
    }
}
