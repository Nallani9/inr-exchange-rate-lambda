package com.nallani.my.currency.api.lambda.maven.handler.aws;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.nallani.my.currency.api.lambda.maven.Application;
import com.nallani.my.currency.api.lambda.maven.CurrencyApiServiceFunction;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

public class CurrencyApiFunctionHandler implements RequestHandler<String, String> {
    private final CurrencyApiServiceFunction function = new SpringApplicationBuilder(Application.class)
            .web(WebApplicationType.NONE)
            .run()
            .getBean(CurrencyApiServiceFunction.class);

    @Override
    public String handleRequest(String input, Context context) {
        return function.apply(input);
    }
}
