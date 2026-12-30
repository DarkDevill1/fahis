package com.darkdevill.fahis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.darkdevill.fahis.elm.Elm327;
import com.darkdevill.fahis.elm.LoggingTransport;
import com.darkdevill.fahis.elm.Transport;

import org.junit.Test;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;

public class LoggingTransportTest {

    /** A transport that answers from a queue, one reply per read. */
    private static final class QueueTransport implements Transport {
        private final Deque<String> replies = new ArrayDeque<>();
        private String pending = "";

        QueueTransport(String... replies) {
            for (String reply : replies) {
                this.replies.add(reply);
            }
        }

        @Override
        public void write(String command) {
            pending = command;
        }

        @Override
        public String read() {
            return replies.isEmpty() ? "NO DATA\r\r>" : replies.removeFirst();
        }

        @Override
        public void close() {
        }
    }

    @Test
    public void keepsTheLastExchangesAndShowsThemAsText() {
        LoggingTransport log = new LoggingTransport(FakeTransport.carWithTwoCodes(), 3);
        try {
            log.write("ATI");
            log.read();
            log.write("010C");
            log.read();
            log.write("03");
            log.read();
            log.write("0902");
            log.read();
        } catch (IOException error) {
            throw new AssertionError(error);
        }
        assertEquals(3, log.recent().size());
        assertEquals("010C", log.recent().get(0).command);
        String transcript = log.transcript();
        assertTrue(transcript.contains("010C ->"));
        assertTrue(transcript.contains("0902 ->"));
        assertTrue("the oldest exchange should have been dropped", !transcript.contains("ATI ->"));
    }

    @Test
    public void aReadErrorIsRecordedToo() {
        Transport failing = new Transport() {
            @Override
            public void write(String command) {
            }

            @Override
            public String read() throws IOException {
                throw new IOException("the adapter stopped answering");
            }

            @Override
            public void close() {
            }
        };
        LoggingTransport log = new LoggingTransport(failing);
        try {
            log.write("0100");
            log.read();
            throw new AssertionError("the read should have failed");
        } catch (IOException expected) {
            assertTrue(log.transcript().contains("the adapter stopped answering"));
        }
    }

    @Test
    public void aSilentAdapterIsWokenWithASecondReset() throws Exception {
        // First ATZ answers nothing at all, which is what several clones do.
        QueueTransport transport = new QueueTransport("", "", "",
                "\r\rELM327 v1.5\r\r>",
                "OK\r\r>", "OK\r\r>", "OK\r\r>", "OK\r\r>", "OK\r\r>",
                "41 00 BE 3E B8 13\r\r>", "A6\r\r>", "12.6V\r\r>");
        Elm327 adapter = new Elm327(transport, 1000);
        Elm327.AdapterInfo info = adapter.initialise();
        assertTrue(info.identity.contains("ELM327"));
        assertEquals("A6", info.protocol.trim());
    }
}
