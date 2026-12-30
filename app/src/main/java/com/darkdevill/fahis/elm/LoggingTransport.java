package com.darkdevill.fahis.elm;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Keeps the last exchanges between the app and the adapter.
 *
 * When a connection fails, the useful question is what the adapter actually said.
 * This wraps any transport and remembers enough of the conversation to answer it,
 * which is the difference between "it does not work" and a fault someone can act
 * on.
 */
public final class LoggingTransport implements Transport {

    /** One command and the reply that came back. */
    public static final class Exchange {
        public final String command;
        public final String reply;

        Exchange(String command, String reply) {
            this.command = command;
            this.reply = reply;
        }

        @Override
        public String toString() {
            String cleaned = reply.replace("\r", " ").replace("\n", " ").trim();
            if (cleaned.length() > 120) {
                cleaned = cleaned.substring(0, 120) + "...";
            }
            return command + " -> " + cleaned;
        }
    }

    private final Transport inner;
    private final int limit;
    private final Deque<Exchange> exchanges = new ArrayDeque<>();
    private String lastCommand = "";

    public LoggingTransport(Transport inner) {
        this(inner, 40);
    }

    public LoggingTransport(Transport inner, int limit) {
        this.inner = inner;
        this.limit = limit;
    }

    @Override
    public void write(String command) throws IOException {
        lastCommand = command;
        inner.write(command);
    }

    @Override
    public String read() throws IOException {
        String reply;
        try {
            reply = inner.read();
        } catch (IOException error) {
            record(lastCommand, "<" + error.getMessage() + ">");
            throw error;
        }
        record(lastCommand, reply);
        return reply;
    }

    private void record(String command, String reply) {
        if (exchanges.size() >= limit) {
            exchanges.removeFirst();
        }
        exchanges.addLast(new Exchange(command, reply));
    }

    public List<Exchange> recent() {
        return new ArrayList<>(exchanges);
    }

    /** The conversation as plain text, for a dialog or a bug report. */
    public String transcript() {
        StringBuilder out = new StringBuilder();
        for (Exchange exchange : exchanges) {
            out.append(exchange).append('\n');
        }
        return out.toString();
    }

    @Override
    public void close() {
        inner.close();
    }
}
