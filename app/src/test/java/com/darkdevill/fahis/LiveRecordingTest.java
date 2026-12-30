package com.darkdevill.fahis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.darkdevill.fahis.report.LiveRecording;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

public class LiveRecordingTest {

    @Test
    public void writesOneRowPerSampleWithEveryColumn() {
        LiveRecording recording = new LiveRecording(1000L);
        Map<String, Double> first = new LinkedHashMap<>();
        first.put("rpm", 800.0);
        first.put("speed", 0.0);
        recording.add(1000L, first);
        Map<String, Double> second = new LinkedHashMap<>();
        second.put("rpm", 1726.4);
        second.put("speed", 50.0);
        second.put("coolant", 82.0);
        recording.add(2500L, second);

        String csv = recording.toCsv();
        String[] lines = csv.trim().split("\n");
        assertEquals(3, lines.length);
        assertEquals("seconds,rpm,speed,coolant", lines[0].trim());
        assertEquals("0.00,800.00,0.00,", lines[1].trim());
        assertEquals("1.50,1726.40,50.00,82.00", lines[2].trim());
        assertTrue(recording.size() == 2);
    }

    @Test
    public void anEmptyRecordingStillHasAHeader() {
        LiveRecording recording = new LiveRecording(0L);
        assertTrue(recording.isEmpty());
        assertEquals("seconds\n", recording.toCsv());
    }
}
