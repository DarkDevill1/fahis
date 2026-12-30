package com.darkdevill.fahis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.darkdevill.fahis.obd.Dtc;
import com.darkdevill.fahis.obd.TroubleCode;
import com.darkdevill.fahis.report.Session;
import com.darkdevill.fahis.store.HistoryStore;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HistoryTest {

    private Session session(String vin, long at, String... codes) {
        List<TroubleCode> list = new ArrayList<>();
        for (String code : codes) {
            list.add(Dtc.describe(code));
        }
        return new Session(at, "ELM327 v1.5", "ISO 15765-4 CAN", vin, !list.isEmpty(),
                Arrays.asList("catalyst"), list, new LinkedHashMap<>());
    }

    @Test
    public void readsAreGroupedByVehicle() throws Exception {
        HistoryStore store = new HistoryStore(RuntimeEnvironment.getApplication());
        store.clear();
        store.save(session("VIN-A", 1000L, "P0301"));
        store.save(session("VIN-B", 2000L, "P0171", "P0420"));
        store.save(session("VIN-A", 3000L, "P0301", "P0128"));

        List<HistoryStore.Vehicle> vehicles = store.vehicles();
        assertEquals(2, vehicles.size());
        assertEquals("VIN-A", vehicles.get(0).vin);
        assertEquals(2, vehicles.get(0).reads);
        assertEquals(3000L, vehicles.get(0).lastSeen);
        assertEquals(Arrays.asList("P0301", "P0128"), vehicles.get(0).lastCodes);
        assertEquals("VIN-B", vehicles.get(1).vin);
        assertEquals(2, vehicles.get(1).lastCodes.size());
        assertEquals(3, store.historyFor("VIN-A").size() + store.historyFor("VIN-B").size());
    }

    @Test
    public void aMalformedLineDoesNotLoseTheRest() throws Exception {
        HistoryStore store = new HistoryStore(RuntimeEnvironment.getApplication());
        store.clear();
        store.save(session("VIN-C", 5000L, "P0300"));
        java.io.File file = new java.io.File(RuntimeEnvironment.getApplication().getFilesDir(), "history.jsonl");
        try (java.io.FileWriter writer = new java.io.FileWriter(file, true)) {
            writer.write("{ this is not json\n");
        }
        store.save(session("VIN-D", 6000L, "P0335"));

        List<HistoryStore.Vehicle> vehicles = store.vehicles();
        assertEquals(2, vehicles.size());
        assertTrue(vehicles.get(0).lastSeen >= 6000L);
    }
}
