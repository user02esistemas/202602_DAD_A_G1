package control;

/**
 * Error de comunicacion con el servidor RMI. Es una excepcion no comprobada
 * para que pueda usarse desde scriptlets JSP sin envolver cada llamada.
 */
public class ControlException extends RuntimeException {

    public ControlException(String mensaje) {
        super(mensaje);
    }

    public ControlException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
