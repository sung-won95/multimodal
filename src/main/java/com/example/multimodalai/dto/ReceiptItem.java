package com.example.multimodalai.dto;

import java.math.BigDecimal;

public record ReceiptItem(
        String name,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        Double confidence
) {
}
