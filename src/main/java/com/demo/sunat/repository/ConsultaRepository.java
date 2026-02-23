package com.demo.sunat.repository;

import com.demo.sunat.entity.Consulta;
import com.demo.sunat.enums.ResultadoConsulta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    List<Consulta> findByRucConsultadoOrderByCreatedAtDesc(String rucConsultado);

    Optional<Consulta> findTopByRucConsultadoAndResultadoOrderByCreatedAtDesc(String rucConsultado, ResultadoConsulta resultado);
}
