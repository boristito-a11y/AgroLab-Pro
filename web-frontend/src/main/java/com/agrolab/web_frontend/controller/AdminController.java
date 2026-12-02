package com.agrolab.web_frontend.controller;

import com.agrolab.web_frontend.client.AgenteClient;
import com.agrolab.web_frontend.client.AlertaClient;
import com.agrolab.web_frontend.client.ClimaClient;
import com.agrolab.web_frontend.client.CultivoClient;
import com.agrolab.web_frontend.client.UsuarioClient;
import com.agrolab.web_frontend.client.ZonaClient;
import com.agrolab.web_frontend.util.ArequipaProvincias;
import com.agrolab.web_frontend.util.ReportChartGenerator;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.awt.Color;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {


    private static final List<String> PROVINCIAS = ArequipaProvincias.NOMBRES;
    private static final List<String> ACCIONES_ALERTA = List.of("Regar", "Tapar", "Ventilar");

    private final UsuarioClient usuarioClient;
    private final AlertaClient alertaClient;
    private final ZonaClient zonaClient;
    private final CultivoClient cultivoClient;
    private final AgenteClient agenteClient;
    private final ClimaClient climaClient;

    public AdminController(UsuarioClient usuarioClient,
                           AlertaClient alertaClient,
                           ZonaClient zonaClient,
                           CultivoClient cultivoClient,
                           AgenteClient agenteClient,
                           ClimaClient climaClient) {
        this.usuarioClient = usuarioClient;
        this.alertaClient = alertaClient;
        this.zonaClient = zonaClient;
        this.cultivoClient = cultivoClient;
        this.agenteClient = agenteClient;
        this.climaClient = climaClient;
    }

    // ------------------------------------------------------------------
    // Dashboard
    // ------------------------------------------------------------------

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<Map<String, Object>> usuarios = listaSegura(usuarioClient::listarUsuarios);
        List<Map<String, Object>> zonas = listaSegura(zonaClient::listarZonas);
        List<Map<String, Object>> cultivos = listaSegura(cultivoClient::listarCultivos);

        Map<String, String> provinciaPorUsuario = primeraProvinciaPorUsuario(zonas);
        Map<String, Long> cultivosPorProvincia = provinciasEnCero();
        for (Map<String, Object> cultivo : cultivos) {
            String provincia = provinciaPorUsuario.get(texto(cultivo.get("usuario")));
            if (provincia != null) {
                cultivosPorProvincia.merge(provincia, 1L, Long::sum);
            }
        }

        Map<String, Object> estadisticas = estadisticasAlertas();
        Map<String, Map<String, Object>> alertasProvincias = provinciasDe(estadisticas);
        Map<String, Long> alertasRechazadasPorProvincia = provinciasEnCero();
        long totalAlertasRechazadas = 0;
        for (String provincia : PROVINCIAS) {
            Map<String, Object> fila = alertasProvincias.get(provincia);
            long rechazadas = fila == null ? 0 : numero(fila.get("rechazadas"));
            alertasRechazadasPorProvincia.put(provincia, rechazadas);
            totalAlertasRechazadas += rechazadas;
        }
        Map<String, Object> totales = totalesDe(estadisticas);

        model.addAttribute("totalAgricultores", usuarios.size());
        model.addAttribute("totalCultivos", cultivos.size());
        model.addAttribute("alertasRechazadas", totalAlertasRechazadas);
        model.addAttribute("totalAlertasEnviadas", numero(totales.get("enviadas")));
        model.addAttribute("totalAlertasRechazadas", numero(totales.get("rechazadas")));
        model.addAttribute("totalAlertasAutomaticas", numero(totales.get("automaticas")));
        model.addAttribute("provincias", PROVINCIAS);
        model.addAttribute("cultivosPorProvincia", cultivosPorProvincia);
        model.addAttribute("alertasRechazadasPorProvincia", alertasRechazadasPorProvincia);
        List<Map<String, Object>> alertasEnviadas = listaSegura(alertaClient::listarAlertas);
        model.addAttribute("ultimasAlertas", alertasEnviadas.subList(0, Math.min(5, alertasEnviadas.size())));
        return "admin-dashboard";
    }

    // ------------------------------------------------------------------
    // Simulador de clima (solo para pruebas y exposicion)
    // ------------------------------------------------------------------

    @GetMapping("/simulador")
    public String simulador(Model model) {
        model.addAttribute("provincias", PROVINCIAS);
        model.addAttribute("simulados", climaClient.simulados());
        return "admin-simulador";
    }

    @PostMapping("/simulador")
    public ResponseEntity<Void> simularClima(@RequestParam String provincia, @RequestParam double temperatura,
                                             @RequestParam int humedad) {
        if (!PROVINCIAS.contains(provincia) || !(temperatura >= -30 && temperatura <= 60) || humedad < 0 || humedad > 100) {
            return ResponseEntity.badRequest().build();
        }
        climaClient.simular(provincia, temperatura, humedad);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/simulador/real")
    public ResponseEntity<Void> usarClimaReal(@RequestParam String provincia) {
        climaClient.usarReal(provincia);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Agricultores
    // ------------------------------------------------------------------

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        List<Map<String, Object>> usuarios = new ArrayList<>();
        for (Map<String, Object> usuario : listaSegura(usuarioClient::listarUsuarios)) {
            usuarios.add(sinCredencial(usuario));
        }
        model.addAttribute("usuarios", usuarios);
        return "admin-usuarios";
    }

    @GetMapping("/usuarios/{id}")
    public String perfilUsuario(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Map<String, Object> usuario = buscarUsuario(id);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontro el agricultor solicitado.");
            return "redirect:/admin/usuarios";
        }

        String username = texto(usuario.get("username"));
        List<Map<String, Object>> zonas = zonasDe(username);
        List<Map<String, Object>> cultivos = cultivosDe(username);
        List<Map<String, Object>> historial = historialDe(username);
        List<Map<String, Object>> alertas = alertasDe(username);

        long recTotales = historial.size();
        long recAceptadas = contarEstado(historial, "EJECUTADA");
        long recRechazadas = recTotales - recAceptadas;

        long alertasTotales = alertas.size();
        long alertasAceptadas = contarEstado(alertas, "ACEPTADA");
        long alertasRechazadas = contarEstado(alertas, "RECHAZADA");
        long alertasAutomaticas = contarEstado(alertas, "AUTOMATICA");
        long alertasPendientes = contarEstado(alertas, "PENDIENTE");

        List<Map<String, Object>> razonesCancelacion = new ArrayList<>();
        for (Map<String, Object> alerta : alertas) {
            if ("RECHAZADA".equalsIgnoreCase(texto(alerta.get("estado")))
                    && !texto(alerta.get("justificacion")).isBlank()) {
                Map<String, Object> razon = new LinkedHashMap<>();
                razon.put("accion", texto(alerta.get("accion")));
                razon.put("justificacion", texto(alerta.get("justificacion")));
                razon.put("fecha", alerta.get("fechaRespuesta"));
                razonesCancelacion.add(razon);
            }
        }

        String provincia = zonas.stream()
                .map(z -> texto(z.get("provincia")))
                .filter(p -> !p.isBlank())
                .findFirst()
                .orElse("Sin zona registrada");

        // El modelo actual no guarda zonaId en el cultivo: se muestra la relacion
        // con la zona principal del agricultor y se deja constancia en la vista.
        List<Map<String, Object>> zonasConCultivos = new ArrayList<>();
        for (int i = 0; i < zonas.size(); i++) {
            Map<String, Object> fila = new LinkedHashMap<>(zonas.get(i));
            fila.put("cultivos", i == 0 ? cultivos : List.of());
            zonasConCultivos.add(fila);
        }
        if (zonas.isEmpty() && !cultivos.isEmpty()) {
            Map<String, Object> sinZona = new LinkedHashMap<>();
            sinZona.put("id", "");
            sinZona.put("provincia", "Sin zona registrada");
            sinZona.put("departamento", "Arequipa");
            sinZona.put("latitud", null);
            sinZona.put("longitud", null);
            sinZona.put("cultivos", cultivos);
            zonasConCultivos.add(sinZona);
        }

        model.addAttribute("usuario", sinCredencial(usuario));
        model.addAttribute("provincia", provincia);
        model.addAttribute("zonas", zonas);
        model.addAttribute("zonasConCultivos", zonasConCultivos);
        model.addAttribute("cultivos", cultivos);
        model.addAttribute("historial", historial);
        model.addAttribute("alertas", alertas);
        model.addAttribute("recTotales", recTotales);
        model.addAttribute("recAceptadas", recAceptadas);
        model.addAttribute("recRechazadas", recRechazadas);
        model.addAttribute("alertasTotales", alertasTotales);
        model.addAttribute("alertasAceptadas", alertasAceptadas);
        model.addAttribute("alertasRechazadas", alertasRechazadas);
        model.addAttribute("alertasAutomaticas", alertasAutomaticas);
        model.addAttribute("alertasPendientes", alertasPendientes);
        model.addAttribute("razonesCancelacion", razonesCancelacion);
        return "admin-usuario-perfil";
    }

    @GetMapping("/usuarios/nuevo")
    public String formUsuario() {
        return "admin-usuario-form";
    }

    @GetMapping("/usuarios/editar/{id}")
    public String formEditarUsuario(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Map<String, Object> usuario = buscarUsuario(id);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontro el agricultor solicitado.");
            return "redirect:/admin/usuarios";
        }
        model.addAttribute("usuario", usuario);
        return "admin-usuario-form";
    }

    @PostMapping("/usuarios/editar/{id}")
    public String actualizarUsuario(@PathVariable Long id,
                                    @RequestParam String nombre, @RequestParam String apellido,
                                    @RequestParam String dni, @RequestParam String celular,
                                    @RequestParam String correo,
                                    RedirectAttributes redirectAttributes) {
        try {
            Map<String, Object> body = Map.of(
                    "nombre", nombre.trim(),
                    "apellido", apellido.trim(),
                    "dni", dni.trim(),
                    "celular", celular.trim(),
                    "correo", correo.trim()
            );
            usuarioClient.actualizarUsuario(id, body);
            redirectAttributes.addFlashAttribute("exito", "Datos del agricultor actualizados correctamente.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudieron actualizar los datos: " + e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/nuevo")
    public String crearUsuario(@RequestParam String nombre, @RequestParam String apellido,
                               @RequestParam String dni, @RequestParam String celular,
                               @RequestParam String correo, @RequestParam String password,
                               RedirectAttributes redirectAttributes) {
        if (password.isBlank() || password.length() < 8) {
            redirectAttributes.addFlashAttribute("error", "La contraseña debe tener al menos 8 caracteres.");
            return "redirect:/admin/usuarios/nuevo";
        }
        try {
            List<Map<String, Object>> existentes = listaSegura(usuarioClient::listarUsuarios);
            Set<String> usernames = existentes.stream()
                    .map(u -> texto(u.get("username")).toLowerCase(Locale.ROOT))
                    .collect(Collectors.toSet());

            String username = generarUsername(nombre, apellido, usernames);

            Map<String, Object> body = Map.of(
                    "nombre", nombre.trim(),
                    "apellido", apellido.trim(),
                    "dni", dni.trim(),
                    "celular", celular.trim(),
                    "correo", correo.trim(),
                    "username", username,
                    "password", password
            );
            usuarioClient.crearUsuario(body);
            redirectAttributes.addFlashAttribute("exito",
                    "Agricultor registrado correctamente. Su usuario es: " + username
                            + " (entra con la contraseña que acabas de crear).");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "No se pudo registrar al agricultor (el usuario ya existe?): " + e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/eliminar/{id}")
    public String eliminarUsuario(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            usuarioClient.eliminarUsuario(id);
            redirectAttributes.addFlashAttribute("exito", "Agricultor eliminado correctamente.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo eliminar al agricultor: " + e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    // ------------------------------------------------------------------
    // Alertas
    // ------------------------------------------------------------------

    @GetMapping("/alertas")
    public String alertas(Model model) {
        List<Map<String, Object>> alertas = listaSegura(alertaClient::listarAlertas);
        Map<String, Object> estadisticas = estadisticasAlertas();
        Map<String, Map<String, Object>> porProvincia = provinciasDe(estadisticas);

        List<Map<String, Object>> filas = new ArrayList<>();
        for (String provincia : PROVINCIAS) {
            Map<String, Object> fila = porProvincia.get(provincia);
            filas.add(fila != null ? fila : filaVacia(provincia));
        }

        model.addAttribute("alertas", alertas);
        model.addAttribute("totalAlertas", alertas.size());
        model.addAttribute("provincias", PROVINCIAS);
        model.addAttribute("acciones", ACCIONES_ALERTA);
        model.addAttribute("filasAlertas", filas);
        model.addAttribute("motivos", motivosDe(estadisticas));
        model.addAttribute("totales", totalesDe(estadisticas));
        return "admin-alertas";
    }

    @PostMapping("/alertas/nueva")
    public String crearAlerta(@RequestParam String mensaje,
                              @RequestParam String provincia,
                              @RequestParam String accion,
                              @RequestParam String motivo,
                              RedirectAttributes redirectAttributes) {
        try {
            alertaClient.crearAlerta(mensaje, provincia, accion, motivo);
            redirectAttributes.addFlashAttribute("exito",
                    "Alerta enviada a " + ("Todos".equalsIgnoreCase(provincia) ? "todas las provincias" : provincia)
                            + ". Los agricultores tienen 1 minuto para aceptar o cancelar.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "No se pudo enviar la alerta: " + e.getMessage());
        }
        return "redirect:/admin/alertas";
    }

    // ------------------------------------------------------------------
    // Reportes
    // ------------------------------------------------------------------

    @GetMapping("/reportes")
    public String verReportes(@RequestParam(required = false) String mes, Model model) {
        String mesSeleccionado = mesValido(mes);
        Reporte reporte = calcularReporte(mesSeleccionado);
        model.addAttribute("mesSeleccionado", mesSeleccionado);
        model.addAttribute("etiquetaMes", etiquetaMes(mesSeleccionado));
        model.addAttribute("mesesDisponibles", mesesDisponibles());
        model.addAttribute("version", System.currentTimeMillis());
        model.addAttribute("recomendacionCultivos", reporte.recomendacionCultivos);
        model.addAttribute("recomendacionAlertas", reporte.recomendacionAlertas);
        model.addAttribute("recomendacionIA", reporte.recomendacionIA);
        model.addAttribute("totalCultivos", reporte.totalCultivos);
        model.addAttribute("provincias", PROVINCIAS);
        return "admin-reportes";
    }

    @PostMapping("/reportes/analizar")
    public String analizarReporte(@RequestParam(required = false) String mes,
                                  RedirectAttributes redirectAttributes) {
        String mesSeleccionado = mesValido(mes);
        redirectAttributes.addFlashAttribute("exito",
                "Análisis actualizado para " + etiquetaMes(mesSeleccionado) + ".");
        return "redirect:/admin/reportes?mes=" + mesSeleccionado;
    }

    @GetMapping("/reportes/descargar")
    public void descargarReporte(HttpServletResponse response, @RequestParam(required = false) String mes) {
        escribirReporte(response, false, mesValido(mes));
    }

    @GetMapping("/reportes/ver")
    public void verReporte(HttpServletResponse response, @RequestParam(required = false) String mes) {
        escribirReporte(response, true, mesValido(mes));
    }

    // ------------------------------------------------------------------
    // Generacion de credenciales
    // ------------------------------------------------------------------

    private String generarUsername(String nombre, String apellido, Set<String> existentes) {
        String base = normalizar(primerToken(nombre)) + normalizar(primerToken(apellido));
        if (base.isBlank()) {
            base = "agricultor";
        }
        if (base.length() > 30) {
            base = base.substring(0, 30);
        }
        String candidato = base;
        int sufijo = 2;
        while (existentes.contains(candidato) || "admin".equalsIgnoreCase(candidato)) {
            candidato = base + sufijo++;
        }
        return candidato;
    }


    private String primerToken(String valor) {
        if (valor == null) {
            return "";
        }
        String limpio = valor.trim();
        if (limpio.isEmpty()) {
            return "";
        }
        return limpio.split("\\s+")[0];
    }

    private String normalizar(String valor) {
        if (valor == null) {
            return "";
        }
        String sinAcentos = Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    // ------------------------------------------------------------------
    // Reporte PDF
    // ------------------------------------------------------------------

    private void escribirReporte(HttpServletResponse response, boolean inline, String mes) {
        try {
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition",
                    (inline ? "inline" : "attachment") + "; filename=reporte_agrosavia_" + mes + ".pdf");
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            response.setHeader("Pragma", "no-cache");

            Reporte reporte = calcularReporte(mes);

            Document document = new Document(PageSize.A4, 36, 36, 42, 42);
            PdfWriter.getInstance(document, response.getOutputStream());
            document.open();

            Font titulo = new Font(Font.HELVETICA, 23, Font.BOLD, new Color(25, 135, 84));
            Font subtitulo = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(90, 90, 90));
            Font seccion = new Font(Font.HELVETICA, 14, Font.BOLD, new Color(33, 37, 41));
            Font normal = new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(33, 37, 41));
            Font cabecera = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            Font letraLogo = new Font(Font.HELVETICA, 24, Font.BOLD, Color.WHITE);

            PdfPTable logo = new PdfPTable(new float[]{0.7f, 5f});
            logo.setWidthPercentage(42);
            logo.setHorizontalAlignment(Element.ALIGN_LEFT);
            PdfPCell simbolo = new PdfPCell(new Phrase("A", letraLogo));
            simbolo.setBackgroundColor(new Color(25, 135, 84));
            simbolo.setBorder(0);
            simbolo.setPadding(8);
            simbolo.setHorizontalAlignment(Element.ALIGN_CENTER);
            logo.addCell(simbolo);
            PdfPCell nombre = new PdfPCell(new Phrase("AgroSavia", titulo));
            nombre.setBorder(0);
            nombre.setPaddingLeft(8);
            logo.addCell(nombre);
            document.add(logo);

            Paragraph descripcion = new Paragraph(
                    "Reporte ejecutivo mensual del sistema de monitoreo agricola inteligente", subtitulo);
            descripcion.setAlignment(Element.ALIGN_CENTER);
            document.add(descripcion);

            Paragraph periodo = new Paragraph("Periodo: " + reporte.etiquetaMes + " · Region Arequipa", subtitulo);
            periodo.setAlignment(Element.ALIGN_CENTER);
            document.add(periodo);

            Paragraph fecha = new Paragraph(
                    "Generado el " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                    subtitulo);
            fecha.setAlignment(Element.ALIGN_CENTER);
            document.add(fecha);
            document.add(new Paragraph(" "));

            // 1. Cultivos
            document.add(new Paragraph("1. Cultivos por provincia", seccion));
            document.add(new Paragraph("Inventario vigente de cultivos en las 8 provincias de Arequipa.", normal));
            document.add(new Paragraph(" "));
            document.add(imagen(ReportChartGenerator.pastel(reporte.cultivosPorProvincia), 500, 265));
            document.add(new Paragraph(" "));
            document.add(tablaCultivos(reporte, normal, cabecera));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Recomendacion del Agente IA - Cultivos", seccion));
            document.add(new Paragraph(reporte.recomendacionCultivos, normal));
            document.newPage();

            // 2. Alertas del administrador
            document.add(new Paragraph("2. Alertas del administrador por provincia", seccion));
            document.add(new Paragraph("Resultado de las alertas enviadas: aceptadas, rechazadas y ejecutadas automaticamente.", normal));
            document.add(new Paragraph(" "));
            document.add(imagen(ReportChartGenerator.barras(
                    "Alertas por provincia y resultado",
                    provinciasConDatos(reporte.alertas, "enviadas"),
                    seriesAlertas(reporte.alertas, "enviadas", "aceptadas", "rechazadas", "automaticas"),
                    true), 500, 263));
            document.add(new Paragraph(" "));
            document.add(tablaAlertas(reporte, normal, cabecera));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Recomendacion del Agente IA - Alertas", seccion));
            document.add(new Paragraph(reporte.recomendacionAlertas, normal));
            document.newPage();

            // 3. Recomendaciones del Agente IA
            document.add(new Paragraph("3. Recomendaciones del Agente IA por provincia", seccion));
            document.add(new Paragraph("Recomendaciones generadas y su resultado: aceptadas o rechazadas.", normal));
            document.add(new Paragraph(" "));
            document.add(tablaRecomendaciones(reporte, normal, cabecera));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Recomendacion del Agente IA - Recomendaciones", seccion));
            document.add(new Paragraph(reporte.recomendacionIA, normal));
            document.newPage();

            if (!reporte.motivos.isEmpty()) {
                document.add(new Paragraph("Anexo. Motivos de rechazo registrados", seccion));
                PdfPTable motivos = new PdfPTable(new float[]{2.2f, 2.2f, 6f, 1.4f});
                motivos.setWidthPercentage(100);
                encabezados(motivos, cabecera, "Provincia", "Accion", "Motivo indicado por el agricultor", "Veces");
                for (Map<String, Object> motivo : reporte.motivos) {
                    celda(motivos, texto(motivo.get("provincia")), normal, false);
                    celda(motivos, texto(motivo.get("accion")), normal, false);
                    celda(motivos, texto(motivo.get("justificacion")), normal, false);
                    celda(motivos, texto(motivo.get("cantidad")), normal, false);
                }
                document.add(motivos);
                document.add(new Paragraph(" "));
            }

            Paragraph pie = new Paragraph("AgroSavia - Reporte mensual " + reporte.etiquetaMes + ".", subtitulo);
            pie.setAlignment(Element.ALIGN_CENTER);
            document.add(pie);

            document.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private com.lowagie.text.Image imagen(byte[] bytes, float ancho, float alto) {
        try {
            com.lowagie.text.Image imagen = com.lowagie.text.Image.getInstance(bytes);
            imagen.scaleToFit(ancho, alto);
            return imagen;
        } catch (Exception e) {
            return null;
        }
    }

    private PdfPTable tablaCultivos(Reporte reporte, Font normal, Font cabecera) {
        PdfPTable tabla = new PdfPTable(new float[]{3f, 2f, 2f});
        tabla.setWidthPercentage(70);
        tabla.setHorizontalAlignment(Element.ALIGN_LEFT);
        encabezados(tabla, cabecera, "Provincia", "Cantidad de cultivos", "Porcentaje");
        for (Map<String, Object> fila : reporte.tablaCultivos) {
            celda(tabla, texto(fila.get("provincia")), normal, false);
            celda(tabla, texto(fila.get("cantidad")), normal, false);
            celda(tabla, texto(fila.get("porcentaje")) + " %", normal, false);
        }
        return tabla;
    }

    private PdfPTable tablaAlertas(Reporte reporte, Font normal, Font cabecera) {
        PdfPTable tabla = new PdfPTable(new float[]{2.6f, 1.6f, 1.6f, 1.6f, 1.6f});
        tabla.setWidthPercentage(100);
        encabezados(tabla, cabecera, "Provincia", "Enviadas", "Aceptadas", "Rechazadas", "Auto");
        for (String provincia : PROVINCIAS) {
            Map<String, Long> fila = reporte.alertas.get(provincia);
            celda(tabla, provincia, normal, false);
            celda(tabla, String.valueOf(valor(fila, "enviadas")), normal, false);
            celda(tabla, String.valueOf(valor(fila, "aceptadas")), normal, false);
            celda(tabla, String.valueOf(valor(fila, "rechazadas")), normal, false);
            celda(tabla, String.valueOf(valor(fila, "automaticas")), normal, false);
        }
        return tabla;
    }

    private PdfPTable tablaRecomendaciones(Reporte reporte, Font normal, Font cabecera) {
        PdfPTable tabla = new PdfPTable(new float[]{2.4f, 1.4f, 1.4f, 1.4f});
        tabla.setWidthPercentage(100);
        encabezados(tabla, cabecera, "Provincia", "Generadas", "Aceptadas", "Rechazadas");
        for (String provincia : PROVINCIAS) {
            Map<String, Long> fila = reporte.recomendaciones.get(provincia);
            celda(tabla, provincia, normal, false);
            celda(tabla, String.valueOf(valor(fila, "generadas")), normal, false);
            celda(tabla, String.valueOf(valor(fila, "aceptadas")), normal, false);
            celda(tabla, String.valueOf(valor(fila, "rechazadas")), normal, false);
        }
        return tabla;
    }

    private void encabezados(PdfPTable tabla, Font cabecera, String... titulos) {
        for (String titulo : titulos) {
            PdfPCell celda = new PdfPCell(new Phrase(titulo, cabecera));
            celda.setBackgroundColor(new Color(25, 135, 84));
            celda.setPadding(5);
            tabla.addCell(celda);
        }
    }

    private void celda(PdfPTable tabla, String valor, Font fuente, boolean alterno) {
        PdfPCell celda = new PdfPCell(new Phrase(valor, fuente));
        celda.setPadding(4);
        celda.setBackgroundColor(alterno ? new Color(240, 253, 244) : Color.WHITE);
        tabla.addCell(celda);
    }

    private List<String> provinciasConDatos(Map<String, Map<String, Long>> datos, String clave) {
        List<String> resultado = new ArrayList<>();
        for (String provincia : PROVINCIAS) {
            Map<String, Long> fila = datos.get(provincia);
            if (fila != null && valor(fila, clave) > 0) {
                resultado.add(provincia);
            }
        }
        return resultado.isEmpty() ? PROVINCIAS : resultado;
    }

    private Map<String, List<? extends Number>> seriesAlertas(Map<String, Map<String, Long>> datos,
                                                              String... claves) {
        Map<String, List<? extends Number>> series = new LinkedHashMap<>();
        for (String clave : claves) {
            List<Long> valores = new ArrayList<>();
            for (String provincia : PROVINCIAS) {
                valores.add(valor(datos.get(provincia), clave));
            }
            series.put(etiquetaSerie(clave), valores);
        }
        return series;
    }

    private Map<String, List<? extends Number>> seriesRecomendaciones(Map<String, Map<String, Long>> datos) {
        Map<String, List<? extends Number>> series = new LinkedHashMap<>();
        for (String clave : List.of("generadas", "aceptadas", "rechazadas")) {
            List<Long> valores = new ArrayList<>();
            for (String provincia : PROVINCIAS) {
                valores.add(valor(datos.get(provincia), clave));
            }
            series.put(etiquetaSerie(clave), valores);
        }
        return series;
    }

    private String etiquetaSerie(String clave) {
        return switch (clave) {
            case "enviadas" -> "Enviadas";
            case "leidas" -> "Leidas";
            case "aceptadas" -> "Aceptadas";
            case "rechazadas" -> "Rechazadas";
            case "automaticas" -> "Automaticas";
            case "pendientes" -> "Pendientes";
            case "noEjecutadas" -> "No ejecutadas";
            default -> clave;
        };
    }

    // ------------------------------------------------------------------
    // Calculo del reporte
    // ------------------------------------------------------------------

    private Reporte calcularReporte(String mes) {
        Reporte reporte = new Reporte();
        reporte.mes = mes;
        reporte.etiquetaMes = etiquetaMes(mes);
        List<Map<String, Object>> zonas = listaSegura(zonaClient::listarZonas);
        List<Map<String, Object>> cultivos = listaSegura(cultivoClient::listarCultivos);
        List<Map<String, Object>> historial = listaSegura(() -> agenteClient.obtenerHistorial(mes));

        Map<String, String> provinciaPorUsuario = primeraProvinciaPorUsuario(zonas);
        reporte.cultivosPorProvincia = provinciasEnCero();
        Map<String, String> provinciaPorCultivo = new LinkedHashMap<>();

        for (Map<String, Object> cultivo : cultivos) {
            String provincia = provinciaPorUsuario.get(texto(cultivo.get("usuario")));
            if (provincia == null) {
                continue;
            }
            provinciaPorCultivo.put(texto(cultivo.get("id")), provincia);
            reporte.cultivosPorProvincia.merge(provincia, 1L, Long::sum);
        }
        reporte.totalCultivos = cultivos.size();

        reporte.recomendaciones = provinciasConContadores(
                "generadas", "aceptadas", "rechazadas");
        Map<String, Map<String, Long>> acciones = new LinkedHashMap<>();
        for (Map<String, Object> item : historial) {
            String provincia = provinciaPorCultivo.get(texto(item.get("cultivoId")));
            if (provincia == null) {
                continue;
            }
            Map<String, Long> fila = reporte.recomendaciones.get(provincia);
            incrementar(fila, "generadas");
            String estado = texto(item.get("estado")).toUpperCase(Locale.ROOT);
            switch (estado) {
                case "EJECUTADA" -> incrementar(fila, "aceptadas");
                default -> incrementar(fila, "rechazadas");
            }
            String accion = texto(item.get("accionSugerida"));
            if (!accion.isBlank()) {
                acciones.computeIfAbsent(provincia, k -> new LinkedHashMap<>())
                        .merge(accion, 1L, Long::sum);
            }
            if ("RECHAZADA".equals(estado)) {
                Map<String, Object> motivo = new LinkedHashMap<>();
                motivo.put("provincia", provincia);
                motivo.put("accion", accion);
                motivo.put("justificacion", texto(item.get("justificacion")));
                motivo.put("cantidad", 1L);
                reporte.motivos.add(motivo);
            }
        }

        Map<String, Object> estadisticas = estadisticasAlertas(mes);
        Map<String, Map<String, Object>> alertasStats = provinciasDe(estadisticas);
        reporte.alertas = provinciasConContadores(
                "enviadas", "leidas", "aceptadas", "rechazadas", "automaticas", "pendientes", "noEjecutadas");
        for (String provincia : PROVINCIAS) {
            Map<String, Object> origen = alertasStats.get(provincia);
            if (origen == null) {
                continue;
            }
            Map<String, Long> destino = reporte.alertas.get(provincia);
            for (String clave : destino.keySet()) {
                destino.put(clave, numero(origen.get(clave)));
            }
        }
        for (Map<String, Object> motivo : motivosDe(estadisticas)) {
            reporte.motivos.add(motivo);
        }
        reporte.motivos.sort(Comparator
                .comparing((Map<String, Object> m) -> texto(m.get("provincia")))
                .thenComparing(m -> texto(m.get("accion")))
                .thenComparing(m -> texto(m.get("justificacion"))));

        reporte.tablaCultivos = tablaCultivos(reporte.cultivosPorProvincia, reporte.totalCultivos);
        reporte.recomendacionCultivos = generarRecomendacionCultivos(reporte);
        reporte.recomendacionAlertas = generarRecomendacionAlertas(reporte);
        reporte.recomendacionIA = generarRecomendacionIA(reporte, acciones);
        return reporte;
    }

    private List<Map<String, Object>> tablaCultivos(Map<String, Long> datos, long total) {
        List<Map<String, Object>> tabla = new ArrayList<>();
        for (String provincia : PROVINCIAS) {
            long cantidad = datos.getOrDefault(provincia, 0L);
            double porcentaje = total == 0 ? 0 : Math.round(cantidad * 1000.0 / total) / 10.0;
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("provincia", provincia);
            fila.put("cantidad", cantidad);
            fila.put("porcentaje", String.format(Locale.US, "%.1f", porcentaje));
            tabla.add(fila);
        }
        return tabla;
    }

    private String generarRecomendacionCultivos(Reporte reporte) {
        if (reporte.totalCultivos == 0) {
            return "No hay cultivos registrados en " + reporte.etiquetaMes
                    + ". Se recomienda al gobierno regional promover el registro de zonas y cultivos "
                    + "para disponer de información oportuna durante la temporada.";
        }
        String primera = maximaProvincia(reporte.cultivosPorProvincia);
        String segunda = segundaProvincia(reporte.cultivosPorProvincia);
        StringBuilder texto = new StringBuilder("En ").append(reporte.etiquetaMes)
                .append(" se registran ").append(reporte.totalCultivos)
                .append(" cultivos en las 8 provincias de Arequipa.");
        if (primera != null) {
            long cantidad = reporte.cultivosPorProvincia.getOrDefault(primera, 0L);
            texto.append(" ").append(primera).append(" concentra el ")
                    .append(formato(cantidad * 100.0 / reporte.totalCultivos)).append("% de los cultivos");
            if (segunda != null) {
                long cantidadSegunda = reporte.cultivosPorProvincia.getOrDefault(segunda, 0L);
                texto.append(" y ").append(segunda).append(" el ")
                        .append(formato(cantidadSegunda * 100.0 / reporte.totalCultivos)).append("%");
            }
            texto.append(".");
        }
        texto.append(" Se recomienda al gobierno regional enfocar la asistencia técnica y los insumos en ")
                .append(primera == null ? "las provincias con cultivos registrados" : primera)
                .append(" para sostener la producción de la temporada.");
        return texto.toString();
    }

    private String generarRecomendacionAlertas(Reporte reporte) {
        long enviadas = 0;
        long aceptadas = 0;
        long rechazadas = 0;
        long automaticas = 0;
        for (Map<String, Long> fila : reporte.alertas.values()) {
            enviadas += valor(fila, "enviadas");
            aceptadas += valor(fila, "aceptadas");
            rechazadas += valor(fila, "rechazadas");
            automaticas += valor(fila, "automaticas");
        }
        if (enviadas == 0) {
            return "No se enviaron alertas del administrador en " + reporte.etiquetaMes
                    + ". Se recomienda mantener el monitoreo de las zonas agrícolas para anticipar incidentes.";
        }
        StringBuilder texto = new StringBuilder("En ").append(reporte.etiquetaMes)
                .append(" se enviaron ").append(enviadas)
                .append(" alertas del administrador: ").append(aceptadas)
                .append(" aceptadas, ").append(rechazadas)
                .append(" rechazadas y ").append(automaticas)
                .append(" ejecutadas automáticamente.");
        String provincia = provinciaConMayor(reporte.alertas, "rechazadas");
        if (provincia != null) {
            texto.append(" ").append(provincia).append(" registra el mayor número de rechazos (")
                    .append(valor(reporte.alertas.get(provincia), "rechazadas")).append(")");
            String motivo = motivoPrincipal(reporte.motivos, provincia);
            if (!motivo.isBlank()) {
                texto.append(", principalmente por \"").append(motivo).append("\"");
            }
            texto.append(".");
        }
        texto.append(" Se recomienda al gobierno regional revisar los umbrales de alerta y reforzar "
                + "la comunicación con los agricultores que rechazaron las indicaciones.");
        return texto.toString();
    }

    private String generarRecomendacionIA(Reporte reporte, Map<String, Map<String, Long>> acciones) {
        long generadas = 0;
        long aceptadas = 0;
        long rechazadas = 0;
        for (Map<String, Long> fila : reporte.recomendaciones.values()) {
            generadas += valor(fila, "generadas");
            aceptadas += valor(fila, "aceptadas");
            rechazadas += valor(fila, "rechazadas");
        }
        if (generadas == 0) {
            return "El Agente IA no generó recomendaciones en " + reporte.etiquetaMes
                    + ". Se recomienda ampliar el registro de lecturas y cultivos para alimentar el análisis.";
        }
        StringBuilder texto = new StringBuilder("En ").append(reporte.etiquetaMes)
                .append(" el Agente IA generó ").append(generadas)
                .append(" recomendaciones: ").append(aceptadas)
                .append(" aceptadas y ").append(rechazadas)
                .append(" rechazadas.");
        Map.Entry<String, Long> accionTop = acciones.values().stream()
                .flatMap(m -> m.entrySet().stream())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        Long::sum, LinkedHashMap::new))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElse(null);
        if (accionTop != null) {
            texto.append(" La acción sugerida más frecuente fue \"").append(accionTop.getKey())
                    .append("\" (").append(accionTop.getValue()).append(" veces).");
        }
        texto.append(" Se recomienda al gobierno regional impulsar las acciones aceptadas por los "
                + "agricultores y atender los motivos de rechazo registrados.");
        return texto.toString();
    }

    private String recomendacionGobierno(String provinciaRechazo, String provinciaLecturaBaja,
                                         String provinciaRecomendaciones, String accionPrincipal,
                                         List<Map<String, Object>> motivos) {
        boolean problemaAgua = motivos.stream().anyMatch(m ->
                texto(m.get("justificacion")).toLowerCase(Locale.ROOT).matches(".*(agua|riego|sequia|sequía).*"));
        boolean problemaFrio = "Tapar".equalsIgnoreCase(accionPrincipal)
                || "Proteger del Sol".equalsIgnoreCase(accionPrincipal)
                || motivos.stream().anyMatch(m ->
                texto(m.get("justificacion")).toLowerCase(Locale.ROOT).matches(".*(frio|frío|helada|temperatura).*"));

        if (problemaAgua && provinciaRechazo != null) {
            return "priorizar la inversion en canales y reservorios de riego en " + provinciaRechazo;
        }
        if (problemaFrio && provinciaRecomendaciones != null) {
            return "priorizar la entrega de kits de proteccion termica y capacitacion en " + provinciaRecomendaciones;
        }
        if (provinciaLecturaBaja != null) {
            return "fortalecer los canales de comunicacion y la asistencia tecnica en " + provinciaLecturaBaja;
        }
        if (provinciaRechazo != null) {
            return "revisar los umbrales de las alertas y capacitar a los agricultores de " + provinciaRechazo;
        }
        return "mantener el monitoreo y la capacitacion tecnica en las provincias con mayor produccion";
    }

    private String motivoPrincipal(List<Map<String, Object>> motivos, String provincia) {
        return motivos.stream()
                .filter(m -> provincia.equalsIgnoreCase(texto(m.get("provincia"))))
                .max(Comparator.comparingLong(m -> numero(m.get("cantidad"))))
                .map(m -> texto(m.get("justificacion")))
                .orElse("");
    }

    private String accionPrincipal(Map<String, Long> acciones) {
        if (acciones == null || acciones.isEmpty()) {
            return null;
        }
        return acciones.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private String maximaProvincia(Map<String, Long> datos) {
        return datos.entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue() > 0)
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private String segundaProvincia(Map<String, Long> datos) {
        return datos.entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue() > 0)
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .skip(1)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }

    private String provinciaConMayor(Map<String, Map<String, Long>> datos, String clave) {
        return datos.entrySet().stream()
                .filter(e -> valor(e.getValue(), clave) > 0)
                .max(Comparator.comparingLong(e -> valor(e.getValue(), clave)))
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private String provinciaMenorTasa(Map<String, Map<String, Long>> datos, String numerador, String denominador) {
        String resultado = null;
        double menor = Double.MAX_VALUE;
        for (Map.Entry<String, Map<String, Long>> entrada : datos.entrySet()) {
            long total = valor(entrada.getValue(), denominador);
            if (total <= 0) {
                continue;
            }
            double tasa = valor(entrada.getValue(), numerador) * 100.0 / total;
            if (tasa < menor) {
                menor = tasa;
                resultado = entrada.getKey();
            }
        }
        return resultado;
    }

    // ------------------------------------------------------------------
    // Utilidades de datos
    // ------------------------------------------------------------------

    private static class Reporte {
        String mes = "";
        String etiquetaMes = "";
        Map<String, Long> cultivosPorProvincia = new LinkedHashMap<>();
        List<Map<String, Object>> tablaCultivos = new ArrayList<>();
        Map<String, Map<String, Long>> alertas = new LinkedHashMap<>();
        Map<String, Map<String, Long>> recomendaciones = new LinkedHashMap<>();
        List<Map<String, Object>> motivos = new ArrayList<>();
        String recomendacionCultivos = "";
        String recomendacionAlertas = "";
        String recomendacionIA = "";
        long totalCultivos;
    }

    private Map<String, Long> provinciasEnCero() {
        Map<String, Long> mapa = new LinkedHashMap<>();
        for (String provincia : PROVINCIAS) {
            mapa.put(provincia, 0L);
        }
        return mapa;
    }

    private Map<String, Map<String, Long>> provinciasConContadores(String... claves) {
        Map<String, Map<String, Long>> mapa = new LinkedHashMap<>();
        for (String provincia : PROVINCIAS) {
            Map<String, Long> fila = new LinkedHashMap<>();
            for (String clave : claves) {
                fila.put(clave, 0L);
            }
            mapa.put(provincia, fila);
        }
        return mapa;
    }

    private Map<String, Object> filaVacia(String provincia) {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("provincia", provincia);
        for (String clave : List.of("enviadas", "leidas", "aceptadas", "rechazadas",
                "automaticas", "pendientes", "noEjecutadas")) {
            fila.put(clave, 0L);
        }
        return fila;
    }

    private long valor(Map<String, Long> fila, String clave) {
        return fila == null ? 0L : fila.getOrDefault(clave, 0L);
    }

    private void incrementar(Map<String, Long> fila, String clave) {
        fila.merge(clave, 1L, Long::sum);
    }

    private Map<String, String> primeraProvinciaPorUsuario(List<Map<String, Object>> zonas) {
        Map<String, String> provincias = new LinkedHashMap<>();
        List<Map<String, Object>> ordenadas = new ArrayList<>(zonas);
        ordenadas.sort(Comparator.comparingLong(z -> numero(z.get("id"))));
        for (Map<String, Object> zona : ordenadas) {
            String usuario = texto(zona.get("usuario"));
            String provincia = texto(zona.get("provincia"));
            if (!usuario.isBlank() && !provincia.isBlank()) {
                provincias.putIfAbsent(usuario, provincia);
            }
        }
        return provincias;
    }

    private String mesValido(String mes) {
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("yyyy-MM");
        if (mes == null || mes.isBlank()) {
            return YearMonth.now().format(formato);
        }
        try {
            return YearMonth.parse(mes.trim(), formato).format(formato);
        } catch (Exception e) {
            return YearMonth.now().format(formato);
        }
    }

    private String etiquetaMes(String mes) {
        YearMonth yearMonth;
        try {
            yearMonth = YearMonth.parse(mes, DateTimeFormatter.ofPattern("yyyy-MM"));
        } catch (Exception e) {
            yearMonth = YearMonth.now();
        }
        String nombre = yearMonth.getMonth()
                .getDisplayName(TextStyle.FULL, new Locale("es", "ES"));
        if (nombre == null || nombre.isBlank()) {
            nombre = yearMonth.getMonth().getDisplayName(TextStyle.FULL, Locale.ROOT);
        }
        if (!nombre.isEmpty()) {
            nombre = Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1);
        }
        return nombre + " " + yearMonth.getYear();
    }

    private List<Map<String, Object>> mesesDisponibles() {
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("yyyy-MM");
        YearMonth actual = YearMonth.now();
        List<Map<String, Object>> meses = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth item = actual.minusMonths(i);
            String clave = item.format(formato);
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("valor", clave);
            fila.put("etiqueta", etiquetaMes(clave));
            meses.add(fila);
        }
        return meses;
    }

    private Map<String, Object> estadisticasAlertas() {
        return estadisticasAlertas(null);
    }

    private Map<String, Object> estadisticasAlertas(String mes) {
        try {
            Map<String, Object> estadisticas = mes == null || mes.isBlank()
                    ? alertaClient.estadisticas()
                    : alertaClient.estadisticas(mes);
            return estadisticas != null ? estadisticas : Map.of();
        } catch (Exception e) {
            return Map.of();
        }
    }

    private Map<String, Map<String, Object>> provinciasDe(Map<String, Object> estadisticas) {
        Object valor = estadisticas.get("provincias");
        Map<String, Map<String, Object>> resultado = new LinkedHashMap<>();
        if (valor instanceof Map<?, ?> mapa) {
            for (Map.Entry<?, ?> entrada : mapa.entrySet()) {
                if (entrada.getValue() instanceof Map<?, ?> fila) {
                    Map<String, Object> copia = new LinkedHashMap<>();
                    for (Map.Entry<?, ?> campo : fila.entrySet()) {
                        copia.put(String.valueOf(campo.getKey()), campo.getValue());
                    }
                    resultado.put(String.valueOf(entrada.getKey()), copia);
                }
            }
        }
        return resultado;
    }

    private List<Map<String, Object>> motivosDe(Map<String, Object> estadisticas) {
        Object valor = estadisticas.get("motivos");
        List<Map<String, Object>> motivos = new ArrayList<>();
        if (valor instanceof List<?> lista) {
            for (Object item : lista) {
                if (item instanceof Map<?, ?> mapa) {
                    Map<String, Object> copia = new LinkedHashMap<>();
                    for (Map.Entry<?, ?> campo : mapa.entrySet()) {
                        copia.put(String.valueOf(campo.getKey()), campo.getValue());
                    }
                    motivos.add(copia);
                }
            }
        }
        return motivos;
    }

    private Map<String, Object> totalesDe(Map<String, Object> estadisticas) {
        Object valor = estadisticas.get("totales");
        Map<String, Object> totales = new LinkedHashMap<>();
        if (valor instanceof Map<?, ?> mapa) {
            for (Map.Entry<?, ?> entrada : mapa.entrySet()) {
                totales.put(String.valueOf(entrada.getKey()), entrada.getValue());
            }
        }
        return totales;
    }

    private Map<String, Object> buscarUsuario(Long id) {
        return listaSegura(usuarioClient::listarUsuarios).stream()
                .filter(u -> String.valueOf(u.get("id")).equals(String.valueOf(id)))
                .findFirst()
                .map(AdminController::sinCredencial)
                .orElse(null);
    }

    private static Map<String, Object> sinCredencial(Map<String, Object> usuario) {
        Map<String, Object> copia = new LinkedHashMap<>(usuario);
        copia.remove("password");
        return copia;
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
            Set<String> ids = cultivosDe(username).stream()
                    .map(c -> texto(c.get("id")))
                    .collect(Collectors.toSet());
            return historial.stream()
                    .filter(h -> ids.contains(texto(h.get("cultivoId"))))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<Map<String, Object>> alertasDe(String username) {
        try {
            List<Map<String, Object>> alertas = alertaClient.historialUsuario(username);
            return alertas != null ? alertas : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    private long contarEstado(List<Map<String, Object>> filas, String estado) {
        return filas.stream()
                .filter(f -> estado.equalsIgnoreCase(texto(f.get("estado"))))
                .count();
    }

    private String formato(double valor) {
        return String.format(Locale.US, "%.1f", valor);
    }

    private <T> List<T> listaSegura(Supplier<List<T>> proveedor) {
        try {
            List<T> lista = proveedor.get();
            return lista != null ? lista : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    private String texto(Object valor) {
        return valor == null ? "" : String.valueOf(valor);
    }

    private long numero(Object valor) {
        if (valor instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(texto(valor));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
