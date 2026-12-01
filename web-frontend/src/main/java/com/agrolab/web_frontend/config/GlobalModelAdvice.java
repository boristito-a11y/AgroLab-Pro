package com.agrolab.web_frontend.config;

import com.agrolab.web_frontend.client.AlertaClient;
import com.agrolab.web_frontend.client.ZonaClient;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Map;

/**
 * Datos comunes a todas las vistas: alertas pendientes (campana), usuario en sesion
 * y zona activa (barra superior "Arequipa, Arequipa · Clima en vivo").
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final AlertaClient alertaClient;
    private final ZonaClient zonaClient;

    public GlobalModelAdvice(AlertaClient alertaClient, ZonaClient zonaClient) {
        this.alertaClient = alertaClient;
        this.zonaClient = zonaClient;
    }

    /** Usuario en sesion, para mostrar su inicial en la barra lateral. */
    @ModelAttribute("usuarioActual")
    public String usuarioActual(Authentication authentication) {
        return (authentication == null || !authentication.isAuthenticated()) ? "" : authentication.getName();
    }

    @ModelAttribute("alertasPendientes")
    public long alertasPendientes(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return 0;
        }
        String username = authentication.getName();
        if ("admin".equals(username)) {
            return 0;
        }
        try {
            return alertaClient.contarPendientes(username);
        } catch (Exception e) {
            return 0;
        }
    }

    /** Zona activa del agricultor (la elegida en "Mis zonas" o la primera); null para el admin o sin zonas. */
    @ModelAttribute("zonaActiva")
    public Map<String, Object> zonaActiva(Authentication authentication, HttpSession session) {
        if (authentication == null || !authentication.isAuthenticated() || "admin".equals(authentication.getName())) {
            return null;
        }
        try {
            List<Map<String, Object>> zonas = zonaClient.listarZonas(authentication.getName());
            if (zonas == null || zonas.isEmpty()) {
                return null;
            }
            Object elegida = session.getAttribute("zonaSeleccionadaId");
            return zonas.stream()
                    .filter(z -> elegida != null && String.valueOf(z.get("id")).equals(String.valueOf(elegida)))
                    .findFirst().orElse(zonas.get(0));
        } catch (Exception e) {
            return null;
        }
    }
}
