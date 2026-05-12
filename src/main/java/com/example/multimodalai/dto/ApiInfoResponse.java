package com.example.multimodalai.dto;

import java.util.List;

public record ApiInfoResponse(
        String name,
        String springBoot,
        String springAi,
        List<String> endpoints
) {
}
