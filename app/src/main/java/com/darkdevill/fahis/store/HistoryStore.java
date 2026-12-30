package com.darkdevill.fahis.store;

import android.content.Context;

import com.darkdevill.fahis.obd.TroubleCode;
import com.darkdevill.fahis.report.Session;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every read of a car, kept on the phone, grouped by VIN.
 *
 * One JSON object per line, appended. A car is identified by its VIN, so two
 * different cars in the same garage never mix their history. Nothing leaves the
 * device: this is a file in the app's own storage.
 */
public final class HistoryStore {

    private static final String FILE = "history.jsonl";
    private static final int MAX_LINES = 2000;

    private final File file;

    public HistoryStore(Context context) {
        this.file = new File(context.getFilesDir(), FILE);
    }

    /** One saved read. */
    public static final class Entry {
        public final String vin;
        public final long at;
        public final boolean milOn;
        public final List<String> codes;

        Entry(String vin, long at, boolean milOn, List<String> codes) {
            this.vin = vin;
            this.at = at;
            this.milOn = milOn;
            this.codes = codes;
        }
    }

    /** One car and everything recorded about it. */
    public static final class Vehicle {
        public final String vin;
        public final long lastSeen;
        public final int reads;
        public final List<String> lastCodes;

        Vehicle(String vin, long lastSeen, int reads, List<String> lastCodes) {
            this.vin = vin;
            this.lastSeen = lastSeen;
            this.reads = reads;
            this.lastCodes = lastCodes;
        }
    }

    public void save(Session session) throws IOException {
        JSONObject record = new JSONObject();
        try {
            record.put("vin", session.vin);
            record.put("at", session.readAt);
            record.put("mil", session.milOn);
            JSONArray codes = new JSONArray();
            for (TroubleCode code : session.codes) {
                codes.put(code.code);
            }
            record.put("codes", codes);
        } catch (JSONException error) {
            throw new IOException("could not build the history record", error);
        }
        trimIfNeeded();
        try (FileWriter writer = new FileWriter(file, true)) {
            writer.write(record.toString());
            writer.write("\n");
        }
    }

    public List<Vehicle> vehicles() {
        Map<String, List<Entry>> grouped = new LinkedHashMap<>();
        for (Entry entry : read()) {
            grouped.computeIfAbsent(entry.vin, key -> new ArrayList<>()).add(entry);
        }
        List<Vehicle> vehicles = new ArrayList<>();
        for (Map.Entry<String, List<Entry>> group : grouped.entrySet()) {
            List<Entry> entries = group.getValue();
            Entry last = entries.get(entries.size() - 1);
            vehicles.add(new Vehicle(group.getKey(), last.at, entries.size(), last.codes));
        }
        vehicles.sort((left, right) -> Long.compare(right.lastSeen, left.lastSeen));
        return vehicles;
    }

    public List<Entry> historyFor(String vin) {
        List<Entry> entries = new ArrayList<>();
        for (Entry entry : read()) {
            if (entry.vin.equals(vin)) {
                entries.add(entry);
            }
        }
        return entries;
    }

    public void clear() {
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    private List<Entry> read() {
        List<Entry> entries = new ArrayList<>();
        if (!file.exists()) {
            return entries;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                try {
                    JSONObject record = new JSONObject(line);
                    JSONArray codes = record.optJSONArray("codes");
                    List<String> list = new ArrayList<>();
                    if (codes != null) {
                        for (int index = 0; index < codes.length(); index++) {
                            list.add(codes.optString(index));
                        }
                    }
                    entries.add(new Entry(record.optString("vin", "unknown"), record.optLong("at", 0L),
                            record.optBoolean("mil", false), list));
                } catch (JSONException malformed) {
                    // A half-written line from a crash is skipped, not fatal.
                }
            }
        } catch (IOException error) {
            return entries;
        }
        return entries;
    }

    private void trimIfNeeded() {
        List<Entry> entries = read();
        if (entries.size() < MAX_LINES) {
            return;
        }
        int drop = entries.size() - MAX_LINES + 1;
        StringBuilder kept = new StringBuilder();
        for (int index = drop; index < entries.size(); index++) {
            Entry entry = entries.get(index);
            JSONObject record = new JSONObject();
            try {
                record.put("vin", entry.vin);
                record.put("at", entry.at);
                record.put("mil", entry.milOn);
                record.put("codes", new JSONArray(entry.codes));
                kept.append(record).append('\n');
            } catch (JSONException ignored) {
                // Skipping one unreadable record keeps the rest of the file.
            }
        }
        try (FileWriter writer = new FileWriter(file, false)) {
            writer.write(kept.toString());
        } catch (IOException ignored) {
            // If the rewrite fails the file is still usable, just longer.
        }
    }
}
