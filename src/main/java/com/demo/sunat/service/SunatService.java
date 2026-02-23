package com.demo.sunat.service;

import com.demo.sunat.client.DecolectaSunatClient;
import com.demo.sunat.config.DecolectaApiProperties;
import com.demo.sunat.dto.CompanyResponse;
import com.demo.sunat.dto.ConsultaResponse;
import com.demo.sunat.dto.SunatRucResponse;
import com.demo.sunat.entity.Company;
import com.demo.sunat.entity.Consulta;
import com.demo.sunat.enums.ResultadoConsulta;
import com.demo.sunat.exception.InvalidRucException;
import com.demo.sunat.exception.ProviderApiException;
import com.demo.sunat.mapper.SunatMapper;
import com.demo.sunat.repository.CompanyRepository;
import com.demo.sunat.repository.ConsultaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class SunatService {

    private static final Pattern RUC_PATTERN = Pattern.compile("\\d{11}");

    private final DecolectaSunatClient decolectaSunatClient;
    private final CompanyRepository companyRepository;
    private final ConsultaRepository consultaRepository;
    private final SunatMapper sunatMapper;
    private final DecolectaApiProperties decolectaApiProperties;

    @Transactional(noRollbackFor = ProviderApiException.class)
    public CompanyResponse consultarYGuardar(String ruc) {
        validateRuc(ruc);

        Company cachedCompany = obtenerDesdeCacheSiDisponible(ruc);
        if (cachedCompany != null) {
            registrarConsultaSuccess(ruc, cachedCompany, true);
            return sunatMapper.toCompanyResponse(cachedCompany);
        }

        try {
            SunatRucResponse providerResponse = decolectaSunatClient.consultarRuc(ruc);

            Company company = companyRepository.findByRuc(ruc)
                    .orElseGet(() -> Company.builder().ruc(ruc).build());
            sunatMapper.updateCompanyFromProvider(company, providerResponse);

            Company savedCompany = companyRepository.save(company);
            registrarConsultaSuccess(ruc, savedCompany, false);

            return sunatMapper.toCompanyResponse(savedCompany);
        } catch (ProviderApiException ex) {
            registrarConsultaError(ruc, ex.getProviderStatusCode(), ex.getMessage());
            throw ex;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            ProviderApiException providerApiException = ProviderApiException.genericGateway(
                    "No fue posible consultar el proveedor Decolecta/SUNAT"
            );
            registrarConsultaError(ruc, null, providerApiException.getMessage());
            throw providerApiException;
        }
    }

    @Transactional(readOnly = true)
    public List<ConsultaResponse> listarConsultasPorRuc(String ruc) {
        validateRuc(ruc);
        return consultaRepository.findByRucConsultadoOrderByCreatedAtDesc(ruc)
                .stream()
                .map(sunatMapper::toConsultaResponse)
                .toList();
    }

    private Company obtenerDesdeCacheSiDisponible(String ruc) {
        return consultaRepository.findTopByRucConsultadoAndResultadoOrderByCreatedAtDesc(ruc, ResultadoConsulta.SUCCESS)
                .filter(consulta -> consulta.getCompany() != null)
                .filter(consulta -> !cacheExpirado(consulta.getCreatedAt()))
                .map(Consulta::getCompany)
                .orElse(null);
    }

    private boolean cacheExpirado(LocalDateTime fechaConsulta) {
        if (fechaConsulta == null) {
            return true;
        }
        long minutos = decolectaApiProperties.resolvedCacheMinutes();
        return Duration.between(fechaConsulta, LocalDateTime.now()).toMinutes() >= minutos;
    }

    private void registrarConsultaSuccess(String ruc, Company company, boolean cacheHit) {
        Consulta consulta = Consulta.builder()
                .rucConsultado(ruc)
                .resultado(ResultadoConsulta.SUCCESS)
                .providerStatusCode(cacheHit ? null : 200)
                .cacheHit(cacheHit)
                .company(company)
                .build();
        consultaRepository.save(consulta);
    }

    private void registrarConsultaError(String ruc, Integer providerStatusCode, String mensajeError) {
        Consulta consulta = Consulta.builder()
                .rucConsultado(ruc)
                .resultado(ResultadoConsulta.ERROR)
                .mensajeError(mensajeError)
                .providerStatusCode(providerStatusCode)
                .cacheHit(false)
                .company(null)
                .build();
        consultaRepository.save(consulta);
    }

    private void validateRuc(String ruc) {
        if (ruc == null || !RUC_PATTERN.matcher(ruc).matches()) {
            throw new InvalidRucException("RUC debe tener exactamente 11 dígitos");
        }
    }
}
