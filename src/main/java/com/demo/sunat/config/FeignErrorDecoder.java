package com.demo.sunat.config;

import com.demo.sunat.dto.ProviderErrorResponse;
import com.demo.sunat.exception.ProviderApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class FeignErrorDecoder implements ErrorDecoder {

    private final ObjectMapper objectMapper;

    public FeignErrorDecoder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();
        String providerMessage = extractProviderMessage(response);

        if (status == 400 || status == 404) {
            String message = (providerMessage == null || providerMessage.isBlank())
                    ? "Error al consultar RUC en proveedor"
                    : providerMessage;
            return new ProviderApiException(HttpStatus.valueOf(status), status, message);
        }

        if (status == 401) {
            return new ProviderApiException(
                    HttpStatus.BAD_GATEWAY,
                    status,
                    "Proveedor Decolecta rechazo la autenticacion (401). Verifica DECOLECTA_TOKEN"
            );
        }

        if (status >= 500) {
            return new ProviderApiException(
                    HttpStatus.BAD_GATEWAY,
                    status,
                    "Proveedor Decolecta/SUNAT no disponible temporalmente. Intenta nuevamente"
            );
        }

        String fallbackMessage = (providerMessage == null || providerMessage.isBlank())
                ? "Error inesperado del proveedor Decolecta"
                : providerMessage;
        return new ProviderApiException(HttpStatus.BAD_GATEWAY, status, fallbackMessage);
    }

    private String extractProviderMessage(Response response) {
        if (response.body() == null) {
            return null;
        }

        try (var inputStream = response.body().asInputStream()) {
            String rawBody = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            if (rawBody.isBlank()) {
                return null;
            }
            ProviderErrorResponse error = objectMapper.readValue(rawBody, ProviderErrorResponse.class);
            return error.message();
        } catch (IOException ignored) {
            return null;
        }
    }
}
