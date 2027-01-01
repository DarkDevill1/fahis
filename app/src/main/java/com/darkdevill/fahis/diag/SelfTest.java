package com.darkdevill.fahis.diag;

import com.darkdevill.fahis.elm.Elm327;
import com.darkdevill.fahis.elm.ElmException;
import com.darkdevill.fahis.elm.Transport;

import java.util.ArrayList;
import java.util.List;

/**
 * Walks the handshake one step at a time and says where it stopped.
 *
 * A connection that fails on a cheap adapter is almost always one step: the reset
 * was ignored, the protocol never settled, or the car did not answer the first
 * request. Running the steps one by one and keeping each reply turns "it does not
 * work" into a line that names the failing step.
 *
 * This class has no Android dependency on purpose: it is the part worth testing.
 */
public final class SelfTest {

    public static final class Step {
        public final String name;
        public final String command;
        public final boolean ok;
        public final String detail;
        public final String reply;

        Step(String name, String command, boolean ok, String detail, String reply) {
            this.name = name;
            this.command = command;
            this.ok = ok;
            this.detail = detail;
            this.reply = reply;
        }
    }

    private SelfTest() {
    }

    public static List<Step> run(Transport transport) {
        List<Step> steps = new ArrayList<>();
        Elm327 adapter = new Elm327(transport, 4000);

        // 1. The reset. Several clones answer nothing the first time, so this is
        //    attempted twice before it counts as a failure.
        Step reset = attempt("Reset the adapter", "ATZ", () -> {
            String reply = adapter.raw("ATZ");
            return reply.trim().isEmpty() ? null : reply;
        });
        if (!reset.ok) {
            Step second = attempt("Reset again", "ATZ", () -> {
                String reply = adapter.raw("ATZ");
                return reply.trim().isEmpty() ? null : reply;
            });
            steps.add(second);
            if (!second.ok) {
                return steps;
            }
        } else {
            steps.add(reset);
        }

        steps.add(attempt("Ask what it is", "ATI", () -> nonEmpty(adapter.raw("ATI"))));
        steps.add(attempt("Turn the echo off", "ATE0", () -> nonEmpty(adapter.raw("ATE0"))));
        steps.add(attempt("Turn spaces off", "ATS0", () -> nonEmpty(adapter.raw("ATS0"))));
        steps.add(attempt("Let the car pick the protocol", "ATSP0", () -> nonEmpty(adapter.raw("ATSP0"))));
        steps.add(attempt("Ask which PIDs the car supports", "0100", () -> nonEmpty(adapter.raw("0100"))));
        steps.add(attempt("Read the protocol it settled on", "ATDPN", () -> nonEmpty(adapter.raw("ATDPN"))));

        // The VIN is not on every car, so a failure here is information, not a wall.
        Step vin = attempt("Read the VIN", "0902", () -> nonEmpty(adapter.raw("0902")));
        steps.add(new Step(vin.name, vin.command, true,
                vin.ok ? "the car answered" : "not available on this car, which is normal on older ones", vin.reply));

        steps.add(attempt("Read the readiness monitors", "0101", () -> nonEmpty(adapter.raw("0101"))));
        return steps;
    }

    /** A step whose body returns null or throws counts as failed, with the reason kept. */
    private interface Body {
        String run() throws Exception;
    }

    private static Step attempt(String name, String command, Body body) {
        try {
            String reply = body.run();
            if (reply == null) {
                return new Step(name, command, false, "the adapter said nothing", "");
            }
            return new Step(name, command, true, "answered", reply);
        } catch (ElmException error) {
            return new Step(name, command, false, error.getMessage() == null ? error.toString() : error.getMessage(), "");
        } catch (Exception error) {
            return new Step(name, command, false, error.getClass().getSimpleName() + ": " + error.getMessage(), "");
        }
    }

    private static String nonEmpty(String reply) {
        String trimmed = reply == null ? "" : reply.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** The whole run as text, for a copy button or a message to someone who can help. */
    public static String report(List<Step> steps) {
        StringBuilder out = new StringBuilder();
        int passed = 0;
        for (Step step : steps) {
            if (step.ok) {
                passed++;
            }
            out.append(step.ok ? "ok   " : "FAIL ").append(step.name).append("  (").append(step.command).append(")\n");
            out.append("     ").append(step.detail).append('\n');
            if (!step.reply.isEmpty()) {
                String reply = step.reply.replace("\r", " ").replace("\n", " | ").trim();
                if (reply.length() > 160) {
                    reply = reply.substring(0, 160) + "...";
                }
                out.append("     ").append(reply).append('\n');
            }
        }
        out.append('\n').append(passed).append(" of ").append(steps.size()).append(" steps passed\n");
        return out.toString();
    }

    /** The first step that failed, or null when the whole handshake passed. */
    public static Step firstFailure(List<Step> steps) {
        for (Step step : steps) {
            if (!step.ok) {
                return step;
            }
        }
        return null;
    }
}
