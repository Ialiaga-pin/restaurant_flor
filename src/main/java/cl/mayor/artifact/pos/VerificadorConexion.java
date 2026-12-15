package cl.mayor.artifact.pos;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class VerificadorConexion implements CommandLineRunner {

    private final JdbcTemplate jdbc;

    // Inyección por constructor: Spring nos entrega el JdbcTemplate ya configurado
    public VerificadorConexion(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        Integer mesas = jdbc.queryForObject("SELECT COUNT(*) FROM mesas", Integer.class);
        Integer variantes = jdbc.queryForObject("SELECT COUNT(*) FROM variantes_producto", Integer.class);
        System.out.println(" CONEXIÓN OK → mesas: " + mesas + " | variantes: " + variantes);
    }
}