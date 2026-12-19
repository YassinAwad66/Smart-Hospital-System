package service ;

import exceptions.HospitalException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public abstract class Report {
    private final String title;
    private final List<String> columns;
    private List<List<String>> rows = List.of();
    private String summary = "";

    protected Report(String title, List<String> columns) {
        if (title == null || title.isBlank()) {
            throw new HospitalException("Report title is required.");
        }

        if (columns == null || columns.isEmpty()) {
            throw new HospitalException("Report columns are required.");
        }

        this.title = title;
        this.columns = List.copyOf(columns);
    }

    // These steps stay the same for every report.
    public final Report generate(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new HospitalException("Enter a valid report date range.");
        }

        List<List<String>> loadedRows = loadRows(from, to);
        List<List<String>> safeRows = new ArrayList<>();

        for (List<String> row : loadedRows) {
            safeRows.add(List.copyOf(row));
        }

        rows = List.copyOf(safeRows);
        summary = buildSummary(rows);
        return this;
    }

    // Each report supplies its own data and summary <template method> .
    protected abstract List<List<String>> loadRows(
            LocalDate from, LocalDate to);

    protected abstract String buildSummary(List<List<String>> rows);

    public String getTitle() {
        return title;
    }

    public List<String> getColumns() {
        return columns;
    }

    public List<List<String>> getRows() {
        return rows;
    }

    public String getSummary() {
        return summary;
    }
}