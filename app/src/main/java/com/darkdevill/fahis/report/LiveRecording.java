package com.darkdevill.fahis.report;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A run of live values, kept so it can be looked at later or sent to a mechanic.
 *
 * Samples are stored as they arrive and written out as CSV with one column per
 * value, because a spreadsheet is what a person will actually open.
 */
public final class LiveRecording {

    private final long startedAt;
    private final List<Map<String, Double>> samples = new ArrayList<>();
    private final List<Long> times = new ArrayList<>();

    public LiveRecording(long startedAt) {
        this.startedAt = startedAt;
    }

    public void add(long at, Map<String, Double> values) {
        times.add(at);
        samples.add(new LinkedHashMap<>(values));
    }

    public int size() {
        return samples.size();
    }

    public boolean isEmpty() {
        return samples.isEmpty();
    }

    /** The columns, in the order they first appeared. */
    private List<String> columns() {
        List<String> columns = new ArrayList<>();
        for (Map<String, Double> sample : samples) {
            for (String key : sample.keySet()) {
                if (!columns.contains(key)) {
                    columns.add(key);
                }
            }
        }
        return columns;
    }

    public String toCsv() {
        List<String> columns = columns();
        StringBuilder out = new StringBuilder("seconds");
        for (String column : columns) {
            out.append(',').append(column);
        }
        out.append('\n');
        for (int index = 0; index < samples.size(); index++) {
            out.append(String.format(Locale.ROOT, "%.2f", (times.get(index) - startedAt) / 1000.0));
            Map<String, Double> sample = samples.get(index);
            for (String column : columns) {
                Double value = sample.get(column);
                out.append(',');
                if (value != null) {
                    out.append(String.format(Locale.ROOT, "%.2f", value));
                }
            }
            out.append('\n');
        }
        return out.toString();
    }
}
