package com.agrolab.web_frontend.client;

import org.springframework.http.client.SimpleClientHttpRequestFactory;

/**
 * Timeouts explicitos para las llamadas HTTP entre servicios: limitan la espera
 * y evitan que un servicio caido deje colgada la pagina (fallos en cascada).
 */
public final class HttpTiempos {

    private HttpTiempos() {
    }

    public static SimpleClientHttpRequestFactory de(int segundosConectar, int segundosLeer) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(segundosConectar * 1_000);
        fabrica.setReadTimeout(segundosLeer * 1_000);
        return fabrica;
    }
}
