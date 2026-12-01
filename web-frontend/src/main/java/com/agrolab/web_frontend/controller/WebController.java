package com.agrolab.web_frontend.controller;

import com.agrolab.web_frontend.client.AgenteClient;
import com.agrolab.web_frontend.client.AlertaClient;
import com.agrolab.web_frontend.client.CultivoClient;
import com.agrolab.web_frontend.client.HttpTiempos;
import com.agrolab.web_frontend.client.UsuarioClient;
import com.agrolab.web_frontend.client.ZonaClient;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Controlador de las vistas del agricultor.
 *
 * Todas las consultas se filtran por el usuario autenticado para que cada
 * agricultor vea únicamente sus propios cultivos, zonas e historial.
 */
@Controller
public class WebController {

    private static final List<String> MOTIVOS_CANCELACION = List.of(
            "No tengo agua suficiente",
            "No tengo tiempo para realizar la acción",
            "El cultivo no lo necesita en este momento",
            "Las condiciones climáticas no son favorables",
            "Otro");

    private final CultivoClient cultivoClient;
    private final AgenteClient agenteClient;
    private final AlertaClient alertaClient;
    private final ZonaClient zonaClient;
    private final UsuarioClient usuarioClient;
    private final RestClient restClient;

    public WebController(CultivoClient cultivoClient,
                         AgenteClient agenteClient,
                         AlertaClient alertaClient,
                         ZonaClient zonaClient,
                         UsuarioClient usuarioClient) {
        this.cultivoClient = cultivoClient;
        this.agenteClient = agenteClient;
        this.alertaClient = alertaClient;
        this.zonaClient = zonaClient;
        this.usuarioClient = usuarioClient;
        this.restClient = RestClient.builder().requestFactory(HttpTiempos.de(5, 10)).build();
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, HttpSession session, Authentication authentication) {
        String username = usuario(authentication);
        Map<String, Object> perfil = perfil(username);
        List<Map<String, Object>> cultivos = cultivosDe(username);
        List<Map<String, Object>> zonas = zonasDe(username);

        model.addAttribute("cultivos", cultivos);
        model.addAttribute("zonas", zonas);
        model.addAttribute("username", username);
        model.addAttribute("nombreUsuario", nombreMostrar(perfil, username));

        boolean agenteActivo = true;
        List<Map<String, Object>> historial;
        try {
            historial = agenteClient.obtenerHistorial();
            if (historial == null) {
                historial = List.of();
            }
        } catch (Exception e) {
            historial = List.of();
            agenteActivo = false;
        }

        Set<String> idsCultivos = cultivos.stream()
                .map(c -> texto(c.get("id")))
                .collect(Collectors.toSet());
        int alertasRiego = (int) historial.stream()
                .filter(h -> idsCultivos.contains(texto(h.get("cultivoId"))))
                .filter(h -> "Regar".equalsIgnoreCase(texto(h.get("accionSugerida"))))
                .filter(h -> !esVerdadero(h.get("ejecutada")))
                .count();

        // Lecturas analizadas del agricultor en orden cronologico: la ultima trae la recomendacion de la IA.
        List<Map<String, Object>> lecturas = historial.stream()
                .filter(h -> idsCultivos.contains(texto(h.get("cultivoId"))))
                .sorted((a, b) -> texto(a.get("fecha")).compareTo(texto(b.get("fecha"))))
                .collect(Collectors.toList());
        model.addAttribute("ultimaLectura", lecturas.isEmpty() ? null : lecturas.get(lecturas.size() - 1));
        model.addAttribute("lecturasGrafico", lecturas.subList(Math.max(0, lecturas.size() - 8), lecturas.size()));
        model.addAttribute("recomendacionesPendientes", lecturas.stream()
                .filter(h -> "PENDIENTE".equals(texto(h.get("estado"))) && !esVerdadero(h.get("ejecutada")))
                .count());
        // Ultimas 3 alertas del administrador para la lista del inicio.
        List<Map<String, Object>> alertasRecientes = List.of();
        try {
            List<Map<String, Object>> todas = alertaClient.listarParaUsuario(username);
            alertasRecientes = todas.subList(0, Math.min(3, todas.size()));
        } catch (Exception e) {
            // sin alertas: el inicio se muestra igual
        }
        model.addAttribute("alertasRecientes", alertasRecientes);
        model.addAttribute("motivosCancelacion", MOTIVOS_CANCELACION);

        model.addAttribute("alertasRiego", alertasRiego);
        model.addAttribute("agenteActivo", agenteActivo);

        Map<String, Object> zonaPrincipal = zonaSeleccionada(zonas, session);
        if (zonaPrincipal != null) {
            zonaPrincipal = new HashMap<>(zonaPrincipal);
            try {
                double lat = ((Number) zonaPrincipal.get("latitud")).doubleValue();
                double lon = ((Number) zonaPrincipal.get("longitud")).doubleValue();
                String url = String.format(Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m",
                        lat, lon);
                Map<?, ?> response = restClient.get().uri(url).retrieve().body(Map.class);
                Map<?, ?> current = response == null ? null : (Map<?, ?>) response.get("current");
                zonaPrincipal.put("temperatura", current == null ? "--" : current.get("temperature_2m"));
                zonaPrincipal.put("humedad", current == null ? "--" : current.get("relative_humidity_2m"));
            } catch (Exception e) {
                zonaPrincipal.put("temperatura", "--");
                zonaPrincipal.put("humedad", "--");
            }
            model.addAttribute("zonaPrincipal", zonaPrincipal);
            model.addAttribute("zonaLat", zonaPrincipal.get("latitud"));
            model.addAttribute("zonaLon", zonaPrincipal.get("longitud"));
            model.addAttribute("departamentoUsuario", zonaPrincipal.get("departamento"));
            model.addAttribute("provinciaUsuario", zonaPrincipal.get("provincia"));
        } else {
            model.addAttribute("zonaPrincipal", null);
        }

        return "dashboard";
    }

    @GetMapping("/cultivos/nuevo")
    public String mostrarFormularioRegistro(Model model, HttpSession session, Authentication authentication) {
        List<Map<String, Object>> zonas = zonasDe(usuario(authentication));
        if (zonas.isEmpty()) {
            return "redirect:/zonas/nuevo";
        }
        model.addAttribute("zonaActual", zonaSeleccionada(zonas, session));
        return "registro";
    }

    @PostMapping("/cultivos/nuevo")
    public String registrarCultivo(@RequestParam String nombre,
                                   @RequestParam String tipo,
                                   @RequestParam String fase,
                                   Authentication authentication,
                                   RedirectAttributes redirectAttributes) {
        try {
            cultivoClient.crearCultivo(nombre, tipo, fase, usuario(authentication));
            redirectAttributes.addFlashAttribute("exito", "Cultivo registrado correctamente.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo guardar el cultivo: " + e.getMessage());
        }
        return "redirect:/dashboard";
    }

    @GetMapping("/cultivos/{id}/lectura")
    public String mostrarFormularioLectura(@PathVariable Long id, Model model,
                                           HttpSession session, Authentication authentication) {
        try {
            Map<String, Object> cultivo = cultivoClient.obtenerCultivo(id);
            if (cultivo == null) {
                return "redirect:/dashboard";
            }
            model.addAttribute("cultivo", cultivo);
        } catch (Exception e) {
            return "redirect:/dashboard";
        }

        List<Map<String, Object>> zonas = zonasDe(usuario(authentication));
        Map<String, Object> zona = zonaSeleccionada(zonas, session);
        if (zona != null) {
            try {
                double lat = ((Number) zona.get("latitud")).doubleValue();
                double lon = ((Number) zona.get("longitud")).doubleValue();
                String url = String.format(Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m",
                        lat, lon);
                Map<?, ?> response = restClient.get().uri(url).retrieve().body(Map.class);
                Map<?, ?> current = response == null ? null : (Map<?, ?>) response.get("current");
                model.addAttribute("climaTemp", current == null ? "" : current.get("temperature_2m"));
                model.addAttribute("climaHum", current == null ? "" : current.get("relative_humidity_2m"));
                model.addAttribute("zonaClima", zona);
            } catch (Exception e) {
                model.addAttribute("zonaClima", zona);
            }
        }
        return "lectura";
    }

    @PostMapping("/cultivos/{id}/lectura")
    public String procesarLectura(@PathVariable Long id,
                                  @RequestParam String tipoCultivo,
                                  @RequestParam String faseCultivo,
                                  @RequestParam double temperatura,
                                  @RequestParam double humedadAmbiental,
                                  @RequestParam double humedadSuelo,
                                  @RequestParam int horasDesdeUltimoRiego,
                                  Model model) {
        try {
            Map<String, Object> respuesta = agenteClient.obtenerRecomendacion(
                    id, tipoCultivo, faseCultivo, temperatura, humedadAmbiental, humedadSuelo, horasDesdeUltimoRiego);
            model.addAttribute("recomendacion", respuesta);
            model.addAttribute("cultivoId", id);
            model.addAttribute("motivosCancelacion", MOTIVOS_CANCELACION);
            return "resultado";
        } catch (Exception e) {
            model.addAttribute("error", "Error al conectar con el Agente IA. Detalle: " + e.getMessage());
            try {
                model.addAttribute("cultivo", cultivoClient.obtenerCultivo(id));
            } catch (Exception ignored) {
                // Sin cultivo, la vista mostrará solo el error.
            }
            return "lectura";
        }
    }

    @PostMapping("/recomendaciones/{id}/ejecutar")
    public String ejecutarRecomendacion(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            agenteClient.marcarEjecutada(id);
            redirectAttributes.addFlashAttribute("exito", "Acción registrada. El sistema no permitirá repetirla hasta que cambien las condiciones.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo registrar la acción: " + e.getMessage());
        }
        return "redirect:/historial";
    }

    @PostMapping("/recomendaciones/{id}/rechazar")
    public String rechazarRecomendacion(@PathVariable Long id,
                                        @RequestParam String justificacion,
                                        RedirectAttributes redirectAttributes) {
        try {
            agenteClient.rechazar(id, justificacion);
            redirectAttributes.addFlashAttribute("exito",
                    "Recomendacion rechazada. Tu motivo quedo registrado para el reporte ejecutivo.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "No se pudo registrar el rechazo: " + e.getMessage());
        }
        return "redirect:/historial";
    }

    @GetMapping("/alertas")
    public String verAlertas(Model model, Authentication authentication) {
        String username = usuario(authentication);
        Map<String, Object> perfil = perfil(username);
        List<Map<String, Object>> alertas;
        try {
            alertas = alertaClient.listarParaUsuario(username);
            if (alertas == null) {
                alertas = List.of();
            }
            alertaClient.marcarLeidas(username);
        } catch (Exception e) {
            alertas = List.of();
        }
        model.addAttribute("alertas", alertas);
        model.addAttribute("alertasRecibidas", alertas.size());
        model.addAttribute("alertasAceptadas", contarEstado(alertas, "ACEPTADA"));
        model.addAttribute("alertasRechazadas", contarEstado(alertas, "RECHAZADA"));
        model.addAttribute("alertasAutomaticas", contarEstado(alertas, "AUTOMATICA"));
        model.addAttribute("motivosCancelacion", MOTIVOS_CANCELACION);
        model.addAttribute("username", username);
        model.addAttribute("nombreUsuario", nombreMostrar(perfil, username));
        return "alertas";
    }

    @PostMapping("/alertas/{id}/aceptar")
    public String aceptarAlerta(@PathVariable Long id, Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        try {
            alertaClient.responder(id, usuario(authentication), true, "");
            redirectAttributes.addFlashAttribute("exito", "Alerta aceptada. La accion fue registrada.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo aceptar la alerta: " + e.getMessage());
        }
        return "redirect:/alertas";
    }

    @PostMapping("/alertas/{id}/rechazar")
    public String rechazarAlerta(@PathVariable Long id, @RequestParam String justificacion,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        try {
            alertaClient.responder(id, usuario(authentication), false, justificacion);
            redirectAttributes.addFlashAttribute("exito",
                    "Alerta cancelada. Tu justificacion fue registrada.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo cancelar la alerta: " + e.getMessage());
        }
        return "redirect:/alertas";
    }

    @GetMapping("/historial")
    public String verHistorial(Model model, Authentication authentication) {
        String username = usuario(authentication);
        Map<String, Object> perfil = perfil(username);
        model.addAttribute("historial", historialDe(username));
        model.addAttribute("username", username);
        model.addAttribute("nombreUsuario", nombreMostrar(perfil, username));
        return "historial";
    }

    @GetMapping("/zonas")
    public String verZonas(Model model, HttpSession session, Authentication authentication) {
        List<Map<String, Object>> zonas = zonasDe(usuario(authentication));
        model.addAttribute("zonas", zonas);
        Map<String, Object> seleccionada = zonaSeleccionada(zonas, session);
        model.addAttribute("zonaSeleccionadaId", seleccionada == null ? null : seleccionada.get("id"));
        return "zonas";
    }

    @PostMapping("/zonas/seleccionar")
    public String seleccionarZona(@RequestParam Long zonaId, HttpSession session) {
        session.setAttribute("zonaSeleccionadaId", zonaId);
        return "redirect:/dashboard";
    }

    @GetMapping("/zonas/nuevo")
    public String mostrarFormularioZona(Model model) {
        model.addAttribute("provincias", com.agrolab.web_frontend.util.ArequipaProvincias.opciones());
        return "zona-form";
    }

    @PostMapping("/zonas/nuevo")
    public String registrarZona(@RequestParam String departamento,
                                @RequestParam String provincia,
                                @RequestParam double latitud,
                                @RequestParam double longitud,
                                HttpSession session,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        try {
            if (!com.agrolab.web_frontend.util.ArequipaProvincias.esValida(provincia)) {
                redirectAttributes.addFlashAttribute("error", "Selecciona una provincia valida de Arequipa.");
                return "redirect:/zonas/nuevo";
            }
            Map<String, Object> nueva = zonaClient.crearZona(
                    com.agrolab.web_frontend.util.ArequipaProvincias.DEPARTAMENTO,
                    provincia, latitud, longitud, usuario(authentication));
            if (nueva != null && nueva.get("id") != null) {
                session.setAttribute("zonaSeleccionadaId", nueva.get("id"));
            }
            redirectAttributes.addFlashAttribute("exito", "Zona registrada correctamente.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo guardar la zona: " + e.getMessage());
        }
        return "redirect:/zonas";
    }

    @PostMapping("/zonas/eliminar/{id}")
    public String eliminarZona(@PathVariable Long id, HttpSession session,
                               RedirectAttributes redirectAttributes) {
        try {
            zonaClient.eliminarZona(id);
            Object zonaActual = session.getAttribute("zonaSeleccionadaId");
            if (zonaActual != null && id.equals(Long.valueOf(zonaActual.toString()))) {
                session.removeAttribute("zonaSeleccionadaId");
            }
            redirectAttributes.addFlashAttribute("exito", "Zona eliminada.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo eliminar la zona: " + e.getMessage());
        }
        return "redirect:/zonas";
    }

    @GetMapping("/zonas/editar/{id}")
    public String mostrarFormularioEditarZona(@PathVariable Long id, Model model, Authentication authentication) {
        List<Map<String, Object>> zonas = zonasDe(usuario(authentication));
        Map<String, Object> encontrada = zonas.stream()
                .filter(z -> texto(z.get("id")).equals(texto(id)))
                .findFirst()
                .orElse(null);
        if (encontrada == null) {
            return "redirect:/zonas";
        }
        model.addAttribute("zona", encontrada);
        model.addAttribute("provincias", com.agrolab.web_frontend.util.ArequipaProvincias.opciones());
        return "zona-edit";
    }

    @PostMapping("/zonas/editar/{id}")
    public String actualizarZona(@PathVariable Long id,
                                 @RequestParam String departamento,
                                 @RequestParam String provincia,
                                 @RequestParam double latitud,
                                 @RequestParam double longitud,
                                 RedirectAttributes redirectAttributes) {
        try {
            if (!com.agrolab.web_frontend.util.ArequipaProvincias.esValida(provincia)) {
                redirectAttributes.addFlashAttribute("error", "Selecciona una provincia valida de Arequipa.");
                return "redirect:/zonas/editar/" + id;
            }
            zonaClient.actualizarZona(id, com.agrolab.web_frontend.util.ArequipaProvincias.DEPARTAMENTO,
                    provincia, latitud, longitud);
            redirectAttributes.addFlashAttribute("exito", "Zona actualizada correctamente.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo actualizar la zona: " + e.getMessage());
        }
        return "redirect:/zonas";
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private String usuario(Authentication authentication) {
        return authentication != null ? authentication.getName() : "";
    }

    private long contarEstado(List<Map<String, Object>> filas, String estado) {
        return filas.stream()
                .filter(f -> estado.equalsIgnoreCase(String.valueOf(f.get("estado"))))
                .count();
    }

    private Map<String, Object> perfil(String username) {
        try {
            Map<String, Object> usuario = usuarioClient.buscarPorUsername(username);
            return usuario != null ? usuario : Map.of();
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String nombreMostrar(Map<String, Object> perfil, String username) {
        String nombre = texto(perfil.get("nombre")).trim();
        String apellido = texto(perfil.get("apellido")).trim();
        String completo = (nombre + " " + apellido).trim();
        return completo.isEmpty() ? username : completo;
    }

    private List<Map<String, Object>> zonasDe(String username) {
        try {
            List<Map<String, Object>> zonas = zonaClient.listarZonas(username);
            return zonas != null ? zonas : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<Map<String, Object>> cultivosDe(String username) {
        try {
            List<Map<String, Object>> cultivos = cultivoClient.listarCultivos(username);
            return cultivos != null ? cultivos : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<Map<String, Object>> historialDe(String username) {
        try {
            List<Map<String, Object>> historial = agenteClient.obtenerHistorial();
            if (historial == null) {
                return List.of();
            }
            Set<String> idsCultivos = cultivosDe(username).stream()
                    .map(c -> texto(c.get("id")))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (idsCultivos.isEmpty()) {
                return List.of();
            }
            List<Map<String, Object>> filtrado = new ArrayList<>();
            for (Map<String, Object> item : historial) {
                if (idsCultivos.contains(texto(item.get("cultivoId")))) {
                    filtrado.add(item);
                }
            }
            return filtrado;
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<String, Object> zonaSeleccionada(List<Map<String, Object>> zonas, HttpSession session) {
        if (zonas == null || zonas.isEmpty()) {
            return null;
        }
        Object idSeleccionado = session.getAttribute("zonaSeleccionadaId");
        Map<String, Object> elegida = zonas.get(0);
        if (idSeleccionado != null) {
            for (Map<String, Object> zona : zonas) {
                if (texto(zona.get("id")).equals(texto(idSeleccionado))) {
                    elegida = zona;
                    break;
                }
            }
        }
        session.setAttribute("zonaSeleccionadaId", elegida.get("id"));
        return elegida;
    }

    private String texto(Object valor) {
        return valor == null ? "" : String.valueOf(valor);
    }

    private boolean esVerdadero(Object valor) {
        return valor instanceof Boolean b ? b : "true".equalsIgnoreCase(texto(valor));
    }
}
