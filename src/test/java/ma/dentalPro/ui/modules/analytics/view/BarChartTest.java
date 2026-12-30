package ma.dentalPro.ui.modules.analytics.view;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BarChartTest {

    @Test void theTopOfTheAxisIsARoundNumberAboveTheBiggestBar() {
        assertEquals(1000.0, BarChart.niceMax(750.5), 0.0001);
        assertEquals(2000.0, BarChart.niceMax(1050.5), 0.0001);
        assertEquals(5000.0, BarChart.niceMax(2299), 0.0001);
        assertEquals(50000.0, BarChart.niceMax(21000), 0.0001);
        assertEquals(10.0, BarChart.niceMax(5.1), 0.0001);
        assertEquals(5.0, BarChart.niceMax(5), 0.0001);
    }

    @Test void labelsAreThinnedOutWhenThereAreTooManyBars() {
        assertEquals(1, BarChart.labelStep(7, 600));
        assertEquals(4, BarChart.labelStep(31, 600));
        assertEquals(7, BarChart.labelStep(62, 600));
        assertEquals(1, BarChart.labelStep(1, 10));
    }
}
