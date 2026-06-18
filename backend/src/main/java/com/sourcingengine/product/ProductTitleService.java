package com.sourcingengine.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URLEncoder;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;

@Service
public class ProductTitleService {

    private static final String TITLE_NOT_FOUND = "TITLE_NOT_FOUND";
    private static final String FETCH_FAILED = "FETCH_FAILED";
    private static final String ACCESS_DENIED = "Access Denied";
    private static final String COUPANG_HOST = "coupang.com";
    private static final URI CRAWLER_EXTRACT_URI = URI.create("http://localhost:4000/extract");
    private static final String BROWSER_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ProductTitleService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    public ProductAnalyzeResponse analyze(String url) {
        if (url == null || url.isBlank()) {
            return ProductAnalyzeResponse.title(TITLE_NOT_FOUND);
        }

        try {
            URI originalUri = URI.create(url);
            URI uri = normalizeUrl(originalUri);
            HttpRequest request = requestBuilder(uri)
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return isCoupangUrl(uri)
                        ? fallbackToCrawler(url, coupangMetadata(originalUri, uri), response.statusCode())
                        : ProductAnalyzeResponse.fetchFailed(response.statusCode());
            }

            return ProductAnalyzeResponse.title(extractFromHtml(response.body()));
        } catch (Exception ex) {
            return ProductAnalyzeResponse.title(TITLE_NOT_FOUND);
        }
    }

    String extractFromHtml(String html) {
        if (html == null || html.isBlank()) {
            return TITLE_NOT_FOUND;
        }

        Document document = Jsoup.parse(html);

        String ogTitle = content(document.selectFirst("meta[property=og:title]"));
        if (!ogTitle.isBlank()) {
            return ogTitle;
        }

        String h1Title = text(document.selectFirst("h1"));
        if (!h1Title.isBlank()) {
            return h1Title;
        }

        String htmlTitle = document.title().trim();
        if (!htmlTitle.isBlank()) {
            return htmlTitle;
        }

        return TITLE_NOT_FOUND;
    }

    private ProductAnalyzeResponse fallbackToCrawler(String url, CoupangMetadata metadata, int statusCode) {
        ProductAnalyzeResponse directFailure = ProductAnalyzeResponse.fetchFailed(statusCode);

        try {
            String requestJson = objectMapper.writeValueAsString(new CrawlerExtractRequest(url));
            HttpRequest request = HttpRequest.newBuilder(CRAWLER_EXTRACT_URI)
                    .timeout(Duration.ofSeconds(55))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return manualRequired(response.statusCode(), "crawler", metadata);
            }

            JsonNode body = objectMapper.readTree(response.body());
            String title = body.path("title").asText(TITLE_NOT_FOUND).trim();
            if (!title.isBlank() && !TITLE_NOT_FOUND.equals(title) && !ACCESS_DENIED.equalsIgnoreCase(title)) {
                return ProductAnalyzeResponse.title(title).withSource("crawler");
            }

            if (ACCESS_DENIED.equalsIgnoreCase(title) || statusCode == 403) {
                return manualRequired(statusCode, "crawler", metadata);
            }

            return directFailure.withSource("crawler");
        } catch (Exception ex) {
            if (statusCode == 403) {
                return manualRequired(statusCode, "crawler", metadata);
            }
            return directFailure;
        }
    }

    private ProductAnalyzeResponse manualRequired(int statusCode, String source, CoupangMetadata metadata) {
        return ProductAnalyzeResponse.manualRequired(
                statusCode,
                source,
                metadata.productId(),
                metadata.itemId(),
                metadata.normalizedUrl());
    }

    URI normalizeUrl(URI uri) {
        if (!isCoupangUrl(uri)) {
            return uri;
        }

        String productId = extractProductId(uri);
        if (productId == null || productId.isBlank()) {
            return uri;
        }

        String query = normalizedCoupangQuery(uri);
        String path = "/vp/products/" + encode(productId);
        return URI.create(uri.getScheme() + "://" + uri.getHost() + path + (query.isBlank() ? "" : "?" + query));
    }

    private CoupangMetadata coupangMetadata(URI originalUri, URI normalizedUri) {
        return new CoupangMetadata(
                extractProductId(originalUri),
                extractQueryParameter(originalUri, "itemId"),
                normalizedUri.toString());
    }

    private HttpRequest.Builder requestBuilder(URI uri) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                .header("Accept-Language", "ko-KR,ko;q=0.9,en-US;q=0.8,en;q=0.7");

        if (isCoupangUrl(uri)) {
            builder.header("Referer", "https://www.coupang.com/");
        }

        return builder;
    }

    private boolean isCoupangUrl(URI uri) {
        String host = uri.getHost();
        return host != null && (host.equals(COUPANG_HOST) || host.endsWith("." + COUPANG_HOST));
    }

    private String extractProductId(URI uri) {
        String path = uri.getPath();
        if (path == null) {
            return null;
        }

        String[] parts = path.split("/");
        for (int index = 0; index < parts.length - 1; index++) {
            if ("products".equals(parts[index])) {
                return parts[index + 1];
            }
        }
        return null;
    }

    private String normalizedCoupangQuery(URI uri) {
        String query = uri.getRawQuery();
        if (query == null || query.isBlank()) {
            return "";
        }

        List<String> keptParameters = new ArrayList<>();
        for (String parameter : query.split("&")) {
            String[] keyValue = parameter.split("=", 2);
            String key = decode(keyValue[0]);
            if ("itemId".equals(key)) {
                keptParameters.add(parameter);
            }
        }
        return String.join("&", keptParameters);
    }

    private String extractQueryParameter(URI uri, String name) {
        String query = uri.getRawQuery();
        if (query == null || query.isBlank()) {
            return null;
        }

        for (String parameter : query.split("&")) {
            String[] keyValue = parameter.split("=", 2);
            String key = decode(keyValue[0]);
            if (name.equals(key)) {
                return keyValue.length > 1 ? decode(keyValue[1]) : "";
            }
        }
        return null;
    }

    private String decode(String value) {
        return java.net.URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private String content(Element element) {
        if (element == null) {
            return "";
        }
        return element.attr("content").trim();
    }

    private String text(Element element) {
        if (element == null) {
            return "";
        }
        return element.text().trim();
    }

    private record CrawlerExtractRequest(String url) {
    }

    private record CoupangMetadata(String productId, String itemId, String normalizedUrl) {
    }
}
