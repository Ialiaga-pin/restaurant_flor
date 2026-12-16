package cl.mayor.artifact.pos.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class LogPeticiones extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(LogPeticiones.class);

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        long t0 = System.nanoTime();
        try {
            chain.doFilter(req, res);
        } finally {
            String uri = req.getRequestURI();
            if (uri.startsWith("/camarero") || uri.startsWith("/mod")) {
                long ms = (System.nanoTime() - t0) / 1_000_000;
                log.info("[HTTP] {} {} {} {}ms", req.getMethod(), uri, res.getStatus(), ms);
            }
        }
    }
}
