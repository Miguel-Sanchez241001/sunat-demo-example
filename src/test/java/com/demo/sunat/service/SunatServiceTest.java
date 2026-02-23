package com.demo.sunat.service;

import com.demo.sunat.client.DecolectaSunatClient;
import com.demo.sunat.config.DecolectaApiProperties;
import com.demo.sunat.dto.CompanyResponse;
import com.demo.sunat.dto.SunatRucResponse;
import com.demo.sunat.entity.Company;
import com.demo.sunat.entity.Consulta;
import com.demo.sunat.enums.CondicionDomicilio;
import com.demo.sunat.enums.EstadoContribuyente;
import com.demo.sunat.enums.ResultadoConsulta;
import com.demo.sunat.exception.InvalidRucException;
import com.demo.sunat.exception.ProviderApiException;
import com.demo.sunat.mapper.SunatMapper;
import com.demo.sunat.repository.CompanyRepository;
import com.demo.sunat.repository.ConsultaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SunatServiceTest {

    @Mock
    private DecolectaSunatClient decolectaSunatClient;
    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private ConsultaRepository consultaRepository;

    private SunatMapper sunatMapper;
    private DecolectaApiProperties properties;

    @InjectMocks
    private SunatService sunatService;

    @BeforeEach
    void setUp() {
        sunatMapper = new SunatMapper();
        properties = new DecolectaApiProperties(
                "https://api.decolecta.com/v1",
                "token",
                5000,
                10000,
                10
        );
        sunatService = new SunatService(decolectaSunatClient, companyRepository, consultaRepository, sunatMapper, properties);
    }

    @Test
    void deberiaConsultarGuardarYRetornarCompanyResponse() {
        String ruc = "20601030013";
        SunatRucResponse providerResponse = new SunatRucResponse(
                "REXTIE S.A.C.",
                ruc,
                "ACTIVO",
                "HABIDO",
                "LIMA",
                "150131",
                "SAN ISIDRO",
                "LIMA",
                "LIMA",
                false,
                false,
                null
        );

        when(consultaRepository.findTopByRucConsultadoAndResultadoOrderByCreatedAtDesc(ruc, ResultadoConsulta.SUCCESS))
                .thenReturn(Optional.empty());
        when(decolectaSunatClient.consultarRuc(ruc)).thenReturn(providerResponse);
        when(companyRepository.findByRuc(ruc)).thenReturn(Optional.empty());
        when(companyRepository.save(any(Company.class))).thenAnswer(invocation -> {
            Company company = invocation.getArgument(0);
            company.setId(1L);
            company.setCreatedAt(LocalDateTime.now());
            return company;
        });
        when(consultaRepository.save(any(Consulta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompanyResponse response = sunatService.consultarYGuardar(ruc);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.ruc()).isEqualTo(ruc);
        assertThat(response.razonSocial()).isEqualTo("REXTIE S.A.C.");
        assertThat(response.estado()).isEqualTo(EstadoContribuyente.ACTIVO);
        assertThat(response.condicion()).isEqualTo(CondicionDomicilio.HABIDO);

        ArgumentCaptor<Consulta> consultaCaptor = ArgumentCaptor.forClass(Consulta.class);
        verify(consultaRepository).save(consultaCaptor.capture());
        assertThat(consultaCaptor.getValue().getResultado()).isEqualTo(ResultadoConsulta.SUCCESS);
        assertThat(consultaCaptor.getValue().isCacheHit()).isFalse();
        assertThat(consultaCaptor.getValue().getProviderStatusCode()).isEqualTo(200);
    }

    @Test
    void deberiaRetornarErrorCuandoRucEsInvalido() {
        assertThatThrownBy(() -> sunatService.consultarYGuardar("123"))
                .isInstanceOf(InvalidRucException.class)
                .hasMessage("RUC debe tener exactamente 11 dígitos");

        verify(decolectaSunatClient, never()).consultarRuc(any());
        verify(companyRepository, never()).save(any());
        verify(consultaRepository, never()).save(any());
    }

    @Test
    void deberiaRegistrarConsultaErrorYRelanzarCuandoProveedorFalla() {
        String ruc = "20601030013";
        ProviderApiException providerApiException = new ProviderApiException(
                HttpStatus.BAD_REQUEST,
                400,
                "ruc no valido"
        );

        when(consultaRepository.findTopByRucConsultadoAndResultadoOrderByCreatedAtDesc(ruc, ResultadoConsulta.SUCCESS))
                .thenReturn(Optional.empty());
        when(decolectaSunatClient.consultarRuc(ruc)).thenThrow(providerApiException);
        when(consultaRepository.save(any(Consulta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThatThrownBy(() -> sunatService.consultarYGuardar(ruc))
                .isInstanceOf(ProviderApiException.class)
                .hasMessage("ruc no valido");

        ArgumentCaptor<Consulta> consultaCaptor = ArgumentCaptor.forClass(Consulta.class);
        verify(consultaRepository).save(consultaCaptor.capture());
        Consulta saved = consultaCaptor.getValue();
        assertThat(saved.getResultado()).isEqualTo(ResultadoConsulta.ERROR);
        assertThat(saved.getMensajeError()).isEqualTo("ruc no valido");
        assertThat(saved.getProviderStatusCode()).isEqualTo(400);
        assertThat(saved.getCompany()).isNull();
    }

    @Test
    void deberiaUsarCacheCuandoExisteConsultaExitosaReciente() {
        String ruc = "20601030013";
        Company company = Company.builder()
                .id(99L)
                .ruc(ruc)
                .razonSocial("Empresa Cache")
                .estado(EstadoContribuyente.ACTIVO)
                .condicion(CondicionDomicilio.HABIDO)
                .direccion("Direccion")
                .ubigeo("150131")
                .departamento("LIMA")
                .provincia("LIMA")
                .distrito("SAN ISIDRO")
                .esAgenteRetencion(false)
                .esBuenContribuyente(false)
                .createdAt(LocalDateTime.now().minusDays(1))
                .build();

        Consulta ultimaConsulta = Consulta.builder()
                .id(10L)
                .rucConsultado(ruc)
                .resultado(ResultadoConsulta.SUCCESS)
                .cacheHit(false)
                .createdAt(LocalDateTime.now().minusMinutes(2))
                .company(company)
                .build();

        when(consultaRepository.findTopByRucConsultadoAndResultadoOrderByCreatedAtDesc(eq(ruc), eq(ResultadoConsulta.SUCCESS)))
                .thenReturn(Optional.of(ultimaConsulta));
        when(consultaRepository.save(any(Consulta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompanyResponse response = sunatService.consultarYGuardar(ruc);

        assertThat(response.id()).isEqualTo(99L);
        verify(decolectaSunatClient, never()).consultarRuc(any());

        ArgumentCaptor<Consulta> consultaCaptor = ArgumentCaptor.forClass(Consulta.class);
        verify(consultaRepository).save(consultaCaptor.capture());
        assertThat(consultaCaptor.getValue().isCacheHit()).isTrue();
        assertThat(consultaCaptor.getValue().getResultado()).isEqualTo(ResultadoConsulta.SUCCESS);
    }

    @Test
    void deberiaListarConsultasOrdenadasMapeadas() {
        String ruc = "20601030013";
        Consulta c1 = Consulta.builder()
                .id(1L)
                .rucConsultado(ruc)
                .resultado(ResultadoConsulta.SUCCESS)
                .cacheHit(false)
                .providerStatusCode(200)
                .createdAt(LocalDateTime.now())
                .build();
        Consulta c2 = Consulta.builder()
                .id(2L)
                .rucConsultado(ruc)
                .resultado(ResultadoConsulta.ERROR)
                .cacheHit(false)
                .mensajeError("ruc no valido")
                .providerStatusCode(400)
                .createdAt(LocalDateTime.now().minusMinutes(5))
                .build();

        when(consultaRepository.findByRucConsultadoOrderByCreatedAtDesc(ruc)).thenReturn(List.of(c1, c2));

        var response = sunatService.listarConsultasPorRuc(ruc);

        assertThat(response).hasSize(2);
        assertThat(response.getFirst().resultado()).isEqualTo(ResultadoConsulta.SUCCESS);
        assertThat(response.get(1).mensajeError()).isEqualTo("ruc no valido");
    }
}
