package com.example.multimodalai.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.multimodalai.dto.AnalysisResponse;
import com.example.multimodalai.dto.ApiInfoResponse;
import com.example.multimodalai.dto.ExpenseReviewResponse;
import com.example.multimodalai.dto.ReceiptAnalysisResponse;
import com.example.multimodalai.service.MultimodalAnalysisService;

@RestController
@RequestMapping("/api/multimodal")
public class MultimodalController {

    private final MultimodalAnalysisService analysisService;

    MultimodalController(MultimodalAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @GetMapping
    ApiInfoResponse info() {
        return new ApiInfoResponse(
                "Spring AI Multimodal Demo",
                "4.0.5",
                "2.0.0-M5",
                List.of(
                        "POST /api/multimodal/analyze-image",
                        "POST /api/multimodal/review-ui",
                        "POST /api/multimodal/extract-receipt",
                        "POST /api/multimodal/check-expense"
                )
        );
    }

    @PostMapping(value = "/analyze-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    AnalysisResponse analyzeImage(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "question", required = false) String question
    ) {
        return analysisService.analyzeImage(image, question);
    }

    @PostMapping(value = "/review-ui", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    AnalysisResponse reviewUi(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "context", required = false) String context
    ) {
        return analysisService.reviewUi(image, context);
    }

    @PostMapping(value = "/extract-receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ReceiptAnalysisResponse extractReceipt(@RequestParam("image") MultipartFile image) {
        return analysisService.extractReceipt(image);
    }

    @PostMapping(value = "/check-expense", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ExpenseReviewResponse checkExpense(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "purpose", required = false) String purpose
    ) {
        return analysisService.checkExpense(image, purpose);
    }
}
