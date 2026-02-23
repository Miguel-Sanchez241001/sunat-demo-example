package com.demo.sunat.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Request;
import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;

import java.util.concurrent.TimeUnit;

@Configuration
public class FeignClientConfig {

    @Bean
    @ConditionalOnMissingBean(ObjectMapper.class)
    public ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    @Bean
    public RequestInterceptor decolectaAuthInterceptor(DecolectaApiProperties properties) {
        return requestTemplate -> {
            String token = properties.token();
            if (token == null || token.isBlank()) {
                throw new IllegalStateException("DECOLECTA_TOKEN no configurado");
            }
            requestTemplate.header(HttpHeaders.AUTHORIZATION, "Bearer " + token.trim());
        };
    }

    @Bean
    public Request.Options feignRequestOptions(DecolectaApiProperties properties) {
        return new Request.Options(
                properties.resolvedConnectTimeoutMs(),
                TimeUnit.MILLISECONDS,
                properties.resolvedReadTimeoutMs(),
                TimeUnit.MILLISECONDS,
                true
        );
    }

    @Bean
    public ErrorDecoder errorDecoder(ObjectMapper objectMapper) {
        return new FeignErrorDecoder(objectMapper);
    }
}
