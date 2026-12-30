package com.darkdevill.fahis.transport;

import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;

import com.darkdevill.fahis.elm.Transport;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * A USB serial adapter that speaks the standard CDC-ACM class.
 *
 * The port is set up the way the USB serial class says: line coding for the baud
 * rate, then DTR and RTS asserted. Reads poll the bulk endpoint until the reply
 * prompt arrives, because the adapter never says how long an answer will be.
 *
 * Not exercised against real hardware from this build machine, which has no USB
 * host and no Android device.
 */
public final class UsbSerialTransport implements Transport {

    private static final int SET_LINE_CODING = 0x20;
    private static final int SET_CONTROL_LINE_STATE = 0x22;
    private static final int TIMEOUT_MILLIS = 200;

    private final UsbDeviceConnection connection;
    private final UsbInterface usbInterface;
    private final UsbEndpoint input;
    private final UsbEndpoint output;
    private final byte[] buffer = new byte[512];

    public UsbSerialTransport(UsbDeviceConnection connection, UsbInterface usbInterface,
                              UsbEndpoint input, UsbEndpoint output, int baud) throws IOException {
        this.connection = connection;
        this.usbInterface = usbInterface;
        this.input = input;
        this.output = output;
        if (!connection.claimInterface(usbInterface, true)) {
            throw new IOException("the USB interface is busy");
        }
        configure(baud);
    }

    private void configure(int baud) {
        byte[] coding = new byte[] {
                (byte) (baud & 0xFF), (byte) ((baud >> 8) & 0xFF), (byte) ((baud >> 16) & 0xFF), (byte) ((baud >> 24) & 0xFF),
                0, // one stop bit
                0, // no parity
                8  // eight data bits
        };
        connection.controlTransfer(0x21, SET_LINE_CODING, 0, 0, coding, coding.length, TIMEOUT_MILLIS);
        // DTR and RTS high: an ELM327 ignores the line until the host raises them.
        connection.controlTransfer(0x21, SET_CONTROL_LINE_STATE, 0x03, 0, null, 0, TIMEOUT_MILLIS);
    }

    @Override
    public void write(String command) throws IOException {
        byte[] bytes = (command + "\r").getBytes(StandardCharsets.US_ASCII);
        int sent = connection.bulkTransfer(output, bytes, bytes.length, 2000);
        if (sent < 0) {
            throw new IOException("the USB adapter refused the write");
        }
    }

    @Override
    public String read() throws IOException {
        StringBuilder reply = new StringBuilder();
        long deadline = System.currentTimeMillis() + 6000;
        while (System.currentTimeMillis() < deadline) {
            int count = connection.bulkTransfer(input, buffer, buffer.length, TIMEOUT_MILLIS);
            if (count > 0) {
                reply.append(new String(buffer, 0, count, StandardCharsets.US_ASCII));
                if (reply.indexOf(">") >= 0) {
                    return reply.toString();
                }
            }
        }
        if (reply.length() == 0) {
            throw new IOException("the USB adapter did not answer in time");
        }
        return reply.toString();
    }

    @Override
    public void close() {
        try {
            connection.releaseInterface(usbInterface);
        } catch (Exception ignored) {
            // Releasing a connection that is already gone is not worth reporting.
        }
        connection.close();
    }
}
