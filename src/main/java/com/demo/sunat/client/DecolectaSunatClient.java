package com.demo.sunat.client;

import com.demo.sunat.config.FeignClientConfig;
import com.demo.sunat.dto.SunatRucResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(
        name = "decolectaSunatClient",
        url = "${decolecta.api.base-url}",
        configuration = FeignClientConfig.class
)
public interface DecolectaSunatClient {

    @GetMapping("/sunat/ruc")
    SunatRucResponse consultarRuc(@RequestParam("numero") String numero);
}
