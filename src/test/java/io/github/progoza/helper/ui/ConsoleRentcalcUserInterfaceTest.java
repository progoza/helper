package io.github.progoza.helper.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.progoza.helper.rentcalc.StatementPrompts.EditAction;
import io.github.progoza.helper.rentcalc.StatementPrompts.FixedCostSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterReadingInput;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterValues;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeteredCostSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeteredCostValues;

class ConsoleRentcalcUserInterfaceTest {

    private InputStream originalIn;
    private PrintStream originalOut;
    private ByteArrayOutputStream capturedOut;

    @BeforeEach
    void captureConsole() {
        originalIn = System.in;
        originalOut = System.out;
        capturedOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(capturedOut, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restoreConsole() {
        System.setIn(originalIn);
        System.setOut(originalOut);
    }

    private ConsoleRentcalcUserInterface ui(String input, boolean silentDefaults) {
        System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
        return new ConsoleRentcalcUserInterface(silentDefaults);
    }

    private String output() {
        return capturedOut.toString(StandardCharsets.UTF_8);
    }

    @Test
    void startupWritesBannerAndSilentModeMessage() {
        ConsoleRentcalcUserInterface ui = ui("", true);

        ui.showStartup(true);

        assertThat(output()).contains("Rentcalc App, v1.2", "Uzywam trybu silent");
    }

    @Test
    void selectingReferenceStatementReturnsTheChosenFilename() {
        ConsoleRentcalcUserInterface ui = ui("2\n", false);

        String selected = ui.selectReferenceStatement(List.of("flat-2025-01.json", "flat-2025-02.json"));

        assertThat(selected).isEqualTo("flat-2025-02.json");
        assertThat(output()).contains("1 - flat-2025-01.json", "2 - flat-2025-02.json");
    }

    @Test
    void emptyHistoryDoesNotAskForASelection() {
        ConsoleRentcalcUserInterface ui = ui("", false);

        assertThat(ui.selectReferenceStatement(List.of())).isNull();

        assertThat(output()).contains("trzeba wprowadzić pierwsze rozliczenie");
    }

    @Test
    void silentDefaultsReturnApartmentValuesWithoutReadingInput() {
        ConsoleRentcalcUserInterface ui = ui("", true);

        assertThat(ui.readApartmentAddress("Example Street 1")).isEqualTo("Example Street 1");
        assertThat(ui.readRentAmount(new BigDecimal("1234.50"))).isEqualByComparingTo("1234.50");
        assertThat(output()).isEmpty();
    }

    @Test
    void parsesDecimalCommaAndIsoCreationDate() {
        ConsoleRentcalcUserInterface ui = ui("12,50\n2026-03-04\n", false);

        assertThat(ui.readRentAmount(null)).isEqualByComparingTo("12.50");
        assertThat(ui.readCreationDate()).isEqualTo(LocalDate.of(2026, 3, 4));
    }

    @Test
    void fixedCostChoiceAndUpdatedValuesAreReturned() {
        ConsoleRentcalcUserInterface ui = ui("Z\nWater\n42,15\n", false);
        FixedCostSummary previous = new FixedCostSummary(7, "Old name", new BigDecimal("40.00"));

        assertThat(ui.chooseFixedCostAction(previous)).isEqualTo(EditAction.UPDATE);
        var updated = ui.readUpdatedFixedCost(previous);

        assertThat(updated.description()).isEqualTo("Water");
        assertThat(updated.amount()).isEqualByComparingTo("42.15");
    }

    @Test
    void readsNewMeteredCostValues() {
        ConsoleRentcalcUserInterface ui = ui("Water\n1,25\n2,5\nm3\n", false);

        MeteredCostValues values = ui.readNewMeteredCost();

        assertThat(values.description()).isEqualTo("Water");
        assertThat(values.payPerUnit()).isEqualByComparingTo("1.25");
        assertThat(values.anticipatedUsage()).isEqualByComparingTo("2.5");
        assertThat(values.unitName()).isEqualTo("m3");
    }

    @Test
    void existingMeterUsesDefaultReadingAndReturnsRemovalChoice() {
        ConsoleRentcalcUserInterface ui = ui("\nY\n", false);
        MeterSummary meter = new MeterSummary(3, "Cold water", new BigDecimal("20"), new BigDecimal("4.5"));

        MeterReadingInput input = ui.readExistingMeter(meter);

        assertThat(input.reading()).isEqualByComparingTo("4.5");
        assertThat(input.removed()).isTrue();
    }

    @Test
    void newMeterReturnsTheSelectedMeteredCostIds() {
        ConsoleRentcalcUserInterface ui = ui("Cold water\n10,5\n2,4\n", false);
        List<MeteredCostSummary> costs = List.of(
                new MeteredCostSummary(2, "Cold water", "m3", new BigDecimal("1.2"), new BigDecimal("3")),
                new MeteredCostSummary(4, "Hot water", "m3", new BigDecimal("2.1"), new BigDecimal("2")));

        MeterValues meter = ui.readNewMeter(costs);

        assertThat(meter.name()).isEqualTo("Cold water");
        assertThat(meter.reading()).isEqualByComparingTo("10.5");
        assertThat(meter.meteredCostIds()).containsExactly(2L, 4L);
        assertThat(output()).contains("2 - Cold water", "4 - Hot water");
    }

    @Test
    void readsDueAmountFuturePaymentCountAndComments() {
        ConsoleRentcalcUserInterface ui = ui("5,25\n4\nnote\n\n", false);

        assertThat(ui.readDueAmount()).isEqualByComparingTo("5.25");
        assertThat(ui.readFuturePaymentCount()).isEqualTo(4);
        assertThat(ui.readComment()).isEqualTo("note");
        assertThat(ui.readComment()).isNull();
    }
}
