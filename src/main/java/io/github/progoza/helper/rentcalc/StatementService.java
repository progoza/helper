package io.github.progoza.helper.rentcalc;

import java.util.ArrayList;
import java.util.List;

import io.github.progoza.helper.rentcalc.StatementPrompts.EditAction;
import io.github.progoza.helper.rentcalc.StatementPrompts.FixedCostSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.FixedCostValues;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterReadingInput;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterValues;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeteredCostSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeteredCostValues;
import io.github.progoza.helper.rentcalc.model.Apartament;
import io.github.progoza.helper.rentcalc.model.FixedCost;
import io.github.progoza.helper.rentcalc.model.Meter;
import io.github.progoza.helper.rentcalc.model.MeteredCost;
import io.github.progoza.helper.rentcalc.model.Statement;

/** Owns statement editing rules and builds the next domain statement. */
public class StatementService {

    private final StatementPrompts prompts;

    public StatementService(StatementPrompts prompts) {
        this.prompts = prompts;
    }

    public Statement createStatement(Statement previous) {
        Statement statement = new Statement();
        statement.setApartament(createApartment(previous));
        statement.setCreationDate(prompts.readCreationDate());

        addFixedCosts(previous, statement);
        addMeteredCosts(previous, statement);
        addMeters(previous, statement);

        statement.setDueAmount(prompts.readDueAmount());
        if (previous != null) {
            statement.setNumberOfFuturePayments(prompts.readFuturePaymentCount());
            while (true) {
                String comment = prompts.readComment();
                if (comment == null || comment.isBlank()) break;
                statement.getFreeComments().add(comment);
            }
        }
        return statement;
    }

    private Apartament createApartment(Statement previous) {
        String oldAddress = previous == null || previous.getApartament() == null
                ? null : previous.getApartament().getAddress();
        var oldRent = previous == null || previous.getApartament() == null
                ? null : previous.getApartament().getRentAmount();
        Apartament apartment = new Apartament();
        apartment.setAddress(prompts.readApartmentAddress(oldAddress));
        apartment.setRentAmount(prompts.readRentAmount(oldRent));
        return apartment;
    }

    private void addFixedCosts(Statement previous, Statement target) {
        if (previous != null) {
            for (FixedCost old : previous.getFixedCosts()) {
                if (old.isRemoved()) continue;
                FixedCostSummary summary = summarize(old);
                EditAction action = prompts.chooseFixedCostAction(summary);
                if (action == EditAction.REMOVE) {
                    target.getFixedCosts().add(copyFixedCost(old, true));
                } else if (action == EditAction.UPDATE) {
                    target.getFixedCosts().add(updateFixedCost(old, prompts.readUpdatedFixedCost(summary)));
                } else {
                    target.getFixedCosts().add(copyFixedCost(old, false));
                }
            }
            if (!prompts.askToAddFixedCosts()) return;
        }

        long nextId = nextFixedCostId(previous);
        while (true) {
            FixedCostValues values = prompts.readNewFixedCost();
            if (values == null) break;
            FixedCost cost = new FixedCost();
            cost.setId(nextId++);
            cost.setDescription(values.description());
            cost.setAmount(values.amount());
            cost.setChanged(true);
            target.getFixedCosts().add(cost);
        }
    }

    private void addMeteredCosts(Statement previous, Statement target) {
        if (previous != null) {
            for (MeteredCost old : previous.getMeteredCosts()) {
                if (old.isRemoved()) continue;
                MeteredCostSummary summary = summarize(old);
                EditAction action = prompts.chooseMeteredCostAction(summary);
                if (action == EditAction.REMOVE) {
                    target.getMeteredCosts().add(copyMeteredCost(old, true));
                } else if (action == EditAction.UPDATE) {
                    target.getMeteredCosts().add(updateMeteredCost(old, prompts.readUpdatedMeteredCost(summary)));
                } else {
                    target.getMeteredCosts().add(copyMeteredCost(old, false));
                }
            }
            if (!prompts.askToAddMeteredCosts()) return;
        }

        long nextId = nextMeteredCostId(previous);
        while (true) {
            MeteredCostValues values = prompts.readNewMeteredCost();
            if (values == null) break;
            MeteredCost cost = new MeteredCost();
            cost.setId(nextId++);
            cost.setDescription(values.description());
            cost.setUnitName(values.unitName());
            cost.setPayPerUnit(values.payPerUnit());
            cost.setPayPerUnitBeforeChange(values.payPerUnit());
            cost.setAnticipatedUsage(values.anticipatedUsage());
            cost.setChanged(true);
            target.getMeteredCosts().add(cost);
        }
    }

    private void addMeters(Statement previous, Statement target) {
        if (previous != null) {
            for (Meter old : previous.getMeters()) {
                if (old.isRemoved()) continue;
                MeterSummary summary = summarize(old);
                MeterReadingInput input = prompts.readExistingMeter(summary);
                Meter meter = new Meter();
                meter.setId(old.getId());
                meter.setName(old.getName());
                meter.setReading(input.reading());
                meter.setMeteredCosts(new ArrayList<>(old.getMeteredCosts()));
                meter.setRemoved(input.removed());
                target.getMeters().add(meter);
            }
            if (!prompts.askToAddMeters()) return;
        }

        long nextId = nextMeterId(previous);
        List<MeteredCostSummary> availableCosts = target.getMeteredCosts().stream()
                .map(this::summarize)
                .toList();
        while (true) {
            MeterValues values = prompts.readNewMeter(availableCosts);
            if (values == null) break;
            Meter meter = new Meter();
            meter.setId(nextId++);
            meter.setName(values.name());
            meter.setReading(values.reading());
            List<Long> validCostIds = values.meteredCostIds().stream()
                    .filter(id -> availableCosts.stream().anyMatch(cost -> cost.id() == id))
                    .toList();
            meter.setMeteredCosts(new ArrayList<>(validCostIds));
            target.getMeters().add(meter);
        }
    }

    private FixedCostSummary summarize(FixedCost cost) {
        return new FixedCostSummary(cost.getId(), cost.getDescription(), cost.getAmount());
    }

    private MeteredCostSummary summarize(MeteredCost cost) {
        return new MeteredCostSummary(cost.getId(), cost.getDescription(), cost.getUnitName(),
                cost.getPayPerUnit(), cost.getAnticipatedUsage());
    }

    private MeterSummary summarize(Meter meter) {
        return new MeterSummary(meter.getId(), meter.getName(), meter.getReading(), meter.getUsage());
    }

    private FixedCost copyFixedCost(FixedCost old, boolean removed) {
        FixedCost cost = new FixedCost();
        cost.setId(old.getId());
        cost.setDescription(old.getDescription());
        cost.setAmount(old.getAmount());
        cost.setRemoved(removed);
        return cost;
    }

    private FixedCost updateFixedCost(FixedCost old, FixedCostValues values) {
        FixedCost cost = new FixedCost();
        cost.setId(old.getId());
        cost.setDescription(values.description());
        cost.setAmount(values.amount());
        cost.setChanged(true);
        return cost;
    }

    private MeteredCost copyMeteredCost(MeteredCost old, boolean removed) {
        MeteredCost cost = new MeteredCost();
        cost.setId(old.getId());
        cost.setDescription(old.getDescription());
        cost.setUnitName(old.getUnitName());
        cost.setPayPerUnit(old.getPayPerUnit());
        cost.setAnticipatedUsage(old.getAnticipatedUsage());
        cost.setRemoved(removed);
        return cost;
    }

    private MeteredCost updateMeteredCost(MeteredCost old, MeteredCostValues values) {
        MeteredCost cost = new MeteredCost();
        cost.setId(old.getId());
        cost.setDescription(values.description());
        cost.setUnitName(values.unitName());
        cost.setPayPerUnit(values.payPerUnit());
        cost.setAnticipatedUsage(values.anticipatedUsage());
        cost.setChanged(true);
        if (old.getPayPerUnit() != null && old.getPayPerUnit().compareTo(values.payPerUnit()) != 0) {
            cost.setPayPerUnitBeforeChange(old.getPayPerUnit());
        } else {
            cost.setPayPerUnitBeforeChange(values.payPerUnit());
        }
        return cost;
    }

    private long nextFixedCostId(Statement previous) {
        return previous == null ? 1 : previous.getFixedCosts().stream().mapToLong(FixedCost::getId).max().orElse(0) + 1;
    }

    private long nextMeteredCostId(Statement previous) {
        return previous == null ? 1 : previous.getMeteredCosts().stream().mapToLong(MeteredCost::getId).max().orElse(0) + 1;
    }

    private long nextMeterId(Statement previous) {
        return previous == null ? 1 : previous.getMeters().stream().mapToLong(Meter::getId).max().orElse(0) + 1;
    }
}
