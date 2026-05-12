package com.example.multimodalai.dto;

import java.math.BigDecimal;
import java.util.List;

public record ReceiptExtraction(
        String merchant,
        String date,
        List<ReceiptItem> items,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal total,
        List<String> needsReview
) {

    public ReceiptExtraction {
        items = items == null ? List.of() : List.copyOf(items);
        needsReview = needsReview == null ? List.of() : List.copyOf(needsReview);
    }
}
