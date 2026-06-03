package com.example.multimodalai.dto;

import java.math.BigDecimal;
import java.util.List;

public record ExpenseDecision(
        String status,
        String category,
        BigDecimal approvedAmount,
        String reason,
        String policySummary,
        List<String> needsReview
) {

    public ExpenseDecision {
        needsReview = needsReview == null ? List.of() : List.copyOf(needsReview);
    }
}
