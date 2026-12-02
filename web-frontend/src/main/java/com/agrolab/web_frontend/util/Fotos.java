package com.agrolab.web_frontend.util;

import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

import static java.util.Map.entry;

/** Fotos de cultivos y provincias (Wikimedia Commons). En las vistas: ${@fotos.cultivo('Papa')}. */
@Component("fotos")
public class Fotos {

    public record Foto(String url, String credito) {
    }

    public static final Foto GENERICA = new Foto("/img/campo.webp", "");

    private static final Map<String, Foto> CULTIVOS = Map.ofEntries(
            entry("Cebolla Roja", foto("Three whole red onions.jpg", "Anja (CC BY-SA 4.0)")),
            entry("Ajo Morado", foto("Garlic in Salem.jpg", "Thamizhpparithi Maari (CC BY-SA 4.0)")),
            entry("Papa", foto("Types of Potatoes in Peru.jpg", "Cathetovar (CC BY 4.0)")),
            entry("Páprika", foto("Red chili pepper in the Jardin botanique Roger-Van den Hende, Quebec City.jpg", "Wilfredor (CC0)")),
            entry("Tomate", foto("Cherry tomatoes ripening on the vine on the Île d'Orléans.jpg", "Wilfredor (CC0)")),
            entry("Zapallo", foto("Cucurbita 2011 G1.jpg", "George Chernilevsky (Public domain)")),
            entry("Palta Hass", foto("Fruits and Vegetables (20190715-OSEC-LSC-1087).jpg", "USDAgov (Public domain)")),
            entry("Uva Quebranta / Pisco", foto("Uva nera da vino - grappoli 1.jpg", "Anna.Massini (CC BY 4.0)")),
            entry("Olivo / Aceituna", foto("Olives branch.jpg", "Monaam Ben Fredj (CC BY-SA 4.0)")),
            entry("Arroz", foto("Campos de arroz en el Bajo Piura 1.jpg", "Alfredobi (Public domain)")),
            entry("Quinua", foto("Red Quinoa Field.jpg", "Richard H. Moore (CC BY-SA 4.0)")),
            entry("Maíz Choclo", foto("Corncobs.jpg", "User:Asbestos (CC BY-SA 2.0)")),
            entry("Habas", foto("Vicia faba L Pod.jpg", "Autor desconocido (CC BY-SA 3.0 rs)")),
            entry("Alfalfa", foto("Alfalfa field - geograph.org.uk - 4092964.jpg", "Alan Hunt (CC BY-SA 2.0)")),
            entry("Alcachofa", foto("Artichoke stack.JPG", "Toby Hudson (CC BY-SA 3.0)")),
            entry("Zanahoria", foto("Bunch of carrots.jpg", "BazzaDaRambler (CC BY 2.0)")),
            entry("Orégano", foto("Origanum vulgare inflorescence - Keila.jpg", "Ivar Leidus (CC BY-SA 4.0)")));

    private static final Map<String, Foto> PROVINCIAS = Map.ofEntries(
            entry("Arequipa", foto("Volcán Misti desde la campiña.jpg", "Jospastor (CC BY-SA 4.0)")),
            entry("Camaná", foto("Camana - panoramio.jpg", "Frans-Banja Mulder (CC BY 3.0)")),
            entry("Caravelí", foto("44. vista parcial del valle de Caravelí, al fondo El Indio Viejo y la India, otro cerro tutelar de Caravelí marzo 2013.jpg", "Saulo montoya mayorga (CC BY-SA 4.0)")),
            entry("Castilla", foto("Valle de Majes - panoramio.jpg", "Manuel Herrero (CC BY-SA 3.0)")),
            entry("Caylloma", foto("Colca, Uyo-Uyo, 2023 (10).jpg", "Draceane (CC BY-SA 4.0)")),
            entry("Condesuyos", foto("Chuquibamba landscape.jpg", "Migmanchego (CC BY-SA 4.0)")),
            entry("Islay", foto("Cultivos en el Valle del Tambo.jpg", "Rojinegro81 (CC BY-SA 4.0)")),
            entry("La Unión", foto("Panorama Cotahuasi.jpg", "Manouel (Public domain)")));

    public Foto cultivo(String nombre) {
        return nombre == null ? GENERICA : CULTIVOS.getOrDefault(nombre, GENERICA);
    }

    public Foto provincia(String nombre) {
        return nombre == null ? GENERICA : PROVINCIAS.getOrDefault(nombre, GENERICA);
    }

    /** Mismo catalogo en mapas simples: Thymeleaf no serializa records a JavaScript. */
    public Map<String, Map<String, String>> cultivos() {
        return CULTIVOS.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                e -> Map.of("url", e.getValue().url(), "credito", e.getValue().credito())));
    }

    private static Foto foto(String archivo, String autor) {
        String ruta = URLEncoder.encode(archivo, StandardCharsets.UTF_8).replace("+", "%20");
        return new Foto("https://commons.wikimedia.org/wiki/Special:FilePath/" + ruta + "?width=500",
                "Foto: " + autor + ", Wikimedia Commons");
    }
}
