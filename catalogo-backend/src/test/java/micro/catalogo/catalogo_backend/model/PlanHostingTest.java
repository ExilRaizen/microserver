package micro.catalogo.catalogo_backend.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanHostingTest {

    private PlanHosting plan(int stock) {
        return new PlanHosting("Plan Web Basico", "Web", 2, 1, 3990.0, true, stock);
    }

    @Test
    void descontarStockRestaLaCantidad() {
        PlanHosting plan = plan(10);
        plan.descontarStock(2);
        assertEquals(8, plan.getStock());
        assertTrue(plan.getDisponible());
    }

    @Test
    void alLlegarACeroQuedaNoDisponible() {
        PlanHosting plan = plan(1);
        plan.descontarStock(1);
        assertEquals(0, plan.getStock());
        assertFalse(plan.getDisponible());
    }

    @Test
    void elStockNuncaQuedaNegativo() {
        PlanHosting plan = plan(2);
        plan.descontarStock(5);
        assertEquals(0, plan.getStock());
    }
}
