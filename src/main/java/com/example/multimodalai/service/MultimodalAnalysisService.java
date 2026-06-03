package com.example.multimodalai.service;

import org.springframework.web.multipart.MultipartFile;

import com.example.multimodalai.dto.AnalysisResponse;
import com.example.multimodalai.dto.ExpenseReviewResponse;
import com.example.multimodalai.dto.ReceiptAnalysisResponse;

public interface MultimodalAnalysisService {

    AnalysisResponse analyzeImage(MultipartFile image, String question);

    AnalysisResponse reviewUi(MultipartFile image, String context);

    ReceiptAnalysisResponse extractReceipt(MultipartFile image);

    ExpenseReviewResponse checkExpense(MultipartFile image, String purpose);
}
