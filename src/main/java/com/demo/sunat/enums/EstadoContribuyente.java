package com.demo.sunat.enums;

import java.util.Locale;

public enum EstadoContribuyente {
    ACTIVO,
    BAJA,
    SUSPENDIDO,
    DESCONOCIDO;

    public static EstadoContribuyente fromProvider(String raw) {
        String normalized = normalize(raw);
        return switch (normalized) {
            case "ACTIVO" -> ACTIVO;
            case "BAJA", "INACTIVO" -> BAJA;
            case "SUSPENDIDO" -> SUSPENDIDO;
            default -> DESCONOCIDO;
        };
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.trim()
                .toUpperCase(Locale.ROOT)
                .replace('Á', 'A')
                .replace('É', 'E')
                .replace('Í', 'I')
                .replace('Ó', 'O')
                .replace('Ú', 'U')
                .replace('-', '_')
                .replace(' ', '_');
    }
}
