package com.nallani.my.currency.api.lambda.maven;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.AutoConfigureMockRestServiceServer;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "currency.api-key=fake-test-key",
        "notifications.topic-arn=test-topic"
})
@AutoConfigureMockMvc
@AutoConfigureMockRestServiceServer
class ApplicationTests {
    private static final String URL = "https://api.currencylayer.com/live?access_key=fake-test-key&currencies=INR";
    private static final String DATA = "{\"success\":true,\"quotes\":{\"USDINR\":83.42}}";

    @Autowired MockRestServiceServer provider;
    @Autowired MockMvc mvc;
    @Autowired CurrencyApiServiceFunction function;
    @MockitoBean SnsClient sns;

    @AfterEach
    void verifyRequests() {
        provider.verify();
    }

    @Test
    void servesHealthWithoutCallingExternalSystems() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(content().string("OK"));
        verifyNoInteractions(sns);
    }

    @Test
    void servesInr() throws Exception {
        provider.expect(requestTo(URL)).andRespond(withSuccess(DATA, MediaType.APPLICATION_JSON));
        mvc.perform(get("/get-inr")).andExpect(status().isOk()).andExpect(content().string("83.42"));
        verify(sns).publish(PublishRequest.builder().topicArn("test-topic").message("83.42").build());
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-json", "{\"error\":true}", "{\"USDINR\":-1}", "{\"USDINR\":\"n/a\"}",
            "{\"success\":false,\"quotes\":{\"USDINR\":83.42}}"})
    void rejectsInvalidData(String body) throws Exception {
        provider.expect(requestTo(URL)).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        mvc.perform(get("/get-inr")).andExpect(status().isBadGateway());
        verifyNoInteractions(sns);
    }

    @Test
    void providerFailureIsNotReturnedAsSuccess() {
        provider.expect(requestTo(URL)).andRespond(withServerError());
        assertThatThrownBy(() -> function.apply("get-INR"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("502")
                .hasMessageNotContaining("fake-test-key");
        verifyNoInteractions(sns);
    }

    @Test
    void deliveryFailurePropagatesToLambda() {
        provider.expect(requestTo(URL)).andRespond(withSuccess(DATA, MediaType.APPLICATION_JSON));
        var failure = new IllegalStateException("SNS unavailable");
        when(sns.publish(any(PublishRequest.class))).thenThrow(failure);
        assertThatThrownBy(() -> function.apply("get-INR")).isSameAs(failure);
    }

    @Test
    void functionPublishesExactlyOnce() {
        provider.expect(requestTo(URL)).andRespond(withSuccess(DATA, MediaType.APPLICATION_JSON));
        assertThat(function.apply("get-INR")).isEqualTo("83.42");
        verify(sns).publish(PublishRequest.builder().topicArn("test-topic").message("83.42").build());
    }

    @Test
    void fullResponseRetainsProviderJson() throws Exception {
        provider.expect(requestTo("https://api.currencylayer.com/live?access_key=fake-test-key"))
                .andRespond(withSuccess(DATA, MediaType.APPLICATION_JSON));
        mvc.perform(get("/getAll")).andExpect(status().isOk()).andExpect(content().string(DATA));
        verifyNoInteractions(sns);
    }
}
