package com.darkdevill.fahis.elm;

import java.io.IOException;

/**
 * Somewhere bytes can go and come back. The Bluetooth adapter, the USB adapter
 * and the test fake all implement this, so the protocol code never knows which
 * one it is talking to.
 */
public interface Transport {
    void write(String command) throws IOException;

    /** Read one reply, up to and including the {@code >} prompt. */
    String read() throws IOException;

    void close();
}
