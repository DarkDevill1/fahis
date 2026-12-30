package com.darkdevill.fahis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.darkdevill.fahis.elm.Elm327;
import com.darkdevill.fahis.obd.Dtc;
import com.darkdevill.fahis.obd.Obd2;
import com.darkdevill.fahis.obd.Pid;
import com.darkdevill.fahis.obd.TroubleCode;

import org.junit.Test;

import java.util.List;

public class Obd2Test {

    private Obd2 connected(FakeTransport transport) throws Exception {
        Elm327 adapter = new Elm327(transport, 3000);
        adapter.initialise();
        return new Obd2(adapter);
    }

    @Test
    public void initialisesAndReadsTheAdapterIdentity() throws Exception {
        FakeTransport transport = FakeTransport.carWithTwoCodes();
        Elm327 adapter = new Elm327(transport, 3000);
        Elm327.AdapterInfo info = adapter.initialise();
        assertTrue(info.identity.contains("ELM327"));
        assertEquals("A6", info.protocol.trim());
        assertEquals("ISO 15765-4 CAN, 11 bit, 500 kbaud (auto)", info.protocolName());
        assertEquals(12.6, info.voltage, 0.001);
        assertTrue(transport.written.contains("ATSP0"));
    }

    @Test
    public void assemblesTheVinFromAMultiFrameReply() throws Exception {
        Obd2 obd = connected(FakeTransport.carWithTwoCodes());
        assertEquals("1HGBH41JXMN109186", obd.vin());
    }

    @Test
    public void readsStoredPendingAndPermanentCodes() throws Exception {
        Obd2 obd = connected(FakeTransport.carWithTwoCodes());
        List<TroubleCode> stored = obd.troubleCodes(Obd2.CodeKind.STORED);
        assertEquals(2, stored.size());
        assertEquals("P0133", stored.get(0).code);
        assertEquals("P0301", stored.get(1).code);
        assertEquals(TroubleCode.Severity.STOP, stored.get(1).severity);
        assertTrue(stored.get(1).known);

        List<TroubleCode> pending = obd.troubleCodes(Obd2.CodeKind.PENDING);
        assertEquals(1, pending.size());
        assertEquals("P0171", pending.get(0).code);

        assertTrue(obd.troubleCodes(Obd2.CodeKind.PERMANENT).isEmpty());
    }

    @Test
    public void readsTheReadinessMonitors() throws Exception {
        Obd2 obd = connected(FakeTransport.carWithTwoCodes());
        Obd2.Readiness readiness = obd.readiness();
        assertTrue(readiness.milOn);
        assertEquals(3, readiness.storedCodeCount);
        assertTrue(readiness.supported.contains("misfire"));
        assertTrue(readiness.incomplete.contains("fuel system"));
        assertFalse(readiness.incomplete.contains("misfire"));
    }

    @Test
    public void decodesLiveValues() throws Exception {
        Obd2 obd = connected(FakeTransport.carWithTwoCodes());
        assertEquals(1726.0, obd.readPid(Pid.RPM).value, 0.01);
        assertEquals(50.0, obd.readPid(Pid.SPEED).value, 0.01);
        assertEquals(50.0, obd.readPid(Pid.COOLANT).value, 0.01);
        assertEquals(12.345, obd.readPid(Pid.VOLTAGE).value, 0.001);
        assertNull(obd.readPid(Pid.FUEL));
    }

    @Test
    public void clearsCodesOnlyWhenTheModuleConfirms() throws Exception {
        Obd2 obd = connected(FakeTransport.carWithTwoCodes());
        obd.clearCodes();
        FakeTransport refusing = FakeTransport.carWithTwoCodes().answer("04", "?\r\r>");
        Obd2 other = connected(refusing);
        try {
            other.clearCodes();
            throw new AssertionError("a refused clear must not look like a success");
        } catch (com.darkdevill.fahis.elm.ElmException expected) {
            assertNotNull(expected.getMessage());
        }
    }

    @Test
    public void explainsCodesInBothLanguages() {
        TroubleCode misfire = Dtc.describe("P0301");
        assertTrue(misfire.known);
        assertEquals(TroubleCode.Severity.STOP, misfire.severity);
        assertTrue(misfire.meaningAr.chars().anyMatch(c -> c >= 0x0600 && c <= 0x06FF));

        TroubleCode lean = Dtc.describe("p0171");
        assertEquals("P0171", lean.code);
        assertTrue(lean.known);

        TroubleCode unknown = Dtc.describe("P1234");
        assertFalse(unknown.known);
        assertTrue(unknown.meaningEn.contains("fuel and air metering"));

        assertEquals("P0133", Dtc.decode(0x01, 0x33));
        assertEquals("C0100", Dtc.decode(0x41, 0x00));
        assertEquals("U0100", Dtc.decode(0xC1, 0x00));
        assertNull(Dtc.decode(0x00, 0x00));
    }

    @Test
    public void parsesRepliesInTheShapesAdaptersActuallyUse() {
        assertEquals("ELM327 v1.5", Elm327.cleanReply("ATI\r\r\nELM327 v1.5\r\n\r\n>", "ATI"));
        assertEquals("41 00 BE 3E B8 13", Elm327.cleanReply("SEARCHING...\r41 00 BE 3E B8 13\r\r>", null));
        assertEquals(0x41, Elm327.hexBytes("41 0C 1A F8")[0]);
        assertEquals(7, Elm327.hexBytes("2: 49 02 03 58 4D 4E 31").length);
        // A CAN reply carries a length byte in front of the service byte.
        byte[] payload = Elm327.payload(java.util.Arrays.asList("7E8 04 41 0C 1A F8"), 0x01, 0x0C);
        assertEquals(2, payload.length);
        assertEquals(0x1A, payload[0] & 0xFF);
    }
}
