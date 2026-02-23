package com.demo.sunat.enums;

import java.util.Locale;

public enum CondicionDomicilio {
    HABIDO,
    NO_HABIDO,
    PENDIENTE,
    DESCONOCIDO;

    public static CondicionDomicilio fromProvider(String raw) {
        String normalized = normalize(raw);
        return switch (normalized) {
            case "HABIDO" -> HABIDO;
            case "NO_HABIDO", "NOHABIDO" -> NO_HABIDO;
            case "PENDIENTE" -> PENDIENTE;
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
