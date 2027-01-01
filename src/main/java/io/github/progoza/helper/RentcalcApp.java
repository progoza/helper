package io.github.progoza.helper;

import java.util.List;

import io.github.progoza.helper.model.Settings;
import io.github.progoza.helper.rentcalc.Calculator;
import io.github.progoza.helper.rentcalc.LoadSave;
import io.github.progoza.helper.rentcalc.MarkdownExport;
import io.github.progoza.helper.rentcalc.StatementPrompts;
import io.github.progoza.helper.rentcalc.StatementService;
import io.github.progoza.helper.rentcalc.model.Statement;
import io.github.progoza.helper.ui.ConsoleRentcalcUserInterface;

/** Coordinates statement entry, calculation, report generation, and persistence. */
public class RentcalcApp {

    private final StatementPrompts userInterface;
    private final Settings settings;

    public RentcalcApp(boolean silentDefaults, Settings settings) {
        this(new ConsoleRentcalcUserInterface(silentDefaults), settings);
    }

    public RentcalcApp(StatementPrompts userInterface, Settings settings) {
        this.userInterface = userInterface;
        this.settings = settings;
    }

    public static void main(String[] args) {
        boolean silentDefaults = List.of(args).stream()
                .anyMatch(x -> x.equals("-silent") || x.equals("-S"));
        StatementPrompts userInterface = new ConsoleRentcalcUserInterface(silentDefaults);
        userInterface.showStartup(silentDefaults);
        new RentcalcApp(userInterface, new Settings()).run();
    }

    public void run() {
        LoadSave loaderSaver = new LoadSave();
        List<String> files = loaderSaver.listStaments(settings.getStatementDir());
        String oldStatementFileName = userInterface.selectReferenceStatement(files);
        boolean hasReferenceStatement = oldStatementFileName != null && !oldStatementFileName.isBlank();

        Statement oldStatement = null;
        String filePrefix;
        if (hasReferenceStatement) {
            oldStatement = loaderSaver.loadStatement(settings.getStatementDir(), oldStatementFileName);
            filePrefix = oldStatementFileName.split("-")[0];
        } else {
            filePrefix = userInterface.readFilePrefix();
            loaderSaver.setFilePrefix(filePrefix);
        }

        Statement newStatement = new StatementService(userInterface).createStatement(oldStatement);
        if (hasReferenceStatement) {
            Calculator calculator = new Calculator();
            calculator.setOldStatement(oldStatement);
            calculator.setNewStatement(newStatement);
            calculator.calculate();
            MarkdownExport.exportMarkdown(settings.getMdDir(), filePrefix, newStatement);
        }
        loaderSaver.saveStatement(newStatement, settings.getStatementDir());
    }
}
