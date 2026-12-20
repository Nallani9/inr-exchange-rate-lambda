package com.nallani.my.currency.api.lambda.maven;

import com.nallani.my.currency.api.lambda.maven.service.CurrencyApiService;
import org.springframework.stereotype.Component;

import java.util.function.Function;

@Component("CustomerVerificationFunctionHandler")
public class CurrencyApiServiceFunction implements Function<String, String> {
    private final CurrencyApiService service;

    public CurrencyApiServiceFunction(CurrencyApiService service) {
        this.service = service;
    }

    @Override
    public String apply(String input) {
        return "get-INR".equals(input) ? service.getInr() : service.getAll();
    }
}
