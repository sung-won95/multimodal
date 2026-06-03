package com.example.multimodalai.dto;

import java.math.BigDecimal;
import java.util.List;

public record ExpensePolicy(
        String category,
        BigDecimal limitAmount,
        boolean allowed,
        String rule,
        List<String> requiredEvidence
) {

    public ExpensePolicy {
        requiredEvidence = requiredEvidence == null ? List.of() : List.copyOf(requiredEvidence);
    }
}
