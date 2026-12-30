package ma.dentalPro.domain.invoice;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BillableConsultationTest {

    @Test
    void nullProceduresBecomeAnEmptyList() {
        assertTrue(new BillableConsultation(1L, true, null)
                .procedures().isEmpty());
    }

    @Test
    void proceduresAreCopiedAndImmutable() {
        List<InvoiceLine> source = new ArrayList<>();
        source.add(new InvoiceLine());

        BillableConsultation consultation =
                new BillableConsultation(1L, true, source);

        source.clear();

        assertEquals(1, consultation.procedures().size());
        assertThrows(UnsupportedOperationException.class,
                () -> consultation.procedures().add(new InvoiceLine()));
    }
}
