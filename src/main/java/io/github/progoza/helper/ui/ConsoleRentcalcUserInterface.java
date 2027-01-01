package io.github.progoza.helper.ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import io.github.progoza.helper.rentcalc.StatementPrompts;
import io.github.progoza.helper.rentcalc.StatementPrompts.EditAction;
import io.github.progoza.helper.rentcalc.StatementPrompts.FixedCostSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.FixedCostValues;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterReadingInput;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeterValues;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeteredCostSummary;
import io.github.progoza.helper.rentcalc.StatementPrompts.MeteredCostValues;

/** Terminal adapter for rentcalc prompts and output. */
public class ConsoleRentcalcUserInterface implements StatementPrompts {

    private final boolean silentDefaults;
    private final Scanner scanner = new Scanner(System.in);

    public ConsoleRentcalcUserInterface(boolean silentDefaults) {
        this.silentDefaults = silentDefaults;
    }

    @Override
    public void showStartup(boolean silentDefaults) {
        System.out.println("Rentcalc App, v1.2");
        if (silentDefaults) {
            System.out.println("Uzywam trybu silent - będę pobierał tylko konieczne dane - pozostałe pozostaną domyślne.");
        }
    }

    @Override
    public String selectReferenceStatement(List<String> files) {
        if (files.isEmpty()) {
            System.out.println("Na razie nie odnaleziono zadnych rozliczeń, trzeba wprowadzić pierwsze rozliczenie.");
            return null;
        }
        System.out.println("W bazie znajdują się następujące rozliczenia:");
        for (int i = 0; i < files.size(); i++) {
            System.out.println("  " + (i + 1) + " - " + files.get(i));
        }
        int selected = readInt("Wybierz poprzednie (referencyjne) rozliczenie, lub 0 jeśli chcesz zrobić nowe%s:\n> ", 1);
        return selected > 0 ? files.get(selected - 1) : null;
    }

    @Override
    public String readFilePrefix() {
        return readString("Podaj prefix pliku dla nowego rozliczenia (np. nazwe ulicy, etc):\n> ", null);
    }

    @Override
    public String readApartmentAddress(String defaultAddress) {
        return readString("Podaj adres mieszkania%s:\n> ", defaultAddress, true);
    }

    @Override
    public BigDecimal readRentAmount(BigDecimal defaultAmount) {
        return readBigDecimal("Podaj wysokość czynszu%s:\n> ", defaultAmount, true);
    }

    @Override
    public LocalDate readCreationDate() {
        System.out.print("Podaj datę stworzenia rozliczenia w formacie YYYY-MM-DD (domyślnie - bieżąca data)):\n> ");
        String value = scanner.nextLine();
        if (value.isBlank()) return LocalDate.now();
        String[] parts = value.split("-");
        return LocalDate.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
    }

    @Override
    public EditAction chooseFixedCostAction(FixedCostSummary cost) {
        System.out.println("  " + cost.id() + " - " + cost.description() + " : " + cost.amount());
        String option = readString("  Czy chcesz je (Z)mienic, (U)sunąć czy (N)ie zmieniać%s?\n> ", "N", true);
        if (option.equalsIgnoreCase("Z")) return EditAction.UPDATE;
        if (option.equalsIgnoreCase("U")) return EditAction.REMOVE;
        return EditAction.KEEP;
    }

    @Override
    public FixedCostValues readUpdatedFixedCost(FixedCostSummary previous) {
        String description = readString("Podaj nową nazwę dla kosztu stałego%s:\n> ", previous.description());
        BigDecimal amount = readBigDecimal("Podaj nową wysokość miesięczną kosztu stałego%s:\n> ", previous.amount());
        return new FixedCostValues(description, amount);
    }

    @Override
    public boolean askToAddFixedCosts() {
        return readString("  Czy chcesz chcesz dodać nowe koszty stałę (T)/(N)%s?\n> ", "N", true)
                .equalsIgnoreCase("Y");
    }

    @Override
    public FixedCostValues readNewFixedCost() {
        System.out.print("Podaj nazwę nowego kosztu stałego (lub pozostaw puste jeśli juz nie chcesz więcej dodawać):\n> ");
        String description = scanner.nextLine();
        if (description.equals("")) return null;
        BigDecimal amount = readBigDecimal("Podaj wysokość miesięczną kosztu stałego%s:\n> ", null);
        return new FixedCostValues(description, amount);
    }

    @Override
    public EditAction chooseMeteredCostAction(MeteredCostSummary cost) {
        System.out.println("  " + cost.id() + " - " + cost.description() + " : " + cost.payPerUnit() + "/" + cost.unitName());
        String option = readString("  Czy chcesz je (Z)mienic, (U)sunąć czy (N)ie zmieniać%s?\n> ", "N", true);
        if (option.equalsIgnoreCase("Z")) return EditAction.UPDATE;
        if (option.equalsIgnoreCase("U")) return EditAction.REMOVE;
        return EditAction.KEEP;
    }

    @Override
    public MeteredCostValues readUpdatedMeteredCost(MeteredCostSummary previous) {
        String description = readString("Podaj nową nazwę dla kosztu zmiennego%s:\n> ", previous.description());
        BigDecimal payPerUnit = readBigDecimal("Podaj nową wysokość ceny jednostki kosztu mierzonego%s:\n> ", previous.payPerUnit());
        BigDecimal anticipatedUsage = readBigDecimal("Podaj nową wysokość planowanego zuzycia miesięcznego%s:\n> ", previous.anticipatedUsage());
        String unitName = readString("Podaj nową nazwę jednostki%s:\n> ", previous.unitName());
        return new MeteredCostValues(description, unitName, payPerUnit, anticipatedUsage);
    }

    @Override
    public boolean askToAddMeteredCosts() {
        return readString("  Czy chcesz chcesz dodać nowe koszty licznikowe (T)/(N)%s?\n> ", "N", true)
                .equalsIgnoreCase("Y");
    }

    @Override
    public MeteredCostValues readNewMeteredCost() {
        System.out.print("Podaj nazwę nowego kosztu zmeinnego (lub pozostaw puste jeśli juz nie chcesz więcej dodawać):\n> ");
        String description = scanner.nextLine();
        if (description.equals("")) return null;
        BigDecimal payPerUnit = readBigDecimal("Podaj wysokość ceny jednostki nowego kosztu mierzonego%s:\n> ", null);
        BigDecimal anticipatedUsage = readBigDecimal("Podaj wysokość planowanego zuzycia miesięcznego%s:\n> ", null);
        System.out.print("Podaj nazwę jednostki:\n> ");
        String unitName = scanner.nextLine();
        return new MeteredCostValues(description, unitName, payPerUnit, anticipatedUsage);
    }

    @Override
    public MeterReadingInput readExistingMeter(MeterSummary meter) {
        BigDecimal reading = readBigDecimal("  " + meter.id() + " - " + meter.name()
                + "(poprzedni odczyt: " + meter.reading() + ")\n> ", meter.usage());
        boolean removed = readString("Oznaczyć ten licznik jako usunięty? (T)/(N)%s?\n> ", "N", true)
                .equalsIgnoreCase("Y");
        return new MeterReadingInput(reading, removed);
    }

    @Override
    public boolean askToAddMeters() {
        return readString("  Czy chcesz chcesz dodać nowe liczniki (T)/(N)%s?\n> ", "N", true)
                .equalsIgnoreCase("Y");
    }

    @Override
    public MeterValues readNewMeter(List<MeteredCostSummary> availableCosts) {
        System.out.print("Podaj nazwę licznika (lub pozostaw puste jeśli juz nie chcesz więcej dodawać):\n> ");
        String name = scanner.nextLine();
        if (name.equals("")) return null;
        BigDecimal reading = readBigDecimal("Podaj odczyt licznika%s:\n> ", null);
        System.out.println("Zdefiniuj jakie zmienne koszty mierzy licznik (podaj ID oddzielone przecinkiem):");
        for (MeteredCostSummary cost : availableCosts) {
            System.out.println("  " + cost.id() + " - " + cost.description());
        }
        System.out.print("> ");
        String ids = scanner.nextLine();
        List<Long> meteredCostIds = new ArrayList<>();
        if (!ids.isBlank()) {
            for (String id : ids.split(",")) {
                meteredCostIds.add(Long.parseLong(id.trim()));
            }
        }
        return new MeterValues(name, reading, meteredCostIds);
    }

    @Override
    public BigDecimal readDueAmount() {
        return readBigDecimal("Podaj kwote zaległej płatności (lub pozostaw puste, jeśli nie ma zaległości):\n> ", BigDecimal.ZERO, true);
    }

    @Override
    public int readFuturePaymentCount() {
        return readInt("Podaj na ile miesięcy do przodu zrobić rozliczenie%s:\n> ", 3, true);
    }

    @Override
    public String readComment() {
        return readString("Podaj wolny komentarz do rozliczenia (pusty aby pominąć):\n> ", null, true);
    }

    private BigDecimal readBigDecimal(String prompt, BigDecimal defaultValue) {
        return readBigDecimal(prompt, defaultValue, false);
    }

    private BigDecimal readBigDecimal(String prompt, BigDecimal defaultValue, boolean silentDefault) {
        if (silentDefault && silentDefaults) return defaultValue;
        System.out.print(String.format(prompt, defaultValue != null ? " (domyśln.: " + defaultValue + ")" : ""));
        String value = scanner.nextLine().replace(",", ".");
        return value.isBlank() ? defaultValue : new BigDecimal(value);
    }

    private int readInt(String prompt, Integer defaultValue) {
        return readInt(prompt, defaultValue, false);
    }

    private int readInt(String prompt, Integer defaultValue, boolean silentDefault) {
        if (silentDefault && silentDefaults) return defaultValue == null ? 0 : defaultValue;
        System.out.print(String.format(prompt, defaultValue != null ? " (domyśln.: " + defaultValue + ")" : ""));
        String value = scanner.nextLine();
        return value.isBlank() ? (defaultValue == null ? 0 : defaultValue) : Integer.parseInt(value);
    }

    private String readString(String prompt, String defaultValue) {
        return readString(prompt, defaultValue, false);
    }

    private String readString(String prompt, String defaultValue, boolean silentDefault) {
        if (silentDefault && silentDefaults) return defaultValue;
        System.out.print(String.format(prompt, defaultValue != null ? " (domyśln.: " + defaultValue + ")" : ""));
        String value = scanner.nextLine();
        return value.isBlank() ? defaultValue : value;
    }
}
