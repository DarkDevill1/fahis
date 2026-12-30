package com.darkdevill.fahis.report;

import com.darkdevill.fahis.obd.Obd2;
import com.darkdevill.fahis.obd.TroubleCode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything one read of a car produced, ready to be shown, stored or reported. */
public final class Session {

    public final long readAt;
    public final String adapter;
    public final String protocol;
    public final String vin;
    public final boolean milOn;
    public final List<String> monitorsIncomplete;
    public final List<TroubleCode> codes;
    public final Map<String, Double> live;

    public Session(long readAt, String adapter, String protocol, String vin, boolean milOn,
                   List<String> monitorsIncomplete, List<TroubleCode> codes, Map<String, Double> live) {
        this.readAt = readAt;
        this.adapter = adapter;
        this.protocol = protocol;
        this.vin = vin;
        this.milOn = milOn;
        this.monitorsIncomplete = new ArrayList<>(monitorsIncomplete);
        this.codes = new ArrayList<>(codes);
        this.live = new LinkedHashMap<>(live);
    }

    public static Session from(Obd2.Readiness readiness, List<TroubleCode> codes, String adapter,
                               String protocol, String vin, Map<String, Double> live) {
        return new Session(System.currentTimeMillis(), adapter, protocol, vin, readiness.milOn,
                readiness.incomplete, codes, live);
    }
}
