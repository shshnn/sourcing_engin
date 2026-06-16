package com.sourcingengine.product;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProductAnalyzeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void analyzeReturnsOgTitle() throws Exception {
        String url = startServer("""
                <!doctype html>
                <html>
                  <head>
                    <meta property="og:title" content="OG PRODUCT">
                    <title>HTML TITLE</title>
                  </head>
                  <body><h1>H1 PRODUCT</h1></body>
                </html>
                """);

        mockMvc.perform(post("/api/product/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"" + url + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("OG PRODUCT")))
                .andExpect(jsonPath("$.statusCode").doesNotExist());
    }

    @Test
    void analyzeFallsBackToTitleNotFound() throws Exception {
        String url = startServer("<html><head></head><body></body></html>");

        mockMvc.perform(post("/api/product/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"" + url + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("TITLE_NOT_FOUND")));
    }

    @Test
    void analyzeReturnsFetchFailedForNon200Status() throws Exception {
        String url = startServer(403, "<html><head><title>Blocked</title></head></html>");

        mockMvc.perform(post("/api/product/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"" + url + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("FETCH_FAILED")))
                .andExpect(jsonPath("$.statusCode", is(403)));
    }

    @Test
    void normalizeCoupangUrlKeepsOnlyProductIdAndItemId() {
        ProductTitleService service = new ProductTitleService();

        URI normalized = service.normalizeUrl(URI.create("https://www.coupang.com/vp/products/123456?itemId=987&searchId=abc&sourceType=srp_product_ads&storeId=1&vendorId=2&vendorItemId=3"));

        org.assertj.core.api.Assertions.assertThat(normalized.toString())
                .isEqualTo("https://www.coupang.com/vp/products/123456?itemId=987");
    }

    private String startServer(String html) throws IOException {
        return startServer(200, html);
    }

    private String startServer(int statusCode, String html) throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/", exchange -> {
            byte[] body = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(statusCode, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        return "http://localhost:" + server.getAddress().getPort() + "/";
    }
}
