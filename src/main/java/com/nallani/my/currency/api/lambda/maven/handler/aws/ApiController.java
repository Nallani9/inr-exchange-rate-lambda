package com.nallani.my.currency.api.lambda.maven.handler.aws;

import com.nallani.my.currency.api.lambda.maven.service.CurrencyApiService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
public class ApiController {
    private final CurrencyApiService service;

    public ApiController(CurrencyApiService service) {
        this.service = service;
    }

    @GetMapping(value = "/get-inr", produces = MediaType.APPLICATION_JSON_VALUE)
    public String getInr() {
        return service.getInr();
    }

    @GetMapping(value = "/getAll", produces = MediaType.APPLICATION_JSON_VALUE)
    public String getAll() {
        return service.getAll();
    }

    @GetMapping("/health")
    public String healthcheck() {
        return "OK";
    }
}
