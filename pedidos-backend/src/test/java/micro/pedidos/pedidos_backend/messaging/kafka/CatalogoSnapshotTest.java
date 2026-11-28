package micro.pedidos.pedidos_backend.messaging.kafka;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogoSnapshotTest {

    private PlanActualizadoEvento plan(long id, String nombre, int stock) {
        return new PlanActualizadoEvento(id, nombre, "Web", 2, 1, 3990.0, stock > 0, stock, LocalDateTime.now());
    }

    @Test
    void buscaPorNombreSinImportarMayusculas() {
        CatalogoSnapshot snapshot = new CatalogoSnapshot();
        snapshot.actualizar("1", plan(1, "Plan Web Basico", 5));
        assertTrue(snapshot.buscarPorNombre("plan web basico").isPresent());
    }

    @Test
    void elUltimoEventoReemplazaAlAnterior() {
        CatalogoSnapshot snapshot = new CatalogoSnapshot();
        snapshot.actualizar("1", plan(1, "Plan Web Basico", 5));
        snapshot.actualizar("1", plan(1, "Plan Web Basico", 0));
        assertEquals(1, snapshot.cantidad());
        assertEquals(0, snapshot.buscarPorNombre("Plan Web Basico").orElseThrow().stock());
    }

    @Test
    void unTombstoneSacaElPlan() {
        CatalogoSnapshot snapshot = new CatalogoSnapshot();
        snapshot.actualizar("1", plan(1, "Plan Web Basico", 5));
        snapshot.eliminar("1");
        assertEquals(0, snapshot.cantidad());
    }
}
