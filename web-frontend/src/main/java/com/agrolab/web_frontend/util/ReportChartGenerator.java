package com.agrolab.web_frontend.util;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

/**
 * Genera graficos PNG (pastel y barras) con Java2D para incrustarlos en el PDF.
 * No requiere librerias adicionales.
 */
public final class ReportChartGenerator {

    private static final Color[] PALETA = {
            new Color(25, 135, 84),
            new Color(13, 110, 253),
            new Color(255, 193, 7),
            new Color(220, 53, 69),
            new Color(111, 66, 193),
            new Color(32, 201, 151),
            new Color(253, 126, 20),
            new Color(108, 117, 125)
    };

    private static final Color[] AZUL = {new Color(13, 110, 253), new Color(32, 201, 151)};
    private static final Color[] SEMAFORO = {
            new Color(25, 135, 84), new Color(255, 193, 7),
            new Color(220, 53, 69), new Color(111, 66, 193)
    };

    private ReportChartGenerator() {
    }

    public static byte[] pastel(Map<String, ? extends Number> datos) {
        int ancho = 680;
        int alto = 360;
        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        preparar(g);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);

        double total = datos.values().stream().mapToDouble(Number::doubleValue).sum();
        if (total <= 0) {
            dibujarSinDatos(g, ancho, alto);
            return png(imagen);
        }

        int diametro = 280;
        int x = 25;
        int y = 40;
        double inicio = 90;
        int i = 0;
        for (Map.Entry<String, ? extends Number> entrada : datos.entrySet()) {
            double valor = entrada.getValue().doubleValue();
            if (valor <= 0) {
                continue;
            }
            double angulo = 360.0 * valor / total;
            g.setColor(PALETA[i % PALETA.length]);
            g.fill(new Arc2D.Double(x, y, diametro, diametro, inicio, -angulo, Arc2D.PIE));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f));
            g.draw(new Arc2D.Double(x, y, diametro, diametro, inicio, -angulo, Arc2D.PIE));
            inicio -= angulo;
            i++;
        }

        // Leyenda
        int lx = 340;
        int ly = 70;
        i = 0;
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        for (Map.Entry<String, ? extends Number> entrada : datos.entrySet()) {
            double valor = entrada.getValue().doubleValue();
            if (valor <= 0) {
                continue;
            }
            g.setColor(PALETA[i % PALETA.length]);
            g.fillRoundRect(lx, ly - 11, 16, 16, 4, 4);
            g.setColor(new Color(33, 37, 41));
            double pct = 100.0 * valor / total;
            String texto = String.format("%s: %d (%.1f%%)", entrada.getKey(), (long) valor, pct);
            g.drawString(texto, lx + 24, ly + 2);
            ly += 28;
            i++;
        }

        g.setColor(new Color(90, 90, 90));
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.drawString("Total de cultivos: " + (long) total, lx, ly + 10);

        g.dispose();
        return png(imagen);
    }

    public static byte[] barras(String titulo, List<String> etiquetas,
                                Map<String, List<? extends Number>> series, boolean semaforo) {
        int ancho = 760;
        int alto = 400;
        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        preparar(g);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);

        g.setColor(new Color(33, 37, 41));
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString(titulo, 30, 28);

        int margenIzq = 60;
        int margenSup = 55;
        int margenInf = 75;
        int margenDer = 30;
        int anchoPlot = ancho - margenIzq - margenDer;
        int altoPlot = alto - margenSup - margenInf;

        double maximo = 1;
        for (List<? extends Number> valores : series.values()) {
            for (Number n : valores) {
                maximo = Math.max(maximo, n.doubleValue());
            }
        }
        maximo = Math.ceil(maximo);

        // Ejes y rejilla
        g.setColor(new Color(230, 230, 230));
        g.setStroke(new BasicStroke(1f));
        for (int paso = 0; paso <= 4; paso++) {
            int y = margenSup + altoPlot - (int) (altoPlot * paso / 4.0);
            g.drawLine(margenIzq, y, margenIzq + anchoPlot, y);
            g.setColor(new Color(110, 110, 110));
            g.setFont(new Font("SansSerif", Font.PLAIN, 11));
            String etiqueta = String.valueOf((long) (maximo * paso / 4.0));
            g.drawString(etiqueta, margenIzq - 10 - g.getFontMetrics().stringWidth(etiqueta), y + 4);
            g.setColor(new Color(230, 230, 230));
        }

        int grupos = Math.max(1, etiquetas.size());
        int anchoGrupo = anchoPlot / grupos;
        int cantidadSeries = Math.max(1, series.size());
        int anchoBarra = Math.max(6, Math.min(26, (anchoGrupo - 18) / cantidadSeries));

        int indiceSerie = 0;
        for (Map.Entry<String, List<? extends Number>> entrada : series.entrySet()) {
            Color color = (semaforo ? SEMAFORO : AZUL)[indiceSerie % (semaforo ? SEMAFORO : AZUL).length];
            g.setColor(color);
            List<? extends Number> valores = entrada.getValue();
            for (int i = 0; i < etiquetas.size(); i++) {
                double valor = i < valores.size() ? valores.get(i).doubleValue() : 0;
                int altura = (int) (altoPlot * valor / maximo);
                int x = margenIzq + i * anchoGrupo + (anchoGrupo - anchoBarra * cantidadSeries) / 2
                        + indiceSerie * anchoBarra;
                int y = margenSup + altoPlot - altura;
                g.fillRoundRect(x, y, anchoBarra - 2, Math.max(1, altura), 4, 4);
            }
            indiceSerie++;
        }

        // Etiquetas del eje X
        g.setColor(new Color(33, 37, 41));
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < etiquetas.size(); i++) {
            String etiqueta = etiquetas.get(i);
            int x = margenIzq + i * anchoGrupo + (anchoGrupo - fm.stringWidth(etiqueta)) / 2;
            g.drawString(etiqueta, x, margenSup + altoPlot + 20);
        }

        // Leyenda
        int lx = margenIzq;
        int ly = alto - 28;
        indiceSerie = 0;
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        for (String nombre : series.keySet()) {
            Color color = (semaforo ? SEMAFORO : AZUL)[indiceSerie % (semaforo ? SEMAFORO : AZUL).length];
            g.setColor(color);
            g.fillRoundRect(lx, ly - 11, 14, 14, 3, 3);
            g.setColor(new Color(60, 60, 60));
            g.drawString(nombre, lx + 20, ly + 1);
            lx += 30 + g.getFontMetrics().stringWidth(nombre);
            indiceSerie++;
        }

        g.dispose();
        return png(imagen);
    }

    private static void preparar(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    private static void dibujarSinDatos(Graphics2D g, int ancho, int alto) {
        g.setColor(new Color(120, 120, 120));
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        String texto = "Sin datos registrados todavia";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(texto, (ancho - fm.stringWidth(texto)) / 2, alto / 2);
    }

    private static byte[] png(BufferedImage imagen) {
        try {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            ImageIO.write(imagen, "png", salida);
            return salida.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }
}
