package com.techmarket.shop.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class RootController {
    @GetMapping("/")
    String root() {
        return "Tech Market API is running!";
    }
}
