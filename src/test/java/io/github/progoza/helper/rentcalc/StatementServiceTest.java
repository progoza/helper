package io.github.progoza.helper.rentcalc;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.progoza.helper.rentcalc.StatementPrompts.EditAction;
import io.github.progoza.helper.rentcalc.StatementPrompts.FixedCostSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.FixedCostValues;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterReadingInput;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterValues;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeteredCostSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeteredCostValues;
import io.github.progoza.helper.rentcalc.model.FixedCost;
import io.github.progoza.helper.rentcalc.model.Meter;
import io.github.progoza.helper.rentcalc.model.MeteredCost;
import io.github.progoza.helper.rentcalc.model.Statement;

class StatementServiceTest {

    @Test
    void createsFirstStatementAndAssignsIdsToNewRecords() {
        FakePrompts prompts = new FakePrompts();
        prompts.address = "Main Street 1";
        prompts.rent = new BigDecimal("1200.00");
        prompts.creationDate = LocalDate.of(2026, 1, 15);
        prompts.fixedToAdd.add(new FixedCostValues("Cleaning", new BigDecimal("30.00")));
        prompts.meteredToAdd.add(new MeteredCostValues("Water", "m3",
                new BigDecimal("2.50"), new BigDecimal("3.0")));
        prompts.metersToAdd.add(new MeterValues("Cold water", new BigDecimal("14.5"), List.of(1L, 999L)));
        prompts.dueAmount = BigDecimal.ZERO;

        Statement statement = new StatementService(prompts).createStatement(null);

        assertThat(statement.getApartament().getAddress()).isEqualTo("Main Street 1");
        assertThat(statement.getApartament().getRentAmount()).isEqualByComparingTo("1200.00");
        assertThat(statement.getCreationDate()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(statement.getFixedCosts()).hasSize(1);
        assertThat(statement.getFixedCosts().getFirst().getId()).isEqualTo(1L);
        assertThat(statement.getFixedCosts().getFirst().isChanged()).isTrue();
        assertThat(statement.getMeteredCosts()).hasSize(1);
        assertThat(statement.getMeteredCosts().getFirst().getId()).isEqualTo(1L);
        assertThat(statement.getMeteredCosts().getFirst().getPayPerUnitBeforeChange()).isEqualByComparingTo("2.50");
        assertThat(statement.getMeters()).hasSize(1);
        assertThat(statement.getMeters().getFirst().getId()).isEqualTo(1L);
        assertThat(statement.getMeters().getFirst().getMeteredCosts()).containsExactly(1L);
        assertThat(statement.getNumberOfFuturePayments()).isZero();
        assertThat(statement.getFreeComments()).isEmpty();
    }

    @Test
    void appliesPriorStatementEditsAndAssociatesNewMetersWithAssignedCostIds() {
        Statement previous = previousStatement();
        FakePrompts prompts = new FakePrompts();
        prompts.address = "New address";
        prompts.rent = new BigDecimal("1500.00");
        prompts.creationDate = LocalDate.of(2026, 2, 15);
        prompts.fixedActions.put(1L, EditAction.UPDATE);
        prompts.fixedActions.put(3L, EditAction.REMOVE);
        prompts.fixedUpdates.put(1L, new FixedCostValues("Updated rent", new BigDecimal("110.00")));
        prompts.addFixed = true;
        prompts.fixedToAdd.add(new FixedCostValues("New fixed cost", new BigDecimal("12.00")));

        prompts.meteredActions.put(2L, EditAction.UPDATE);
        prompts.meteredActions.put(4L, EditAction.KEEP);
        prompts.meteredUpdates.put(2L, new MeteredCostValues("Gas", "m3",
                new BigDecimal("4.00"), new BigDecimal("8.0")));
        prompts.addMetered = true;
        prompts.meteredToAdd.add(new MeteredCostValues("New water", "m3",
                new BigDecimal("3.00"), new BigDecimal("2.0")));

        prompts.meterReadings.put(5L, new MeterReadingInput(new BigDecimal("15.0"), true));
        prompts.addMeters = true;
        prompts.metersToAdd.add(new MeterValues("New meter", new BigDecimal("7.5"), List.of(10L, 4L, 999L)));
        prompts.dueAmount = new BigDecimal("5.00");
        prompts.futurePaymentCount = 3;
        prompts.comments.add("Please pay by the 10th");

        Statement statement = new StatementService(prompts).createStatement(previous);

        assertThat(statement.getFixedCosts()).extracting(FixedCost::getId).containsExactly(1L, 3L, 8L);
        assertThat(statement.getFixedCosts().get(0).getDescription()).isEqualTo("Updated rent");
        assertThat(statement.getFixedCosts().get(0).isChanged()).isTrue();
        assertThat(statement.getFixedCosts().get(1).isRemoved()).isTrue();
        assertThat(statement.getFixedCosts().get(2).getDescription()).isEqualTo("New fixed cost");

        assertThat(statement.getMeteredCosts()).extracting(MeteredCost::getId).containsExactly(2L, 4L, 10L);
        MeteredCost changedCost = statement.getMeteredCosts().get(0);
        assertThat(changedCost.getPayPerUnit()).isEqualByComparingTo("4.00");
        assertThat(changedCost.getPayPerUnitBeforeChange()).isEqualByComparingTo("3.00");
        assertThat(statement.getMeteredCosts().get(1).getPayPerUnitBeforeChange()).isNull();

        assertThat(statement.getMeters()).extracting(Meter::getId).containsExactly(5L, 9L);
        assertThat(statement.getMeters().get(0).isRemoved()).isTrue();
        assertThat(statement.getMeters().get(0).getMeteredCosts()).containsExactly(2L, 4L);
        assertThat(statement.getMeters().get(1).getMeteredCosts()).containsExactly(10L, 4L);
        assertThat(prompts.availableCosts).extracting(MeteredCostSummary::id).containsExactly(2L, 4L, 10L);
        assertThat(statement.getDueAmount()).isEqualByComparingTo("5.00");
        assertThat(statement.getNumberOfFuturePayments()).isEqualTo(3);
        assertThat(statement.getFreeComments()).containsExactly("Please pay by the 10th");
    }

    private Statement previousStatement() {
        Statement previous = new Statement();
        previous.setCreationDate(LocalDate.of(2026, 1, 15));

        FixedCost rent = new FixedCost();
        rent.setId(1L);
        rent.setDescription("Old rent");
        rent.setAmount(new BigDecimal("100.00"));
        previous.getFixedCosts().add(rent);
        FixedCost removedFixed = new FixedCost();
        removedFixed.setId(3L);
        removedFixed.setDescription("Old removed");
        removedFixed.setAmount(BigDecimal.ONE);
        previous.getFixedCosts().add(removedFixed);
        FixedCost historicalFixed = new FixedCost();
        historicalFixed.setId(7L);
        historicalFixed.setRemoved(true);
        previous.getFixedCosts().add(historicalFixed);

        MeteredCost gas = new MeteredCost();
        gas.setId(2L);
        gas.setDescription("Old gas");
        gas.setUnitName("m3");
        gas.setPayPerUnit(new BigDecimal("3.00"));
        gas.setAnticipatedUsage(new BigDecimal("5.0"));
        previous.getMeteredCosts().add(gas);
        MeteredCost water = new MeteredCost();
        water.setId(4L);
        water.setDescription("Water");
        water.setUnitName("m3");
        water.setPayPerUnit(new BigDecimal("2.00"));
        water.setAnticipatedUsage(new BigDecimal("3.0"));
        previous.getMeteredCosts().add(water);
        MeteredCost historicalMetered = new MeteredCost();
        historicalMetered.setId(9L);
        historicalMetered.setRemoved(true);
        previous.getMeteredCosts().add(historicalMetered);

        Meter meter = new Meter();
        meter.setId(5L);
        meter.setName("Existing meter");
        meter.setReading(new BigDecimal("12.0"));
        meter.getMeteredCosts().addAll(List.of(2L, 4L));
        previous.getMeters().add(meter);
        Meter historicalMeter = new Meter();
        historicalMeter.setId(8L);
        historicalMeter.setRemoved(true);
        previous.getMeters().add(historicalMeter);
        return previous;
    }

    private static class FakePrompts implements StatementPrompts {
        private String address;
        private BigDecimal rent;
        private LocalDate creationDate = LocalDate.of(2026, 1, 1);
        private BigDecimal dueAmount = BigDecimal.ZERO;
        private int futurePaymentCount = 3;

        private final Map<Long, EditAction> fixedActions = new HashMap<>();
        private final Map<Long, FixedCostValues> fixedUpdates = new HashMap<>();
        private final List<FixedCostValues> fixedToAdd = new ArrayList<>();
        private int fixedIndex;
        private boolean addFixed;

        private final Map<Long, EditAction> meteredActions = new HashMap<>();
        private final Map<Long, MeteredCostValues> meteredUpdates = new HashMap<>();
        private final List<MeteredCostValues> meteredToAdd = new ArrayList<>();
        private int meteredIndex;
        private boolean addMetered;

        private final Map<Long, MeterReadingInput> meterReadings = new HashMap<>();
        private final List<MeterValues> metersToAdd = new ArrayList<>();
        private int meterIndex;
        private boolean addMeters;
        private final List<String> comments = new ArrayList<>();
        private int commentIndex;
        private List<MeteredCostSummary> availableCosts = List.of();

        @Override public void showStartup(boolean silentDefaults) {}
        @Override public String selectReferenceStatement(List<String> availableStatements) { return null; }
        @Override public String readFilePrefix() { return "test"; }
        @Override public String readApartmentAddress(String defaultAddress) { return address != null ? address : defaultAddress; }
        @Override public BigDecimal readRentAmount(BigDecimal defaultAmount) { return rent != null ? rent : defaultAmount; }
        @Override public LocalDate readCreationDate() { return creationDate; }
        @Override public EditAction chooseFixedCostAction(FixedCostSummary cost) { return fixedActions.getOrDefault(cost.id(), EditAction.KEEP); }
        @Override public FixedCostValues readUpdatedFixedCost(FixedCostSummary previous) { return fixedUpdates.get(previous.id()); }
        @Override public boolean askToAddFixedCosts() { return addFixed; }
        @Override public FixedCostValues readNewFixedCost() { return fixedIndex < fixedToAdd.size() ? fixedToAdd.get(fixedIndex++) : null; }
        @Override public EditAction chooseMeteredCostAction(MeteredCostSummary cost) { return meteredActions.getOrDefault(cost.id(), EditAction.KEEP); }
        @Override public MeteredCostValues readUpdatedMeteredCost(MeteredCostSummary previous) { return meteredUpdates.get(previous.id()); }
        @Override public boolean askToAddMeteredCosts() { return addMetered; }
        @Override public MeteredCostValues readNewMeteredCost() { return meteredIndex < meteredToAdd.size() ? meteredToAdd.get(meteredIndex++) : null; }
        @Override public MeterReadingInput readExistingMeter(MeterSummary meter) {
            return meterReadings.getOrDefault(meter.id(), new MeterReadingInput(meter.usage(), false));
        }
        @Override public boolean askToAddMeters() { return addMeters; }
        @Override public MeterValues readNewMeter(List<MeteredCostSummary> availableCosts) {
            this.availableCosts = availableCosts;
            return meterIndex < metersToAdd.size() ? metersToAdd.get(meterIndex++) : null;
        }
        @Override public BigDecimal readDueAmount() { return dueAmount; }
        @Override public int readFuturePaymentCount() { return futurePaymentCount; }
        @Override public String readComment() { return commentIndex < comments.size() ? comments.get(commentIndex++) : null; }
    }
}
