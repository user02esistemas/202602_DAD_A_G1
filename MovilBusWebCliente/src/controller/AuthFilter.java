package controller;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Set;
import model.Usuario;

/**
 * Control de acceso del sitio.
 *
 * Deja publicas la portada, el login, el registro de clientes, los recursos
 * estaticos y los flujos de compra/cita que el cliente usa sin cuenta.
 * Todo lo demas exige sesion: el panel administrativo completo es para
 * ADMINISTRADOR y VENDEDOR, y la gestion operativa (buses, ciudades,
 * conductores, rutas y viajes) solo para ADMINISTRADOR.
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = {"/*"})
public class AuthFilter implements Filter {

    /** Rutas que no requieren sesion. */
    private static final Set<String> PUBLICAS = Set.of(
            "/", "/index.jsp", "/login.jsp", "/registro-cliente.jsp",
            "/LoginServlet", "/ClienteServlet", "/LogoutServlet",
            // La portada vende pasajes y agenda citas sin crear cuenta.
            "/VentaServlet", "/EncomiendaServlet", "/pasaje-confirmado.jsp",
            "/favicon.ico");

    /** Paginas del panel que tambien puede ver un VENDEDOR. */
    private static final Set<String> PAGINAS_OPERATIVAS = Set.of(
            "/dashboard.jsp", "/ventas.jsp", "/historial-ventas.jsp",
            "/encomiendas.jsp");

    /** Servlets de gestion que solo puede usar el ADMINISTRADOR. */
    private static final Set<String> SERVLETS_SOLO_ADMIN = Set.of(
            "/BusServlet", "/CiudadServlet", "/ConductorServlet",
            "/RutaServlet", "/ViajeServlet");

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String ruta = httpRequest.getServletPath();
        if (ruta == null || ruta.isEmpty()) {
            ruta = "/";
        }
        String contexto = httpRequest.getContextPath();

        // El puente movil (/api/*) valida su propio token Bearer. Se comprueba
        // sobre la URI porque para ese mapeo el servletPath llega vacio.
        boolean esPuenteMovil = httpRequest.getRequestURI().startsWith(contexto + "/api/");

        if (esPublica(ruta) || esPuenteMovil) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = httpRequest.getSession(false);
        Usuario usuario = (session != null) ? (Usuario) session.getAttribute("usuarioSesion") : null;

        if (usuario == null) {
            // Para POST no tiene sentido redirigir y perder los datos: se responde 401.
            if ("POST".equalsIgnoreCase(httpRequest.getMethod())) {
                httpResponse.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            } else {
                httpResponse.sendRedirect(contexto + "/login.jsp");
            }
            return;
        }

        String rol = usuario.getRol();

        if ("CLIENTE_WEB".equalsIgnoreCase(rol)) {
            // El cliente solo usa la portada, su historial y sus compras/citas.
            httpResponse.sendRedirect(contexto + "/index.jsp");
            return;
        }

        boolean esAdmin = "ADMINISTRADOR".equalsIgnoreCase(rol);
        boolean esVendedor = "VENDEDOR".equalsIgnoreCase(rol);

        if (!esAdmin && !esVendedor) {
            httpResponse.sendRedirect(contexto + "/login.jsp");
            return;
        }

        if (esVendedor && (SERVLETS_SOLO_ADMIN.contains(ruta) || esPaginaSoloAdmin(ruta))) {
            httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean esPublica(String ruta) {
        return PUBLICAS.contains(ruta)
                // El puente movil valida su propio token Bearer en cada peticion.
                || ruta.startsWith("/api/")
                || ruta.startsWith("/css/")
                || ruta.startsWith("/js/")
                                || ruta.startsWith("/img/")
                || ruta.startsWith("/imgs/")
                || ruta.startsWith("/images/");
    }

    /** Paginas del panel que no estan en la lista operativa son solo del ADMIN. */
    private boolean esPaginaSoloAdmin(String ruta) {
        if (!ruta.endsWith(".jsp")) {
            return false;
        }
        return !PAGINAS_OPERATIVAS.contains(ruta)
                && !"/index.jsp".equals(ruta)
                && !"/login.jsp".equals(ruta)
                && !"/registro-cliente.jsp".equals(ruta)
                && !"/pasaje-confirmado.jsp".equals(ruta);
    }

    @Override
    public void destroy() {}
}
