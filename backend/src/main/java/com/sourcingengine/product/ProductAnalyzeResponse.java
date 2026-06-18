package com.sourcingengine.product;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductAnalyzeResponse(
        String title,
        Integer statusCode,
        String source,
        String message,
        String productId,
        String itemId,
        String normalizedUrl) {

    public static ProductAnalyzeResponse title(String title) {
        return new ProductAnalyzeResponse(title, null, "direct", null, null, null, null);
    }

    public static ProductAnalyzeResponse fetchFailed(int statusCode) {
        String message = statusCode == 403
                ? "Remote site blocked the request. Try an official API or a user-authorized source."
                : "Remote site returned HTTP " + statusCode + ".";
        return new ProductAnalyzeResponse("FETCH_FAILED", statusCode, "direct", message, null, null, null);
    }

    public static ProductAnalyzeResponse manualRequired(int statusCode, String source, String productId, String itemId, String normalizedUrl) {
        return new ProductAnalyzeResponse("MANUAL_REQUIRED", statusCode, source, null, productId, itemId, normalizedUrl);
    }

    public ProductAnalyzeResponse withSource(String source) {
        return new ProductAnalyzeResponse(title, statusCode, source, message, productId, itemId, normalizedUrl);
    }

    public ProductAnalyzeResponse withMessage(String message) {
        return new ProductAnalyzeResponse(title, statusCode, source, message, productId, itemId, normalizedUrl);
    }
}
