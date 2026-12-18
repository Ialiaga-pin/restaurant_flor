package cl.mayor.artifact.pos.seguridad;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.repositorio.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class CambioCredencialesFilter extends OncePerRequestFilter {
    private final UsuarioRepository usuarios;

    public CambioCredencialesFilter(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            Usuario usuario = usuarios.findByUsernameIgnoreCase(auth.getName()).orElse(null);
            String path = request.getServletPath();
            boolean permitido = path.equals("/perfil") || path.startsWith("/perfil/")
                    || path.equals("/logout") || path.equals("/login")
                    || path.startsWith("/css/") || path.equals("/favicon.ico") || path.equals("/favicon.svg");
            if (usuario != null && Boolean.TRUE.equals(usuario.getCambioCredencialesPendiente()) && !permitido) {
                response.setHeader("Cache-Control", "no-store");
                response.sendRedirect(request.getContextPath() + "/perfil?primerIngreso");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
