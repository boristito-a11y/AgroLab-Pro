package com.agrolab.cultivos_service.application.service;

import com.agrolab.cultivos_service.application.port.input.AlertaGlobalUseCase;
import com.agrolab.cultivos_service.application.port.output.AlertaGlobalRepositoryPort;
import com.agrolab.cultivos_service.application.port.output.AlertaRespuestaRepositoryPort;
import com.agrolab.cultivos_service.application.port.output.UsuarioRepositoryPort;
import com.agrolab.cultivos_service.application.port.output.ZonaRepositoryPort;
import com.agrolab.cultivos_service.domain.model.AlertaGlobal;
import com.agrolab.cultivos_service.domain.model.AlertaParaUsuario;
import com.agrolab.cultivos_service.domain.model.AlertaRespuesta;
import com.agrolab.cultivos_service.domain.model.Usuario;
import com.agrolab.cultivos_service.domain.model.Zona;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class AlertaGlobalService implements AlertaGlobalUseCase {

    private static final String TODOS = "Todos";
    private static final String PENDIENTE = "PENDIENTE";
    private static final String ACEPTADA = "ACEPTADA";
    private static final String RECHAZADA = "RECHAZADA";
    private static final String AUTOMATICA = "AUTOMATICA";
    private static final DateTimeFormatter FORMATO_MES = DateTimeFormatter.ofPattern("yyyy-MM");

    private final AlertaGlobalRepositoryPort repository;
    private final AlertaRespuestaRepositoryPort respuestaRepository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final ZonaRepositoryPort zonaRepository;

    public AlertaGlobalService(AlertaGlobalRepositoryPort repository,
                               AlertaRespuestaRepositoryPort respuestaRepository,
                               UsuarioRepositoryPort usuarioRepository,
                               ZonaRepositoryPort zonaRepository) {
        this.repository = repository;
        this.respuestaRepository = respuestaRepository;
        this.usuarioRepository = usuarioRepository;
        this.zonaRepository = zonaRepository;
    }

    @Override
    public List<AlertaGlobal> listar() {
        procesarVencidas();
        return repository.findAll();
    }

    @Override
    public AlertaGlobal crear(String mensaje, String provincia, String accion, String motivo) {
        String provinciaFinal = (provincia == null || provincia.isBlank()) ? TODOS : provincia.trim();
        AlertaGlobal nueva = new AlertaGlobal(null, mensaje, "Arequipa", provinciaFinal,
                accion, motivo, LocalDateTime.now());
        AlertaGlobal guardada = repository.save(nueva);

        // Crear la respuesta pendiente de cada agricultor que pertenece a la provincia.
        Map<String, String> provinciaPorUsuario = primeraProvinciaPorUsuario();
        for (Usuario usuario : usuarioRepository.findAll()) {
            String provinciaUsuario = provinciaPorUsuario.get(usuario.username());
            // Solo reciben alertas los agricultores que tienen una zona registrada.
            if (provinciaUsuario == null || provinciaUsuario.isBlank()) {
                continue;
            }
            boolean aplica = TODOS.equalsIgnoreCase(provinciaFinal)
                    || provinciaUsuario.equalsIgnoreCase(provinciaFinal);
            if (!aplica) {
                continue;
            }
            respuestaRepository.save(new AlertaRespuesta(null, guardada.id(), usuario.username(),
                    provinciaUsuario, PENDIENTE, false, null,
                    LocalDateTime.now().plusMinutes(1), null));
        }
        return guardada;
    }

    @Override
    public List<AlertaParaUsuario> listarParaUsuario(String usuario) {
        procesarVencidas();
        Set<String> provincias = provinciasDe(usuario);
        List<AlertaParaUsuario> resultado = new ArrayList<>();

        for (AlertaGlobal alerta : repository.findAll()) {
            boolean aplica = TODOS.equalsIgnoreCase(alerta.provincia())
                    || provincias.stream().anyMatch(p -> p.equalsIgnoreCase(alerta.provincia()));
            if (!aplica) {
                continue;
            }

            AlertaRespuesta respuesta = respuestaRepository
                    .findByAlertaIdAndUsuario(alerta.id(), usuario)
                    .orElseGet(() -> respuestaRepository.save(new AlertaRespuesta(
                            null, alerta.id(), usuario,
                            provincias.stream().findFirst().orElse(alerta.provincia()),
                            PENDIENTE, false, null, LocalDateTime.now().plusMinutes(1), null)));

            resultado.add(new AlertaParaUsuario(
                    alerta.id(), alerta.mensaje(), alerta.provincia(), alerta.accion(),
                    alerta.motivo(), alerta.fecha(), respuesta.estado(), respuesta.leida(),
                    respuesta.justificacion(), respuesta.fechaLimite(), respuesta.fechaRespuesta()));
        }

        resultado.sort(Comparator.comparing(AlertaParaUsuario::fecha,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return resultado;
    }

    @Override
    public void marcarLeidas(String usuario) {
        for (AlertaRespuesta respuesta : respuestaRepository.findByUsuario(usuario)) {
            if (!respuesta.leida()) {
                respuestaRepository.save(new AlertaRespuesta(respuesta.id(), respuesta.alertaId(),
                        respuesta.usuario(), respuesta.provincia(), respuesta.estado(), true,
                        respuesta.justificacion(), respuesta.fechaLimite(), respuesta.fechaRespuesta()));
            }
        }
    }

    @Override
    public AlertaParaUsuario responder(Long alertaId, String usuario, boolean aceptada, String justificacion) {
        AlertaRespuesta respuesta = respuestaRepository.findByAlertaIdAndUsuario(alertaId, usuario)
                .orElseThrow(() -> new IllegalArgumentException("No se encontro la alerta para este agricultor."));

        // El limite de 1 minuto se respeta aunque el scheduler todavia no haya
        // ejecutado su barrido periodico.
        if (PENDIENTE.equals(respuesta.estado()) && respuesta.fechaLimite() != null
                && LocalDateTime.now().isAfter(respuesta.fechaLimite())) {
            procesarVencidas();
            return construirVista(respuestaRepository.findByAlertaIdAndUsuario(alertaId, usuario)
                    .orElse(respuesta));
        }

        if (!PENDIENTE.equals(respuesta.estado())) {
            return construirVista(respuesta);
        }
        if (!aceptada && (justificacion == null || justificacion.isBlank())) {
            throw new IllegalArgumentException("Para cancelar la alerta debes indicar el motivo.");
        }

        String estado = aceptada ? ACEPTADA : RECHAZADA;
        AlertaRespuesta actualizada = respuestaRepository.save(new AlertaRespuesta(
                respuesta.id(), respuesta.alertaId(), respuesta.usuario(), respuesta.provincia(),
                estado, true, aceptada ? null : justificacion.trim(),
                respuesta.fechaLimite(), LocalDateTime.now()));
        return construirVista(actualizada);
    }

    @Override
    public Map<String, Object> estadisticas() {
        return estadisticas(null);
    }

    @Override
    public Map<String, Object> estadisticas(String mes) {
        procesarVencidas();
        Map<Long, AlertaGlobal> alertasPorId = new LinkedHashMap<>();
        for (AlertaGlobal alerta : repository.findAll()) {
            alertasPorId.put(alerta.id(), alerta);
        }
        List<AlertaRespuesta> respuestas = respuestaRepository.findAll();
        if (mes != null && !mes.isBlank()) {
            respuestas = respuestas.stream()
                    .filter(r -> {
                        AlertaGlobal alerta = alertasPorId.get(r.alertaId());
                        return alerta != null && alerta.fecha() != null
                                && mes.equals(alerta.fecha().format(FORMATO_MES));
                    })
                    .toList();
        }

        Map<String, Map<String, Object>> provincias = new TreeMap<>();
        for (AlertaRespuesta r : respuestas) {
            String provincia = r.provincia() == null || r.provincia().isBlank() ? "Sin provincia" : r.provincia();
            Map<String, Object> fila = provincias.computeIfAbsent(provincia, k -> {
                Map<String, Object> nueva = new LinkedHashMap<>();
                nueva.put("provincia", k);
                nueva.put("enviadas", 0L);
                nueva.put("leidas", 0L);
                nueva.put("aceptadas", 0L);
                nueva.put("rechazadas", 0L);
                nueva.put("automaticas", 0L);
                nueva.put("pendientes", 0L);
                nueva.put("noEjecutadas", 0L);
                return nueva;
            });
            incrementar(fila, "enviadas");
            if (r.leida()) {
                incrementar(fila, "leidas");
            }
            switch (r.estado()) {
                case ACEPTADA -> incrementar(fila, "aceptadas");
                case RECHAZADA -> incrementar(fila, "rechazadas");
                case AUTOMATICA -> incrementar(fila, "automaticas");
                default -> incrementar(fila, "pendientes");
            }
            if (RECHAZADA.equals(r.estado()) || PENDIENTE.equals(r.estado())) {
                incrementar(fila, "noEjecutadas");
            }
        }

        // Motivos de rechazo agrupados por provincia y accion.
        Map<String, Map<String, Object>> motivos = new LinkedHashMap<>();
        for (AlertaRespuesta r : respuestas) {
            if (!RECHAZADA.equals(r.estado())) {
                continue;
            }
            AlertaGlobal alerta = alertasPorId.get(r.alertaId());
            String provincia = r.provincia() == null ? "Sin provincia" : r.provincia();
            String accion = alerta == null ? "" : alerta.accion();
            String justificacion = r.justificacion() == null ? "" : r.justificacion();
            String clave = provincia + "|" + accion + "|" + justificacion;
            Map<String, Object> fila = motivos.computeIfAbsent(clave, k -> {
                Map<String, Object> nueva = new LinkedHashMap<>();
                nueva.put("provincia", provincia);
                nueva.put("accion", accion);
                nueva.put("justificacion", justificacion);
                nueva.put("cantidad", 0L);
                return nueva;
            });
            incrementar(fila, "cantidad");
        }

        long totalEnviadas = respuestas.size();
        long totalLeidas = respuestas.stream().filter(AlertaRespuesta::leida).count();
        long totalAceptadas = respuestas.stream().filter(r -> ACEPTADA.equals(r.estado())).count();
        long totalRechazadas = respuestas.stream().filter(r -> RECHAZADA.equals(r.estado())).count();
        long totalAutomaticas = respuestas.stream().filter(r -> AUTOMATICA.equals(r.estado())).count();
        long totalPendientes = respuestas.stream().filter(r -> PENDIENTE.equals(r.estado())).count();

        Map<String, Object> totales = new LinkedHashMap<>();
        totales.put("enviadas", totalEnviadas);
        totales.put("leidas", totalLeidas);
        totales.put("aceptadas", totalAceptadas);
        totales.put("rechazadas", totalRechazadas);
        totales.put("automaticas", totalAutomaticas);
        totales.put("pendientes", totalPendientes);
        totales.put("noEjecutadas", totalRechazadas + totalPendientes);

        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("provincias", provincias);
        resultado.put("motivos", new ArrayList<>(motivos.values()));
        resultado.put("totales", totales);
        return resultado;
    }

    @Override
    public List<Map<String, Object>> historialUsuario(String usuario) {
        Map<Long, AlertaGlobal> alertasPorId = new LinkedHashMap<>();
        for (AlertaGlobal alerta : repository.findAll()) {
            alertasPorId.put(alerta.id(), alerta);
        }
        List<Map<String, Object>> historial = new ArrayList<>();
        for (AlertaRespuesta r : respuestaRepository.findByUsuario(usuario)) {
            AlertaGlobal alerta = alertasPorId.get(r.alertaId());
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("alertaId", r.alertaId());
            fila.put("mensaje", alerta == null ? "" : alerta.mensaje());
            fila.put("accion", alerta == null ? "" : alerta.accion());
            fila.put("motivo", alerta == null ? "" : alerta.motivo());
            fila.put("provincia", r.provincia());
            fila.put("estado", r.estado());
            fila.put("leida", r.leida());
            fila.put("justificacion", r.justificacion());
            fila.put("fecha", alerta == null ? null : alerta.fecha());
            fila.put("fechaRespuesta", r.fechaRespuesta());
            historial.add(fila);
        }
        historial.sort((a, b) -> String.valueOf(b.get("fecha")).compareTo(String.valueOf(a.get("fecha"))));
        return historial;
    }

    @Override
    @Scheduled(fixedDelay = 10000)
    public void procesarVencidas() {
        LocalDateTime ahora = LocalDateTime.now();
        for (AlertaRespuesta r : respuestaRepository.findAll()) {
            if (PENDIENTE.equals(r.estado()) && r.fechaLimite() != null && ahora.isAfter(r.fechaLimite())) {
                respuestaRepository.save(new AlertaRespuesta(r.id(), r.alertaId(), r.usuario(),
                        r.provincia(), AUTOMATICA, true, "Sin respuesta en 1 minuto: ejecutada automaticamente.",
                        r.fechaLimite(), ahora));
            }
        }
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private Map<String, String> primeraProvinciaPorUsuario() {
        Map<String, String> provincias = new LinkedHashMap<>();
        for (Zona zona : zonaRepository.findAll()) {
            if (zona.usuario() == null || zona.usuario().isBlank()) {
                continue;
            }
            provincias.putIfAbsent(zona.usuario(), zona.provincia());
        }
        return provincias;
    }

    private Set<String> provinciasDe(String usuario) {
        Set<String> provincias = new LinkedHashSet<>();
        for (Zona zona : zonaRepository.findByUsuario(usuario)) {
            if (zona.provincia() != null && !zona.provincia().isBlank()) {
                provincias.add(zona.provincia());
            }
        }
        return provincias;
    }

    private AlertaParaUsuario construirVista(AlertaRespuesta respuesta) {
        AlertaGlobal alerta = repository.findAll().stream()
                .filter(a -> a.id().equals(respuesta.alertaId()))
                .findFirst()
                .orElse(new AlertaGlobal(respuesta.alertaId(), "", "Arequipa", respuesta.provincia(),
                        "", "", null));
        return new AlertaParaUsuario(alerta.id(), alerta.mensaje(), alerta.provincia(), alerta.accion(),
                alerta.motivo(), alerta.fecha(), respuesta.estado(), respuesta.leida(),
                respuesta.justificacion(), respuesta.fechaLimite(), respuesta.fechaRespuesta());
    }

    private void incrementar(Map<String, Object> fila, String clave) {
        Object valor = fila.get(clave);
        long actual = valor instanceof Number n ? n.longValue() : 0L;
        fila.put(clave, actual + 1L);
    }
}
