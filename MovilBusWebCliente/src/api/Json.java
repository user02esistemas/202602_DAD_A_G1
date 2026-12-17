package api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lector y escritor JSON minimo para el puente movil.
 *
 * No se agregan librerias externas al WAR: el cuerpo de las peticiones y las
 * respuestas se manejan con Map/List y estas dos operaciones.
 */
public final class Json {

    private Json() {}

    // ------------------------------------------------------------------ salida
    public static String escribir(Object valor) {
        StringBuilder sb = new StringBuilder(256);
        escribir(valor, sb);
        return sb.toString();
    }

    private static void escribir(Object valor, StringBuilder sb) {
        if (valor == null) {
            sb.append("null");
        } else if (valor instanceof String) {
            comillas((String) valor, sb);
        } else if (valor instanceof Boolean) {
            sb.append(valor);
        } else if (valor instanceof Number) {
            double numero = ((Number) valor).doubleValue();
            if (Double.isNaN(numero) || Double.isInfinite(numero)) {
                sb.append("null");
            } else {
                sb.append(valor);
            }
        } else if (valor instanceof Map) {
            sb.append('{');
            boolean primero = true;
            for (Map.Entry<?, ?> entrada : ((Map<?, ?>) valor).entrySet()) {
                if (!primero) {
                    sb.append(',');
                }
                primero = false;
                comillas(String.valueOf(entrada.getKey()), sb);
                sb.append(':');
                escribir(entrada.getValue(), sb);
            }
            sb.append('}');
        } else if (valor instanceof Iterable) {
            sb.append('[');
            boolean primero = true;
            for (Object item : (Iterable<?>) valor) {
                if (!primero) {
                    sb.append(',');
                }
                primero = false;
                escribir(item, sb);
            }
            sb.append(']');
        } else if (valor.getClass().isArray()) {
            sb.append('[');
            int largo = java.lang.reflect.Array.getLength(valor);
            for (int i = 0; i < largo; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                escribir(java.lang.reflect.Array.get(valor, i), sb);
            }
            sb.append(']');
        } else {
            comillas(String.valueOf(valor), sb);
        }
    }

    private static void comillas(String texto, StringBuilder sb) {
        sb.append('"');
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }

    // ----------------------------------------------------------------- entrada
    /** Objeto JSON de nivel superior; null si el texto no es un objeto valido. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> leerObjeto(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return new LinkedHashMap<>();
        }
        Object valor = new Lector(texto).leer();
        return (valor instanceof Map) ? (Map<String, Object>) valor : null;
    }

    private static final class Lector {
        private final String texto;
        private int pos;

        Lector(String texto) {
            this.texto = texto;
        }

        Object leer() {
            saltar();
            Object valor = valor();
            saltar();
            return valor;
        }

        private Object valor() {
            saltar();
            if (pos >= texto.length()) {
                throw error("Fin inesperado del JSON");
            }
            char c = texto.charAt(pos);
            switch (c) {
                case '{': return objeto();
                case '[': return arreglo();
                case '"': return cadena();
                case 't': literal("true", Boolean.TRUE); return Boolean.TRUE;
                case 'f': literal("false", Boolean.FALSE); return Boolean.FALSE;
                case 'n': literal("null", null); return null;
                default: return numero();
            }
        }

        private Map<String, Object> objeto() {
            Map<String, Object> mapa = new LinkedHashMap<>();
            pos++; // {
            saltar();
            if (pos < texto.length() && texto.charAt(pos) == '}') {
                pos++;
                return mapa;
            }
            while (true) {
                saltar();
                if (pos >= texto.length() || texto.charAt(pos) != '"') {
                    throw error("Se esperaba el nombre de un campo");
                }
                String clave = cadena();
                saltar();
                if (pos >= texto.length() || texto.charAt(pos) != ':') {
                    throw error("Se esperaba ':'");
                }
                pos++;
                mapa.put(clave, valor());
                saltar();
                if (pos >= texto.length()) {
                    throw error("Objeto sin cerrar");
                }
                char c = texto.charAt(pos++);
                if (c == '}') {
                    return mapa;
                }
                if (c != ',') {
                    throw error("Se esperaba ',' o '}'");
                }
            }
        }

        private List<Object> arreglo() {
            List<Object> lista = new ArrayList<>();
            pos++; // [
            saltar();
            if (pos < texto.length() && texto.charAt(pos) == ']') {
                pos++;
                return lista;
            }
            while (true) {
                lista.add(valor());
                saltar();
                if (pos >= texto.length()) {
                    throw error("Arreglo sin cerrar");
                }
                char c = texto.charAt(pos++);
                if (c == ']') {
                    return lista;
                }
                if (c != ',') {
                    throw error("Se esperaba ',' o ']'");
                }
            }
        }

        private String cadena() {
            pos++; // "
            StringBuilder sb = new StringBuilder();
            while (pos < texto.length()) {
                char c = texto.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (pos >= texto.length()) {
                        throw error("Escapado incompleto");
                    }
                    char e = texto.charAt(pos++);
                    switch (e) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            if (pos + 4 > texto.length()) {
                                throw error("Unicode incompleto");
                            }
                            sb.append((char) Integer.parseInt(texto.substring(pos, pos + 4), 16));
                            pos += 4;
                            break;
                        default: throw error("Escapado no valido: \\" + e);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw error("Cadena sin cerrar");
        }

        private Object numero() {
            int inicio = pos;
            while (pos < texto.length()) {
                char c = texto.charAt(pos);
                if (c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E' || Character.isDigit(c)) {
                    pos++;
                } else {
                    break;
                }
            }
            String crudo = texto.substring(inicio, pos);
            if (crudo.isEmpty()) {
                throw error("Valor no reconocido");
            }
            if (crudo.contains(".") || crudo.contains("e") || crudo.contains("E")) {
                return Double.parseDouble(crudo);
            }
            long largo = Long.parseLong(crudo);
            return (largo >= Integer.MIN_VALUE && largo <= Integer.MAX_VALUE) ? (Object) (int) largo : (Object) largo;
        }

        private void literal(String esperado, Object valor) {
            if (!texto.startsWith(esperado, pos)) {
                throw error("Se esperaba " + esperado);
            }
            pos += esperado.length();
        }

        private void saltar() {
            while (pos < texto.length() && Character.isWhitespace(texto.charAt(pos))) {
                pos++;
            }
        }

        private IllegalArgumentException error(String mensaje) {
            return new IllegalArgumentException(mensaje + " (posicion " + pos + ")");
        }
    }
}
