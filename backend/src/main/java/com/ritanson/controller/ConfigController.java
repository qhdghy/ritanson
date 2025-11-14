package com.ritanson.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/config")
public class ConfigController {

    @Value("${currency.exchange-rate:1}")
    private int exchangeRate;

    @Value("${lottery.prices.single:1}")
    private int priceSingle;
    @Value("${lottery.prices.five:5}")
    private int priceFive;
    @Value("${lottery.prices.ten:10}")
    private int priceTen;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getConfig() {
        return ResponseEntity.ok(Map.of(
                "exchange_rate", exchangeRate,
                "draw_prices", Map.of(
                        "single", priceSingle,
                        "five", priceFive,
                        "ten", priceTen
                )
        ));
    }
}


