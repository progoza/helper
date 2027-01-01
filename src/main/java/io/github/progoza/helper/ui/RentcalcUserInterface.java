package io.github.progoza.helper.ui;

import java.util.List;

import io.github.progoza.helper.rentcalc.model.Statement;

/** User interaction required by the rentcalc application workflow. */
public interface RentcalcUserInterface {

    void showStartup(boolean silentDefaults);

    /** Returns the selected statement filename, or {@code null} to start a new history. */
    String selectReferenceStatement(List<String> availableStatements);

    String readFilePrefix();

    Statement collectStatement(Statement oldStatement, boolean hasReferenceStatement);
}
