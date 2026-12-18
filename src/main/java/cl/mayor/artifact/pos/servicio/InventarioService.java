package cl.mayor.artifact.pos.servicio;

import cl.mayor.artifact.pos.dominio.Usuario;
import cl.mayor.artifact.pos.dominio.Producto;
import cl.mayor.artifact.pos.dominio.VarianteProducto;
import cl.mayor.artifact.pos.repositorio.VarianteProductoRepository;
import cl.mayor.artifact.pos.web.dto.StockVista;
import cl.mayor.artifact.pos.web.dto.VarianteInventarioVista;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class InventarioService {
    private static final Logger log = LoggerFactory.getLogger(InventarioService.class);

    private final VarianteProductoRepository variantes;
    private final NotificadorTiempoReal notificador;

    public InventarioService(VarianteProductoRepository variantes, NotificadorTiempoReal notificador) {
        this.variantes = variantes;
        this.notificador = notificador;
    }

    @Transactional(readOnly = true)
    public List<VarianteInventarioVista> vista() {
        List<VarianteInventarioVista> out = new ArrayList<>();
        for (VarianteProducto v : variantes.findAllConProducto()) {
            if (Producto.CATEGORIA_ARCHIVO.equals(v.getProducto().getNombre())) continue;
            out.add(new VarianteInventarioVista(v.getId(), v.getCodigo(), v.getNombreVariante(),
                    v.getProducto().getNombre(), v.getPrecio(), v.getStockInicial(), v.getStockActual(),
                    Boolean.TRUE.equals(v.getDisponible())));
        }
        return out;
    }

    @Transactional
    public void fijarApertura(Map<Long, Integer> stocks, Usuario mod) {
        List<StockVista> eventos = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : stocks.entrySet()) {
            int n = e.getValue();
            if (n < 0) throw new IllegalArgumentException("El stock no puede ser negativo");
            if (variantes.fijarStockDia(e.getKey(), n) == 0) {
                throw new IllegalArgumentException("Variante inexistente: " + e.getKey());
            }
            eventos.add(stockDe(e.getKey()));
            log.info("[INVENTARIO] apertura user={} variante={} stock={}", mod.getUsername(), e.getKey(), n);
        }
        emitir(eventos);
    }

    @Transactional
    public void ajustar(Long varianteId, int nuevo, Usuario mod) {
        if (nuevo < 0) throw new IllegalArgumentException("El stock no puede ser negativo");
        if (variantes.ajustarStock(varianteId, nuevo) == 0) {
            throw new IllegalArgumentException("Variante inexistente: " + varianteId);
        }
        log.info("[INVENTARIO] ajuste user={} variante={} nuevo={}", mod.getUsername(), varianteId, nuevo);
        emitir(List.of(stockDe(varianteId)));
    }

    @Transactional
    public void toggleDisponible(Long varianteId, Usuario mod) {
        VarianteProducto v = variantes.findById(varianteId)
                .orElseThrow(() -> new IllegalArgumentException("Variante inexistente"));
        v.setDisponible(!Boolean.TRUE.equals(v.getDisponible()));
        variantes.save(v);
        log.info("[INVENTARIO] toggle user={} variante={} disponible={}",
                mod.getUsername(), varianteId, v.getDisponible());
        emitir(List.of(stockDe(varianteId)));
    }

    private StockVista stockDe(Long id) {
        VarianteProducto v = variantes.findById(id).orElseThrow();
        return new StockVista(v.getId(), v.getStockActual(), Boolean.TRUE.equals(v.getDisponible()));
    }

    private void emitir(List<StockVista> eventos) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eventos.forEach(notificador::stockCambio);
            }
        });
    }
}
