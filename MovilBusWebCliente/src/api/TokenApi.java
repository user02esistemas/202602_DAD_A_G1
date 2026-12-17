package api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Tokens de sesion del puente movil.
 *
 * Formato: base64url(payload).base64url(HMAC-SHA256(payload)), con caducidad
 * dentro del payload. La clave se toma de MOVILBUS_API_SECRET (o
 * -Dmovilbus.api.secret); si no se define se genera una aleatoria al arrancar,
 * de modo que las sesiones del celular se invalidan al reiniciar Tomcat.
 */
public final class TokenApi {

    private static final long VIGENCIA_MS = 12L * 60 * 60 * 1000;
    private static final Base64.Encoder CODIFICADOR = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODIFICADOR = Base64.getUrlDecoder();

    private static final byte[] CLAVE = clave();

    private TokenApi() {}

    private static byte[] clave() {
        String configurada = System.getProperty("movilbus.api.secret");
        if (configurada == null || configurada.isEmpty()) {
            configurada = System.getenv("MOVILBUS_API_SECRET");
        }
        if (configurada != null && !configurada.isEmpty()) {
            return configurada.getBytes(StandardCharsets.UTF_8);
        }
        byte[] aleatoria = new byte[32];
        new SecureRandom().nextBytes(aleatoria);
        return aleatoria;
    }

    public static String crear(Map<String, Object> usuario) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id_usuario", usuario.get("id_usuario"));
        payload.put("username", usuario.get("username"));
        payload.put("nombre", usuario.get("nombre"));
        payload.put("apellido", usuario.get("apellido"));
        payload.put("rol", usuario.get("rol"));
        payload.put("exp", System.currentTimeMillis() + VIGENCIA_MS);

        String cuerpo = CODIFICADOR.encodeToString(Json.escribir(payload).getBytes(StandardCharsets.UTF_8));
        return cuerpo + "." + CODIFICADOR.encodeToString(firmar(cuerpo));
    }

    /** Devuelve el payload si la firma es valida y no expiro; null en caso contrario. */
    public static Map<String, Object> verificar(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        int punto = token.lastIndexOf('.');
        if (punto <= 0) {
            return null;
        }
        String cuerpo = token.substring(0, punto);
        try {
            byte[] recibida = DECODIFICADOR.decode(token.substring(punto + 1));
            if (!MessageDigest.isEqual(recibida, firmar(cuerpo))) {
                return null;
            }
            Map<String, Object> payload = Json.leerObjeto(
                    new String(DECODIFICADOR.decode(cuerpo), StandardCharsets.UTF_8));
            if (payload == null) {
                return null;
            }
            long expiracion = ((Number) payload.getOrDefault("exp", 0)).longValue();
            if (System.currentTimeMillis() > expiracion) {
                return null;
            }
            return payload;
        } catch (IllegalArgumentException error) {
            return null;
        }
    }

    private static byte[] firmar(String cuerpo) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(CLAVE, "HmacSHA256"));
            return mac.doFinal(cuerpo.getBytes(StandardCharsets.UTF_8));
        } catch (Exception error) {
            throw new IllegalStateException("No se pudo firmar el token de sesion.", error);
        }
    }
}
