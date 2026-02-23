package com.demo.sunat.controller;

import com.demo.sunat.dto.CompanyResponse;
import com.demo.sunat.dto.ConsultaResponse;
import com.demo.sunat.service.SunatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sunat/ruc")
@RequiredArgsConstructor
@Tag(name = "SUNAT RUC", description = "Consulta y historial de RUCs")
public class SunatController {

    private final SunatService sunatService;

    @GetMapping("/{ruc}")
    @Operation(summary = "Consultar RUC y guardar resultado")
    public CompanyResponse consultarRuc(@PathVariable String ruc) {
        return sunatService.consultarYGuardar(ruc);
    }

    @GetMapping("/{ruc}/consultas")
    @Operation(summary = "Listar historial de consultas por RUC")
    public List<ConsultaResponse> listarConsultas(@PathVariable String ruc) {
        return sunatService.listarConsultasPorRuc(ruc);
    }
}
