package com.sourcingengine.product;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductAnalyzeResponse(String title, Integer statusCode) {

    public static ProductAnalyzeResponse title(String title) {
        return new ProductAnalyzeResponse(title, null);
    }

    public static ProductAnalyzeResponse fetchFailed(int statusCode) {
        return new ProductAnalyzeResponse("FETCH_FAILED", statusCode);
    }
}
