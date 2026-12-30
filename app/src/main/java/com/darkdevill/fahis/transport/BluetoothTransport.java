package com.darkdevill.fahis.transport;

import android.bluetooth.BluetoothSocket;

import com.darkdevill.fahis.elm.Transport;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Bluetooth Classic SPP, which is what a cheap ELM327 speaks.
 *
 * The phone must already be paired with the adapter; this class only opens the
 * socket on the well-known serial port UUID and moves bytes. Every reply is read
 * until the {@code >} prompt or the timeout, because the adapter does not say how
 * long its answer will be.
 *
 * Not exercised against a real adapter from this build machine, which has no
 * Bluetooth radio and no Android device.
 */
public final class BluetoothTransport implements Transport {

    private static final long REPLY_TIMEOUT_MILLIS = 6000;

    private final BluetoothSocket socket;
    private final InputStream input;
    private final OutputStream output;

    public BluetoothTransport(BluetoothSocket socket) throws IOException {
        this.socket = socket;
        this.input = socket.getInputStream();
        this.output = socket.getOutputStream();
    }

    @Override
    public void write(String command) throws IOException {
        output.write((command + "\r").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        output.flush();
    }

    @Override
    public String read() throws IOException {
        StringBuilder reply = new StringBuilder();
        long deadline = System.currentTimeMillis() + REPLY_TIMEOUT_MILLIS;
        byte[] buffer = new byte[256];
        while (System.currentTimeMillis() < deadline) {
            int available = input.available();
            if (available <= 0) {
                try {
                    Thread.sleep(10);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
                continue;
            }
            int count = input.read(buffer, 0, Math.min(available, buffer.length));
            if (count <= 0) {
                continue;
            }
            reply.append(new String(buffer, 0, count, java.nio.charset.StandardCharsets.US_ASCII));
            if (reply.indexOf(">") >= 0) {
                return reply.toString();
            }
        }
        if (reply.length() == 0) {
            throw new IOException("the adapter did not answer in time");
        }
        return reply.toString();
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // Closing a dead socket is not an error worth showing anyone.
        }
    }
}
