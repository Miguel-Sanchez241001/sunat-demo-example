package com.demo.sunat.mapper;

import com.demo.sunat.dto.CompanyResponse;
import com.demo.sunat.dto.ConsultaResponse;
import com.demo.sunat.dto.SunatRucResponse;
import com.demo.sunat.entity.Company;
import com.demo.sunat.entity.Consulta;
import com.demo.sunat.enums.CondicionDomicilio;
import com.demo.sunat.enums.EstadoContribuyente;
import org.springframework.stereotype.Component;

@Component
public class SunatMapper {

    public void updateCompanyFromProvider(Company company, SunatRucResponse response) {
        company.setRuc(trim(response.numeroDocumento()));
        company.setRazonSocial(trim(response.razonSocial()));
        company.setEstado(EstadoContribuyente.fromProvider(response.estado()));
        company.setCondicion(CondicionDomicilio.fromProvider(response.condicion()));
        company.setDireccion(trim(response.direccion()));
        company.setUbigeo(trim(response.ubigeo()));
        company.setDepartamento(trim(response.departamento()));
        company.setProvincia(trim(response.provincia()));
        company.setDistrito(trim(response.distrito()));
        company.setEsAgenteRetencion(Boolean.TRUE.equals(response.esAgenteRetencion()));
        company.setEsBuenContribuyente(Boolean.TRUE.equals(response.esBuenContribuyente()));
    }

    public CompanyResponse toCompanyResponse(Company company) {
        return new CompanyResponse(
                company.getId(),
                company.getRuc(),
                company.getRazonSocial(),
                company.getEstado(),
                company.getCondicion(),
                company.getDireccion(),
                company.getUbigeo(),
                company.getDepartamento(),
                company.getProvincia(),
                company.getDistrito(),
                company.isEsAgenteRetencion(),
                company.isEsBuenContribuyente(),
                company.getCreatedAt()
        );
    }

    public ConsultaResponse toConsultaResponse(Consulta consulta) {
        return new ConsultaResponse(
                consulta.getId(),
                consulta.getRucConsultado(),
                consulta.getResultado(),
                consulta.getMensajeError(),
                consulta.getProviderStatusCode(),
                consulta.isCacheHit(),
                consulta.getCreatedAt()
        );
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
