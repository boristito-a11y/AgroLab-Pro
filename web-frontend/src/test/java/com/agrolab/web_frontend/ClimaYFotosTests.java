package com.agrolab.web_frontend;

import com.agrolab.web_frontend.client.ClimaClient;
import com.agrolab.web_frontend.util.ArequipaProvincias;
import com.agrolab.web_frontend.util.Fotos;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClimaYFotosTests {

	@Test
	void elClimaSimuladoSoloAfectaASuProvincia() {
		ClimaClient clima = new ClimaClient();
		clima.simular("Islay", 33.5, 20);

		assertEquals(33.5, clima.actual(Map.of("provincia", "Islay", "latitud", -17.0, "longitud", -72.0)).get("temperatura"));
		assertEquals(1, clima.simulados().size());
		clima.usarReal("Islay");
		assertTrue(clima.simulados().isEmpty());
	}

	@Test
	void cadaProvinciaTieneFotoYLoDesconocidoUsaLaGenerica() {
		Fotos fotos = new Fotos();
		ArequipaProvincias.NOMBRES.forEach(p -> assertNotEquals(Fotos.GENERICA, fotos.provincia(p), p));
		assertEquals(17, fotos.cultivos().size());
		assertEquals(Fotos.GENERICA, fotos.cultivo(null));
		assertEquals(Fotos.GENERICA, fotos.cultivo("No existe"));
	}
}
