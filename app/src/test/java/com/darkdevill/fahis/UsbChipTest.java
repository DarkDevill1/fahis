package com.darkdevill.fahis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.darkdevill.fahis.transport.UsbChip;

import org.junit.Test;

public class UsbChipTest {

    @Test
    public void namesTheChipsPeopleActuallyBuy() {
        assertEquals(UsbChip.Kind.CH340, UsbChip.identify(0x1A86, 0x7523));
        assertEquals(UsbChip.Kind.CP210X, UsbChip.identify(0x10C4, 0xEA60));
        assertEquals(UsbChip.Kind.FTDI, UsbChip.identify(0x0403, 0x6001));
        assertEquals(UsbChip.Kind.PL2303, UsbChip.identify(0x067B, 0x2303));
        assertEquals(UsbChip.Kind.UNKNOWN, UsbChip.identify(0x1234, 0x5678));
    }

    @Test
    public void onlyTheStandardSerialClassIsDrivenToday() {
        // A CDC-ACM device presents interface class 2 and works with the plain
        // USB serial protocol.
        assertTrue(UsbChip.isSupported(UsbChip.Kind.UNKNOWN, 2));
        // Vendor chips present their own class, and need setup this app does not do.
        assertFalse(UsbChip.isSupported(UsbChip.Kind.CH340, 0xFF));
        assertFalse(UsbChip.isSupported(UsbChip.Kind.CP210X, 0xFF));
        assertFalse(UsbChip.isSupported(UsbChip.Kind.FTDI, 0xFF));
        // A vendor chip that also exposes a standard class is still not driven,
        // because its own initialisation is what makes it pass bytes.
        assertFalse(UsbChip.isSupported(UsbChip.Kind.CH340, 2));
        // A mass storage device is not a serial port at all.
        assertFalse(UsbChip.isSupported(UsbChip.Kind.UNKNOWN, 8));
    }
}
