package finpulse.service;

import finpulse.dto.ExpenseRequest;
import finpulse.dto.ExpenseResponse;
import finpulse.exception.ResourceNotFoundException;
import finpulse.model.Expense;
import finpulse.model.ExpenseCategory;
import finpulse.repository.ExpenseRepository;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD operations for one-off expenses.
 */
@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;

    public ExpenseService(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> listExpenses(String month) {
        YearMonth ym = Months.parseMonth(month);
        return expenseRepository
                .findByExpenseDateBetweenOrderByExpenseDateDesc(ym.atDay(1), ym.atEndOfMonth())
                .stream()
                .map(ExpenseService::toResponse)
                .toList();
    }

    @Transactional
    public ExpenseResponse createExpense(ExpenseRequest request) {
        Expense expense = new Expense(
                request.title().trim(),
                request.amount(),
                ExpenseCategory.from(request.category()),
                Months.parseDate(request.expenseDate(), "expenseDate"),
                request.notes() == null || request.notes().isBlank() ? null : request.notes().trim()
        );
        return toResponse(expenseRepository.save(expense));
    }

    @Transactional
    public void deleteExpense(Long id) {
        if (!expenseRepository.existsById(id)) {
            throw new ResourceNotFoundException("Expense " + id + " was not found");
        }
        expenseRepository.deleteById(id);
    }

    static ExpenseResponse toResponse(Expense expense) {
        return new ExpenseResponse(
                expense.getId(),
                expense.getTitle(),
                expense.getAmount(),
                expense.getCategory().name(),
                expense.getExpenseDate().toString(),
                expense.getNotes()
        );
    }
}
