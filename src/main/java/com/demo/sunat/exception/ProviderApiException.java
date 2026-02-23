package com.demo.sunat.exception;

import org.springframework.http.HttpStatus;

public class ProviderApiException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final Integer providerStatusCode;

    public ProviderApiException(HttpStatus httpStatus, Integer providerStatusCode, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.providerStatusCode = providerStatusCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public Integer getProviderStatusCode() {
        return providerStatusCode;
    }

    public static ProviderApiException genericGateway(String message) {
        return new ProviderApiException(HttpStatus.BAD_GATEWAY, null, message);
    }
}
