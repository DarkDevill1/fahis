package com.darkdevill.fahis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.darkdevill.fahis.diag.SelfTest;

import org.junit.Test;

import java.util.List;

public class SelfTestTest {

    @Test
    public void aHealthyCarPassesEveryStep() {
        List<SelfTest.Step> steps = SelfTest.run(FakeTransport.carWithTwoCodes());
        assertNull(SelfTest.firstFailure(steps));
        assertTrue(steps.size() >= 9);
        for (SelfTest.Step step : steps) {
            assertTrue(step.name, step.ok);
        }
        String report = SelfTest.report(steps);
        assertTrue(report.contains("Reset the adapter"));
        assertTrue(report.contains("Read the VIN"));
        assertTrue(report.contains("steps passed"));
        assertFalse(report.contains("FAIL"));
    }

    @Test
    public void anAdapterThatNeverAnswersStopsAtTheReset() {
        FakeTransport silent = new FakeTransport();
        silent.fallback = "\r\r>";
        List<SelfTest.Step> steps = SelfTest.run(silent);
        SelfTest.Step failure = SelfTest.firstFailure(steps);
        assertNotNull(failure);
        assertTrue(failure.name.toLowerCase().contains("reset"));
        // Nothing after a failed reset is worth attempting, so the run stops there.
        assertEquals(1, steps.size());
        assertTrue(SelfTest.report(steps).contains("FAIL"));
    }

    @Test
    public void aCarThatRefusesTheFirstRequestIsNamedAtThatStep() {
        FakeTransport transport = FakeTransport.carWithTwoCodes().answer("0100", "UNABLE TO CONNECT\r\r>");
        List<SelfTest.Step> steps = SelfTest.run(transport);
        SelfTest.Step failure = SelfTest.firstFailure(steps);
        assertNotNull(failure);
        assertEquals("Ask which PIDs the car supports", failure.name);
        assertTrue(failure.detail.contains("UNABLE TO CONNECT"));
        // The steps before it still passed, which is the point of the screen.
        assertTrue(SelfTest.report(steps).contains("ok   Reset the adapter"));
    }

    @Test
    public void aCarWithoutAVinIsNotTreatedAsABrokenAdapter() {
        FakeTransport transport = FakeTransport.carWithTwoCodes().answer("0902", "NO DATA\r\r>");
        List<SelfTest.Step> steps = SelfTest.run(transport);
        assertNull("a missing VIN is normal on older cars", SelfTest.firstFailure(steps));
        boolean sawVinNote = false;
        for (SelfTest.Step step : steps) {
            if (step.name.equals("Read the VIN")) {
                sawVinNote = step.ok && step.detail.contains("normal");
            }
        }
        assertTrue(sawVinNote);
    }
}
