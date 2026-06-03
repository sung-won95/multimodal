package com.example.multimodalai.tool;

import java.math.BigDecimal;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.example.multimodalai.dto.ExpensePolicy;

@Component
public class ExpensePolicyTools {

    private static final Logger log = LoggerFactory.getLogger(ExpensePolicyTools.class);

    @Tool(description = """
            회사 경비 규정에서 특정 카테고리의 한도, 허용 여부, 필요 증빙을 조회합니다.
            사용 가능한 카테고리: 식비, 교통비, 사무용품, 숙박비, 기타
            """)
    public ExpensePolicy getExpensePolicy(
            @ToolParam(description = "조회할 경비 카테고리. 예: 식비, 교통비, 사무용품, 숙박비, 기타")
            String category
    ) {
        String normalizedCategory = normalizeCategory(category);
        log.info("Expense policy tool called category={}", normalizedCategory);

        return switch (normalizedCategory) {
            case "식비" -> new ExpensePolicy(
                    "식비",
                    new BigDecimal("30000"),
                    true,
                    "업무 관련 식사는 1인 30000원까지 허용됩니다. 주류와 사적 식사는 제외됩니다.",
                    List.of("영수증", "사용 목적", "참석자 또는 회의명")
            );
            case "교통비" -> new ExpensePolicy(
                    "교통비",
                    new BigDecimal("100000"),
                    true,
                    "업무 이동을 위한 대중교통, 택시, 주차비는 100000원까지 허용됩니다.",
                    List.of("영수증", "이동 목적")
            );
            case "사무용품" -> new ExpensePolicy(
                    "사무용품",
                    new BigDecimal("200000"),
                    true,
                    "업무에 필요한 사무용품은 200000원까지 허용됩니다.",
                    List.of("영수증", "구매 물품 설명")
            );
            case "숙박비" -> new ExpensePolicy(
                    "숙박비",
                    new BigDecimal("150000"),
                    true,
                    "출장 승인 건에 한해 1박 150000원까지 허용됩니다.",
                    List.of("영수증", "출장 승인 내역")
            );
            default -> new ExpensePolicy(
                    "기타",
                    BigDecimal.ZERO,
                    false,
                    "분류되지 않은 비용은 자동 승인할 수 없으며 담당자 검토가 필요합니다.",
                    List.of("영수증", "사용 목적", "담당자 검토")
            );
        };
    }

    private static String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return "기타";
        }
        return category.strip();
    }
}
