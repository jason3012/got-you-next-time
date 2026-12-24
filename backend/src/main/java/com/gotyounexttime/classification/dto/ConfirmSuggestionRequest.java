package com.gotyounexttime.classification.dto;

import com.gotyounexttime.expense.SplitStrategy;
import com.gotyounexttime.expense.dto.ExpenseSplitRequest;
import jakarta.validation.Valid;

import java.util.List;

public record ConfirmSuggestionRequest(
        SplitStrategy splitStrategy,
        List<@Valid ExpenseSplitRequest> splits
) {
    public ConfirmSuggestionRequest {
        splits = splits == null ? List.of() : List.copyOf(splits);
    }
}
