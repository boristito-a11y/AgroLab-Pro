package com.agrolab.web_frontend.config;

import org.springframework.security.crypto.password.PasswordEncoder;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Codificador de contraseñas del sistema.
 *
 * Las contraseñas nuevas se guardan como PBKDF2-HMAC-SHA256 con sal aleatoria
 * (formato: PBKDF2&lt;iteraciones&gt;&lt;salt&gt;&lt;hash&gt;, usando '$' como separador), nunca en texto plano.
 * Se mantienen compatibles las credenciales antiguas guardadas con "{noop}" o
 * directamente en texto plano para no dejar a los agricultores sin acceso;
 * {@code cultivos-service} las migran a PBKDF2 al arrancar.
 */
public class LegacyAwarePasswordEncoder implements PasswordEncoder {

    private static final String PREFIJO = "PBKDF2";
    private static final int ITERACIONES = 120_000;
    private static final int LONGITUD_SALT = 16;
    private static final int BITS_HASH = 256;

    private final SecureRandom random = new SecureRandom();

    @Override
    public String encode(CharSequence rawPassword) {
        byte[] salt = new byte[LONGITUD_SALT];
        random.nextBytes(salt);
        byte[] hash = derivar(rawPassword.toString(), salt, ITERACIONES);
        return PREFIJO + "$" + ITERACIONES + "$" + b64(salt) + "$" + b64(hash);
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        String guardado = encodedPassword.trim();

        if (guardado.startsWith(PREFIJO + "$")) {
            String[] partes = guardado.split("\\$");
            if (partes.length != 4) {
                return false;
            }
            try {
                int iteraciones = Integer.parseInt(partes[1]);
                byte[] salt = Base64.getDecoder().decode(partes[2]);
                byte[] esperado = Base64.getDecoder().decode(partes[3]);
                return MessageDigest.isEqual(esperado, derivar(rawPassword.toString(), salt, iteraciones));
            } catch (Exception e) {
                return false;
            }
        }

        if (guardado.startsWith("{noop}")) {
            return iguales(rawPassword, guardado.substring(6));
        }

        // Compatibilidad temporal con contraseñas antiguas en texto plano.
        return iguales(rawPassword, guardado);
    }

    public static boolean esHashSeguro(String valor) {
        return valor != null && valor.trim().startsWith(PREFIJO + "$");
    }

    private static boolean iguales(CharSequence rawPassword, String esperado) {
        return MessageDigest.isEqual(
                rawPassword.toString().getBytes(StandardCharsets.UTF_8),
                esperado.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] derivar(String password, byte[] salt, int iteraciones) {
        try {
            PBEKeySpec especificacion = new PBEKeySpec(
                    password.toCharArray(), salt, iteraciones, BITS_HASH);
            byte[] resultado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion).getEncoded();
            especificacion.clearPassword();
            return resultado;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo derivar la contraseña", e);
        }
    }

    private static String b64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }
}
