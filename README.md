# Sunat-Consulta (Demo SUNAT RUC con Decolecta)

Microservicio en `Spring Boot 4.0.2` + `Java 21` que consulta RUCs en la API externa de Decolecta usando `OpenFeign`, maneja errores del proveedor, persiste resultados en PostgreSQL con `JPA`, expone endpoints REST propios, Swagger y Actuator.

## Tecnologias

- Java 21
- Spring Boot 4.0.2
- Spring Cloud OpenFeign
- Spring Data JPA
- PostgreSQL
- Lombok
- Swagger/OpenAPI (springdoc)
- Actuator
- Maven

## Estructura solicitada

El proyecto usa el layout requerido en `com.demo.sunat`:

- `config`
- `controller`
- `client`
- `dto`
- `entity`
- `enums`
- `exception`
- `mapper`
- `repository`
- `service`

## Requisitos implementados

- Consumo de API externa con OpenFeign (`DecolectaSunatClient`)
- Token por header `Authorization: Bearer ...` desde `application.yml` + `${DECOLECTA_TOKEN}`
- Manejo de errores Feign con `ErrorDecoder`
- Persistencia JPA de `Company` y `Consulta`
- Relacion `Company 1..N Consulta` con `Consulta.company` opcional
- DTOs con `record`
- Enums con fallback `DESCONOCIDO`
- Endpoints REST de consulta y historial
- `@RestControllerAdvice` global
- Swagger UI
- Actuator
- Bonus: cache simple (10 minutos)

## Como correr el proyecto

## 1. Levantar PostgreSQL en contenedor

Desde Git Bash / WSL:

```bash
chmod +x scripts/run-postgres.sh
./scripts/run-postgres.sh
```

## 2. Configurar variables de entorno

Linux/macOS/Git Bash:

```bash
export DECOLECTA_TOKEN="tu_token_aqui"
export DB_URL="jdbc:postgresql://localhost:5432/sunat_consulta"
export DB_USERNAME="postgres"
export DB_PASSWORD="postgres"
```

PowerShell:

```powershell
$env:DECOLECTA_TOKEN="tu_token_aqui"
$env:DB_URL="jdbc:postgresql://localhost:5432/sunat_consulta"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="postgres"
```

## 3. Ejecutar la app

```bash
./mvnw spring-boot:run
```

## Endpoints principales

- `GET /api/sunat/ruc/{ruc}`: consulta el RUC, guarda/actualiza `Company` y registra `Consulta`
- `GET /api/sunat/ruc/{ruc}/consultas`: historial de consultas por RUC (desc)

## Swagger y Actuator

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Actuator Health: `http://localhost:8080/actuator/health`
- Actuator endpoints expuestos: `health`, `info`, `metrics`, `env`

## Ejemplos curl (pruebas)

## RUC valido (SUCCESS)

```bash
curl -X GET "http://localhost:8080/api/sunat/ruc/20601030013"
```

Respuesta esperada (ejemplo):

```json
{
  "id": 1,
  "ruc": "20601030013",
  "razonSocial": "REXTIE S.A.C.",
  "estado": "ACTIVO",
  "condicion": "HABIDO",
  "direccion": "CAL. RICARDO ANGULO RAMIREZ NRO 745 DEP. 202 URB. CORPAC",
  "ubigeo": "150131",
  "departamento": "LIMA",
  "provincia": "LIMA",
  "distrito": "SAN ISIDRO",
  "esAgenteRetencion": false,
  "esBuenContribuyente": false,
  "createdAt": "2026-02-23T12:00:00"
}
```

## RUC invalido (ERROR - validacion local)

```bash
curl -X GET "http://localhost:8080/api/sunat/ruc/123"
```

Respuesta esperada:

```json
{
  "message": "RUC debe tener exactamente 11 dígitos"
}
```

## Historial de consultas

```bash
curl -X GET "http://localhost:8080/api/sunat/ruc/20601030013/consultas"
```

## Evidencias (capturas / Postman)

- Captura 1: Consulta RUC valido (SUCCESS) en Swagger o Postman
- Captura 2: Consulta RUC invalido (ERROR) con mensaje controlado
- Captura 3 (opcional): Historial de consultas y `actuator/health`

## Notas de implementacion

- Si Decolecta responde `400/404` con body `{ "message": "..." }`, la API retorna ese mensaje de forma controlada.
- Si Decolecta responde `401`, la API retorna mensaje claro indicando revisar `DECOLECTA_TOKEN`.
- Si Decolecta responde `5xx`, la API retorna mensaje de proveedor no disponible.
- Cache simple: si existe una consulta `SUCCESS` reciente (10 min) se evita llamar al proveedor y se registra nueva consulta con `cacheHit=true`.
