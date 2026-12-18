package cl.mayor.artifact.pos.repositorio;

import cl.mayor.artifact.pos.dominio.VarianteProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface VarianteProductoRepository extends JpaRepository<VarianteProducto, Long> {
    @Query("SELECT v FROM VarianteProducto v JOIN FETCH v.producto ORDER BY v.producto.nombre, v.nombreVariante")
    List<VarianteProducto> findAllConProducto();

    Optional<VarianteProducto> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);
    boolean existsByProductoIdAndNombreVarianteIgnoreCase(Long productoId, String nombreVariante);
    boolean existsByProductoIdAndNombreVarianteIgnoreCaseAndIdNot(Long productoId, String nombreVariante, Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE variantes_producto SET stock_inicial = :n, stock_actual = :n, disponible = true WHERE id = :id", nativeQuery = true)
    int fijarStockDia(@Param("id") Long id, @Param("n") int n);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE variantes_producto SET stock_actual = :n WHERE id = :id", nativeQuery = true)
    int ajustarStock(@Param("id") Long id, @Param("n") int n);

    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE variantes_producto SET stock_actual = stock_actual - :cant " +
            "WHERE id = :id AND stock_actual >= :cant AND disponible = true", nativeQuery = true)
    int descontarStock(@Param("id") Long id, @Param("cant") int cant);

    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE variantes_producto SET stock_actual = stock_actual + :cant WHERE id = :id", nativeQuery = true)
    int sumarStock(@Param("id") Long id, @Param("cant") int cant);
}
