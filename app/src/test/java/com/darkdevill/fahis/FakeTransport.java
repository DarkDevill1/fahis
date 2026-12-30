package com.darkdevill.fahis;

import com.darkdevill.fahis.elm.Transport;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** An adapter that answers from a table, for the tests. */
public final class FakeTransport implements Transport {
    private final Map<String, String> replies = new HashMap<>();
    public final List<String> written = new ArrayList<>();
    private String pending;
    public String fallback = "NO DATA\r\r>";

    public FakeTransport answer(String command, String reply) {
        replies.put(command, reply);
        return this;
    }

    @Override
    public void write(String command) throws IOException {
        written.add(command);
        pending = replies.getOrDefault(command, fallback);
    }

    @Override
    public String read() throws IOException {
        return pending == null ? fallback : pending;
    }

    @Override
    public void close() {
    }

    public static FakeTransport carWithTwoCodes() {
        return new FakeTransport()
                .answer("ATZ", "\r\rELM327 v1.5\r\r>")
                .answer("ATE0", "OK\r\r>")
                .answer("ATL0", "OK\r\r>")
                .answer("ATS0", "OK\r\r>")
                .answer("ATH0", "OK\r\r>")
                .answer("ATSP0", "OK\r\r>")
                .answer("ATI", "ELM327 v1.5\r\r>")
                .answer("ATDPN", "A6\r\r>")
                .answer("ATRV", "12.6V\r\r>")
                .answer("0100", "SEARCHING...\r41 00 BE 3E B8 13\r\r>")
                .answer("0902", "SEARCHING...\r014\r"
                        + "0: 49 02 01 31 48 47 42\r"
                        + "1: 49 02 02 48 34 31 4A\r"
                        + "2: 49 02 03 58 4D 4E 31\r"
                        + "3: 49 02 04 30 39 31 38\r"
                        + "4: 49 02 05 36\r\r>")
                .answer("03", "43 01 33 03 01 00 00 00\r\r>")
                .answer("07", "47 01 71 00 00 00 00 00\r\r>")
                .answer("0A", "NO DATA\r\r>")
                .answer("0101", "41 01 83 00 65 05\r\r>")
                .answer("010C", "41 0C 1A F8\r\r>")
                .answer("010D", "41 0D 32\r\r>")
                .answer("0105", "41 05 5A\r\r>")
                .answer("0142", "41 42 30 39\r\r>")
                .answer("04", "44\r\r>");
    }
}
