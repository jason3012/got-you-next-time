package com.gotyounexttime.classification.dto;

import com.gotyounexttime.expense.dto.ExpenseResponse;

public record ConfirmedSuggestionResponse(
        ExpenseSuggestionResponse suggestion,
        ExpenseResponse expense
) {
}
