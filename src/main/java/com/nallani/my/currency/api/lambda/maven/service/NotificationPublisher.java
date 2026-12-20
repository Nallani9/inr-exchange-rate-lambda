package com.nallani.my.currency.api.lambda.maven.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

@Service
public class NotificationPublisher {
    private final ObjectProvider<SnsClient> client;
    private final String topicArn;

    public NotificationPublisher(ObjectProvider<SnsClient> client,
                                 @Value("${notifications.topic-arn}") String topicArn) {
        this.client = client;
        this.topicArn = topicArn;
    }

    public void publish(String message) {
        if (!StringUtils.hasText(topicArn)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SNS topic not configured");
        }
        client.getObject().publish(PublishRequest.builder().topicArn(topicArn).message(message).build());
    }
}
