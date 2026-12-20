package com.nallani.my.currency.api.lambda.maven.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.nallani.my.currency.api.lambda.maven.service.CurrencyApiService;
import com.nallani.my.currency.api.lambda.maven.service.NotificationPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Service
public class CurrencyApiServiceImpl implements CurrencyApiService {
    private static final String LIVE = "https://api.currencylayer.com/live?access_key={key}";

    private final RestClient client;
    private final ObjectReader reader;
    private final String apiKey;
    private final NotificationPublisher notifications;

    public CurrencyApiServiceImpl(RestClient.Builder builder, ObjectMapper mapper,
                                  @Value("${currency.api-key}") String apiKey, NotificationPublisher notifications) {
        this.client = builder.build();
        this.reader = mapper.reader().with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        this.apiKey = apiKey;
        this.notifications = notifications;
    }

    @Override
    public String getInr() {
        String response = fetch(LIVE + "&currencies=INR");
        String value = parseRate(response);
        notifications.publish(value);
        return value;
    }

    private String parseRate(String response) {
        try {
            JsonNode json = reader.readTree(response);
            JsonNode rate = json.has("quotes") ? json.path("quotes").path("USDINR") : json.path("USDINR");
            if (!json.path("success").asBoolean(true) || !(rate.isNumber() || rate.isTextual())) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No valid USDINR quote");
            }
            BigDecimal quote = new BigDecimal(rate.asText());
            if (quote.signum() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No valid USDINR quote");
            }
            return quote.toString();
        } catch (JsonProcessingException | NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid exchange rate response");
        }
    }

    @Override
    public String getAll() {
        return fetch(LIVE);
    }

    private String fetch(String template) {
        if (!StringUtils.hasText(apiKey)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Currency provider not configured");
        }
        String response;
        try {
            response = client.get().uri(template, apiKey).retrieve().body(String.class);
        } catch (RestClientException e) {
            // Transport exceptions may contain the access key in the request URL.
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Currency provider unavailable");
        }
        if (!StringUtils.hasText(response)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty exchange rate response");
        }
        return response;
    }
}
