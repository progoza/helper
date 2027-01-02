package io.github.progoza.helper.rentcalc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Complete user-interaction contract used by the rentcalc workflow and service. */
public interface StatementPrompts {

    enum EditAction { KEEP, UPDATE, REMOVE }

    record FixedCostSummary(long id, String description, BigDecimal amount) {}
    record FixedCostValues(String description, BigDecimal amount) {}

    record MeteredCostSummary(long id, String description, String unitName,
            BigDecimal payPerUnit, BigDecimal anticipatedUsage) {}
    record MeteredCostValues(String description, String unitName,
            BigDecimal payPerUnit, BigDecimal anticipatedUsage) {}

    record MeterSummary(long id, String name, BigDecimal reading, BigDecimal usage) {}
    record MeterReadingInput(BigDecimal reading, boolean removed) {}
    record MeterValues(String name, BigDecimal reading, List<Long> meteredCostIds) {
        public MeterValues {
            meteredCostIds = List.copyOf(meteredCostIds);
        }
    }

    void showStartup(boolean silentDefaults);
    String selectReferenceStatement(List<String> availableStatements);
    String readFilePrefix();

    String readApartmentAddress(String defaultAddress);
    BigDecimal readRentAmount(BigDecimal defaultAmount);
    LocalDate readCreationDate();

    EditAction chooseFixedCostAction(FixedCostSummary cost);
    FixedCostValues readUpdatedFixedCost(FixedCostSummary previous);
    boolean askToAddFixedCosts();
    FixedCostValues readNewFixedCost();

    EditAction chooseMeteredCostAction(MeteredCostSummary cost);
    MeteredCostValues readUpdatedMeteredCost(MeteredCostSummary previous);
    boolean askToAddMeteredCosts();
    MeteredCostValues readNewMeteredCost();

    MeterReadingInput readExistingMeter(MeterSummary meter);
    boolean askToAddMeters();
    MeterValues readNewMeter(List<MeteredCostSummary> availableCosts);

    BigDecimal readDueAmount();
    int readFuturePaymentCount();
    String readComment();
}
