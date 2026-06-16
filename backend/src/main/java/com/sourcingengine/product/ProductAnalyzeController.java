package com.sourcingengine.product;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/product")
public class ProductAnalyzeController {

    private final ProductTitleService productTitleService;

    public ProductAnalyzeController(ProductTitleService productTitleService) {
        this.productTitleService = productTitleService;
    }

    @PostMapping("/analyze")
    public ProductAnalyzeResponse analyze(@RequestBody ProductAnalyzeRequest request) {
        return productTitleService.analyze(request.url());
    }
}
