package com.darkdevill.fahis.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.hardware.usb.UsbConstants;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.darkdevill.fahis.R;
import com.darkdevill.fahis.elm.Elm327;
import com.darkdevill.fahis.diag.SelfTest;
import com.darkdevill.fahis.elm.LoggingTransport;
import com.darkdevill.fahis.elm.Transport;
import com.darkdevill.fahis.obd.Obd2;
import com.darkdevill.fahis.obd.Pid;
import com.darkdevill.fahis.obd.TroubleCode;
import com.darkdevill.fahis.report.LiveRecording;
import com.darkdevill.fahis.report.PdfReport;
import com.darkdevill.fahis.store.HistoryStore;
import com.darkdevill.fahis.report.Session;
import com.darkdevill.fahis.report.TextReport;
import com.darkdevill.fahis.transport.BluetoothTransport;
import com.darkdevill.fahis.transport.UsbChip;
import com.darkdevill.fahis.transport.UsbSerialTransport;
import com.darkdevill.fahis.transport.DemoTransport;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * One screen: what the car is, what it is complaining about, and what it is
 * reading right now. Everything here is meant to be read at arm's length while
 * standing next to a running engine.
 */
public class MainActivity extends Activity {

    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private static final int BLUETOOTH_PERMISSION = 41;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private Transport transport;
    private LoggingTransport log;
    private Obd2 obd;
    private volatile boolean liveRunning;
    private boolean selfTestWanted;

    private TextView valueAdapter;
    private TextView valueProtocol;
    private TextView valueVin;
    private TextView valueMil;
    private TextView valueCodes;
    private TextView codesEmpty;
    private LinearLayout codesContainer;
    private LinearLayout liveContainer;
    private Gauge gaugeRpm;
    private Gauge gaugeSpeed;
    private Gauge gaugeCoolant;
    private LiveChart chartRpm;
    private LiveChart chartSpeed;
    private Button connectButton;
    private Session lastSession;
    private LiveRecording recording;
    private Map<String, Double> lastLive = new LinkedHashMap<>();

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        setTheme(LocaleHelper.themeResource(this));
        super.onCreate(state);
        setContentView(R.layout.activity_main);

        valueAdapter = findViewById(R.id.value_adapter);
        valueProtocol = findViewById(R.id.value_protocol);
        valueVin = findViewById(R.id.value_vin);
        valueMil = findViewById(R.id.value_mil);
        valueCodes = findViewById(R.id.value_codes);
        codesEmpty = findViewById(R.id.codes_empty);
        codesContainer = findViewById(R.id.codes_container);
        liveContainer = findViewById(R.id.live_container);
        chartRpm = findViewById(R.id.chart_rpm);
        chartSpeed = findViewById(R.id.chart_speed);
        gaugeRpm = findViewById(R.id.gauge_rpm);
        gaugeSpeed = findViewById(R.id.gauge_speed);
        gaugeCoolant = findViewById(R.id.gauge_coolant);
        gaugeRpm.configure(getString(R.string.chart_rpm), "rpm", 0, 7000, 0xFF2F6BFF, true);
        gaugeSpeed.configure(getString(R.string.chart_speed), "km/h", 0, 180, 0xFF2E7D32, true);
        gaugeCoolant.configure(getString(R.string.gauge_coolant), "C", 40, 120, 0xFFB26A00, true);
        chartRpm.configure(getString(R.string.chart_rpm), "rpm", 0xFF2F6BFF);
        chartSpeed.configure(getString(R.string.chart_speed), "km/h", 0xFF2E7D32);
        connectButton = findViewById(R.id.connect_button);

        connectButton.setOnClickListener(view -> chooseAdapter());
        findViewById(R.id.share_button).setOnClickListener(view -> shareReport());
        findViewById(R.id.usb_button).setOnClickListener(view -> connectUsb());
        findViewById(R.id.selftest_button).setOnClickListener(view -> chooseAdapterForSelfTest());
        findViewById(R.id.clear_button).setOnClickListener(view -> confirmClear());
        findViewById(R.id.history_button).setOnClickListener(view ->
                startActivity(new Intent(this, HistoryActivity.class)));
        findViewById(R.id.record_button).setOnClickListener(view -> toggleRecording());
        findViewById(R.id.demo_button).setOnClickListener(view -> openDemo());

        findViewById(R.id.language_button).setOnClickListener(view -> {
            LocaleHelper.setLanguage(this, LocaleHelper.language(this).equals("ar") ? "en" : "ar");
            recreate();
        });

        findViewById(R.id.theme_button).setOnClickListener(view -> {
            LocaleHelper.setTheme(this, LocaleHelper.nextTheme(this));
            recreate();
        });
    }

    @Override
    protected void onDestroy() {
        liveRunning = false;
        if (transport != null) {
            transport.close();
        }
        worker.shutdownNow();
        super.onDestroy();
    }

    // ------------------------------------------------------------- sessions

    private void openDemo() {
        stopSession();
        valueAdapter.setText(getString(R.string.connecting));
        startSession(new DemoTransport(), "demo car (ELM327 v1.5)");
    }

    /** Run the handshake step by step instead of connecting, and show where it stopped. */
    private void chooseAdapterForSelfTest() {
        selfTestWanted = true;
        chooseAdapter();
        selfTestWanted = false;
    }

    private void runSelfTest(BluetoothDevice device) {
        valueAdapter.setText(getString(R.string.connecting));
        worker.execute(() -> {
            LoggingTransport transcript = null;
            try {
                BluetoothSocket socket = device.createRfcommSocketToServiceRecord(SPP);
                socket.connect();
                BluetoothTransport bluetooth = new BluetoothTransport(socket);
                transcript = new LoggingTransport(bluetooth);
                java.util.List<SelfTest.Step> steps = SelfTest.run(transcript);
                SelfTest.Step failure = SelfTest.firstFailure(steps);
                String summary = failure == null
                        ? getString(R.string.self_test_all_passed)
                        : getString(R.string.self_test_stopped, failure.name);
                String report = SelfTest.report(steps);
                String finalSummary = summary;
                runOnUi(() -> {
                    Intent intent = new Intent(this, SelfTestActivity.class);
                    intent.putExtra(SelfTestActivity.EXTRA_SUMMARY, finalSummary);
                    intent.putExtra(SelfTestActivity.EXTRA_REPORT, report);
                    startActivity(intent);
                    valueAdapter.setText(getString(R.string.not_connected));
                });
                bluetooth.close();
            } catch (Exception error) {
                String message = error.getMessage() == null ? error.toString() : error.getMessage();
                String extra = transcript == null ? "" : "\n\n" + transcript.transcript();
                runOnUi(() -> {
                    Intent intent = new Intent(this, SelfTestActivity.class);
                    intent.putExtra(SelfTestActivity.EXTRA_SUMMARY, message);
                    intent.putExtra(SelfTestActivity.EXTRA_REPORT, extra);
                    startActivity(intent);
                });
            }
        });
    }

    private void chooseAdapter() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {"android.permission.BLUETOOTH_CONNECT"}, BLUETOOTH_PERMISSION);
            return;
        }
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null || !adapter.isEnabled()) {
            toast(getString(R.string.no_devices));
            return;
        }
        List<BluetoothDevice> devices = new ArrayList<>(adapter.getBondedDevices());
        if (devices.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setMessage(R.string.bluetooth_needed)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        String[] names = new String[devices.size()];
        for (int index = 0; index < devices.size(); index++) {
            BluetoothDevice device = devices.get(index);
            names[index] = device.getName() + "\n" + device.getAddress();
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.connect)
                .setItems(names, (dialog, which) -> {
                    if (selfTestWanted) {
                        runSelfTest(devices.get(which));
                    } else {
                        connectTo(devices.get(which));
                    }
                })
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == BLUETOOTH_PERMISSION) {
            chooseAdapter();
        }
    }

    private void connectTo(BluetoothDevice device) {
        stopSession();
        valueAdapter.setText(getString(R.string.connecting));
        worker.execute(() -> {
            try {
                BluetoothSocket socket = device.createRfcommSocketToServiceRecord(SPP);
                socket.connect();
                BluetoothTransport bluetooth = new BluetoothTransport(socket);
                runOnUi(() -> startSession(bluetooth, device.getName() + " (" + device.getAddress() + ")"));
            } catch (Exception error) {
                String message = error.getMessage() == null ? error.toString() : error.getMessage();
                runOnUi(() -> showConnectionFailure(message));
            }
        });
    }

    /**
     * A failed connection is worth more than a toast: show what the adapter said,
     * so the next attempt has something to go on.
     */
    private void showConnectionFailure(String message) {
        valueAdapter.setText(getString(R.string.not_connected));
        connectButton.setText(R.string.connect);
        String transcript = log == null ? "" : log.transcript();
        if (transcript.trim().isEmpty()) {
            toast(message);
            return;
        }
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        android.widget.TextView text = new android.widget.TextView(this);
        text.setText(message + "\n\n" + transcript);
        text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        text.setPadding(24, 24, 24, 24);
        scroll.addView(text);
        new AlertDialog.Builder(this)
                .setTitle(R.string.connect)
                .setView(scroll)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    /** USB adapters: standard CDC-ACM only, and say so when it is a chip we cannot drive. */
    private void connectUsb() {
        UsbManager manager = (UsbManager) getSystemService(Context.USB_SERVICE);
        if (manager == null) {
            toast(getString(R.string.usb_none));
            return;
        }
        java.util.HashMap<String, UsbDevice> devices = manager.getDeviceList();
        if (devices.isEmpty()) {
            toast(getString(R.string.usb_none));
            return;
        }
        for (UsbDevice device : devices.values()) {
            UsbChip.Kind kind = UsbChip.identify(device.getVendorId(), device.getProductId());
            UsbInterface dataInterface = null;
            UsbEndpoint in = null;
            UsbEndpoint out = null;
            for (int index = 0; index < device.getInterfaceCount(); index++) {
                UsbInterface candidate = device.getInterface(index);
                if (candidate.getInterfaceClass() == 10 || candidate.getInterfaceClass() == 2) {
                    for (int endpointIndex = 0; endpointIndex < candidate.getEndpointCount(); endpointIndex++) {
                        UsbEndpoint endpoint = candidate.getEndpoint(endpointIndex);
                        if (endpoint.getType() != UsbConstants.USB_ENDPOINT_XFER_BULK) {
                            continue;
                        }
                        if (endpoint.getDirection() == UsbConstants.USB_DIR_IN) {
                            in = endpoint;
                        } else {
                            out = endpoint;
                        }
                    }
                    if (in != null && out != null) {
                        dataInterface = candidate;
                        break;
                    }
                }
            }
            if (dataInterface == null || in == null || out == null) {
                continue;
            }
            if (!UsbChip.isSupported(kind, dataInterface.getInterfaceClass())) {
                toast(getString(R.string.usb_unsupported, kind.description));
                return;
            }
            if (!manager.hasPermission(device)) {
                toast(getString(R.string.usb_permission));
                manager.requestPermission(device, PendingIntent.getBroadcast(this, 0,
                        new Intent("com.darkdevill.fahis.USB_PERMISSION"),
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
                return;
            }
            openUsb(manager, device, dataInterface, in, out);
            return;
        }
        toast(getString(R.string.usb_none));
    }

    private void openUsb(UsbManager manager, UsbDevice device, UsbInterface dataInterface,
                         UsbEndpoint in, UsbEndpoint out) {
        UsbDeviceConnection connection = manager.openDevice(device);
        if (connection == null) {
            toast(getString(R.string.usb_none));
            return;
        }
        try {
            UsbSerialTransport usb = new UsbSerialTransport(connection, dataInterface, in, out, 38400);
            stopSession();
            startSession(usb, "USB " + device.getDeviceName());
        } catch (Exception error) {
            connection.close();
            toast(error.getMessage() == null ? error.toString() : error.getMessage());
        }
    }

    private void startSession(Transport newTransport, String label) {
        this.log = new LoggingTransport(newTransport);
        this.transport = log;
        valueAdapter.setText(label);
        connectButton.setText(R.string.disconnect);
        connectButton.setOnClickListener(view -> stopSession());
        worker.execute(() -> {
            try {
                Elm327 adapter = new Elm327(newTransport, 6000);
                Elm327.AdapterInfo info = adapter.initialise();
                Obd2 session = new Obd2(adapter);
                String vin;
                try {
                    vin = session.vin();
                } catch (Exception error) {
                    vin = "-";
                }
                Obd2.Readiness readiness = session.readiness();
                List<TroubleCode> codes = new ArrayList<>();
                codes.addAll(session.troubleCodes(Obd2.CodeKind.STORED));
                codes.addAll(session.troubleCodes(Obd2.CodeKind.PENDING));
                codes.addAll(session.troubleCodes(Obd2.CodeKind.PERMANENT));
                String finalVin = vin;
                runOnUi(() -> {
                    this.obd = session;
                    renderVehicle(info, finalVin, readiness, codes);
                    startLive(session);
                });
            } catch (Exception error) {
                String message = error.getMessage() == null ? error.toString() : error.getMessage();
                runOnUi(() -> showConnectionFailure(message));
            }
        });
    }

    private void stopSession() {
        liveRunning = false;
        if (transport != null) {
            transport.close();
            transport = null;
        }
        obd = null;
        connectButton.setText(R.string.connect);
        connectButton.setOnClickListener(view -> chooseAdapter());
        valueAdapter.setText(R.string.not_connected);
        valueProtocol.setText("-");
        valueVin.setText("-");
        valueMil.setText("-");
        valueCodes.setText("-");
        codesContainer.removeAllViews();
        findViewById(R.id.clear_button).setVisibility(View.GONE);
        liveContainer.removeAllViews();
        chartRpm.reset();
        chartSpeed.reset();
        codesEmpty.setVisibility(View.GONE);
    }

    private void startLive(Obd2 session) {
        liveRunning = true;
        worker.execute(() -> {
            List<Pid> pids = Arrays.asList(Pid.RPM, Pid.SPEED, Pid.COOLANT, Pid.VOLTAGE, Pid.THROTTLE);
            while (liveRunning) {
                try {
                    Map<String, Double> values = session.readPids(pids);
                    runOnUi(() -> renderLive(values));
                } catch (Exception error) {
                    liveRunning = false;
                    break;
                }
                try {
                    Thread.sleep(900);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }

    // --------------------------------------------------------------- render

    private void renderVehicle(Elm327.AdapterInfo info, String vin, Obd2.Readiness readiness, List<TroubleCode> codes) {
        valueProtocol.setText(info.protocolName());
        valueVin.setText(vin);
        valueMil.setText(readiness.milOn ? R.string.mil_on : R.string.mil_off);
        valueMil.setTextColor(0xFF000000 | (readiness.milOn ? 0xC62828 : 0x2E7D32));
        valueCodes.setText(String.valueOf(codes.size()));

        lastSession = new Session(System.currentTimeMillis(), info.identity, info.protocolName(), vin,
                readiness.milOn, readiness.incomplete, codes, lastLive);
        findViewById(R.id.share_button).setVisibility(View.VISIBLE);
        findViewById(R.id.clear_button).setVisibility(codes.isEmpty() ? View.GONE : View.VISIBLE);

        try {
            new HistoryStore(this).save(lastSession);
        } catch (Exception error) {
            // A failed save must not stop the screen from showing the car.
        }

        codesContainer.removeAllViews();
        codesEmpty.setVisibility(codes.isEmpty() ? View.VISIBLE : View.GONE);
        for (TroubleCode code : codes) {
            codesContainer.addView(codeRow(code));
        }

        if (!readiness.incomplete.isEmpty()) {
            TextView monitors = new TextView(this);
            monitors.setText(getString(R.string.label_monitors) + ": " + join(readiness.incomplete));
            monitors.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            monitors.setPadding(0, dp(10), 0, 0);
            codesContainer.addView(monitors);
        }
    }

    private View codeRow(TroubleCode code) {
        boolean arabic = LocaleHelper.language(this).equals("ar");
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(12), 0, dp(12));
        row.setClickable(true);
        row.setBackgroundResource(android.R.drawable.list_selector_background);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView codeText = new TextView(this);
        codeText.setText(code.code);
        codeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        codeText.setTypeface(codeText.getTypeface(), android.graphics.Typeface.BOLD);
        top.addView(codeText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView severity = new TextView(this);
        severity.setText(arabic ? code.severityAr() : code.severityEn());
        severity.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        severity.setPadding(dp(10), dp(4), dp(10), dp(4));
        severity.setTextColor(severityColour(code.severity));
        severity.setBackgroundColor(severityBackground(code.severity));
        top.addView(severity);

        row.addView(top);

        TextView meaning = new TextView(this);
        meaning.setText(arabic ? code.meaningAr : code.meaningEn);
        meaning.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        meaning.setPadding(0, dp(4), 0, 0);
        if (arabic) {
            meaning.setGravity(Gravity.END);
            meaning.setTextDirection(View.TEXT_DIRECTION_RTL);
        }
        row.addView(meaning);

        row.setOnClickListener(view -> {
            Intent intent = new Intent(this, CodeActivity.class);
            intent.putExtra(CodeActivity.EXTRA_CODE, code.code);
            startActivity(intent);
        });
        return row;
    }

    private void renderLive(Map<String, Double> values) {
        lastLive = new LinkedHashMap<>(values);
        if (values.containsKey("rpm")) {
            chartRpm.push(values.get("rpm").floatValue());
        }
        if (values.containsKey("speed")) {
            chartSpeed.push(values.get("speed").floatValue());
        }
        if (values.containsKey("rpm")) {
            gaugeRpm.setValue(values.get("rpm"));
        }
        if (values.containsKey("speed")) {
            gaugeSpeed.setValue(values.get("speed"));
        }
        if (values.containsKey("coolant")) {
            gaugeCoolant.setValue(values.get("coolant"));
        }
        if (recording != null) {
            recording.add(System.currentTimeMillis(), values);
        }
        liveContainer.removeAllViews();
        String[] order = {"rpm", "speed", "coolant", "voltage", "throttle"};
        String[] units = {"rpm", "km/h", "C", "V", "%"};
        for (int index = 0; index < order.length; index++) {
            Double value = values.get(order[index]);
            if (value == null) {
                continue;
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(6), 0, dp(6));

            TextView label = new TextView(this);
            label.setText(order[index]);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView reading = new TextView(this);
            boolean whole = units[index].equals("rpm") || units[index].equals("km/h") || units[index].equals("C");
            reading.setText((whole ? String.valueOf(Math.round(value)) : String.format(java.util.Locale.ROOT, "%.1f", value)) + " " + units[index]);
            reading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            reading.setTypeface(reading.getTypeface(), android.graphics.Typeface.BOLD);
            row.addView(reading);
            liveContainer.addView(row);
        }
    }

    /**
     * Clearing codes hides a problem instead of fixing it, so it asks first and
     * says what it hides in plain words rather than a generic confirmation.
     */
    private void confirmClear() {
        if (obd == null) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_title)
                .setMessage(R.string.clear_body)
                .setPositiveButton(R.string.clear_confirm, (dialog, which) -> clearCodes())
                .setNegativeButton(R.string.clear_cancel, null)
                .show();
    }

    private void clearCodes() {
        final Obd2 session = obd;
        if (session == null) {
            return;
        }
        worker.execute(() -> {
            try {
                session.clearCodes();
                List<TroubleCode> codes = new ArrayList<>();
                codes.addAll(session.troubleCodes(Obd2.CodeKind.STORED));
                codes.addAll(session.troubleCodes(Obd2.CodeKind.PENDING));
                codes.addAll(session.troubleCodes(Obd2.CodeKind.PERMANENT));
                runOnUi(() -> {
                    codesContainer.removeAllViews();
                    codesEmpty.setVisibility(codes.isEmpty() ? View.VISIBLE : View.GONE);
                    valueCodes.setText(String.valueOf(codes.size()));
                    valueMil.setText(R.string.mil_off);
                    valueMil.setTextColor(0xFF2E7D32);
                    findViewById(R.id.clear_button).setVisibility(View.GONE);
                    for (TroubleCode code : codes) {
                        codesContainer.addView(codeRow(code));
                    }
                    toast(getString(R.string.clear_done));
                });
            } catch (Exception error) {
                runOnUi(() -> toast(error.getMessage() == null ? error.toString() : error.getMessage()));
            }
        });
    }

    /** Start or stop keeping the live values, and share them as a CSV when stopped. */
    private void toggleRecording() {
        Button button = findViewById(R.id.record_button);
        if (recording == null) {
            recording = new LiveRecording(System.currentTimeMillis());
            button.setText(R.string.record_stop);
            toast(getString(R.string.record_start));
            return;
        }
        LiveRecording finished = recording;
        recording = null;
        button.setText(R.string.record_start);
        if (finished.isEmpty()) {
            toast(getString(R.string.record_saved));
            return;
        }
        try {
            File directory = new File(getCacheDir(), "reports");
            if (!directory.exists() && !directory.mkdirs()) {
                throw new java.io.IOException("could not create the report folder");
            }
            String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.ROOT)
                    .format(new java.util.Date(System.currentTimeMillis()));
            File csv = new File(directory, "fahis-live-" + stamp + ".csv");
            try (FileOutputStream out = new FileOutputStream(csv)) {
                out.write(finished.toCsv().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(this,
                    getPackageName() + ".files", csv);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/csv");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_SUBJECT, "Fahis live recording " + stamp);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, getString(R.string.record_saved)));
        } catch (Exception error) {
            toast(error.getMessage() == null ? error.toString() : error.getMessage());
        }
    }

    /** Write the text and the PDF to the cache and hand both to the share sheet. */
    private void shareReport() {
        if (lastSession == null) {
            return;
        }
        Session session = new Session(lastSession.readAt, lastSession.adapter, lastSession.protocol,
                lastSession.vin, lastSession.milOn, lastSession.monitorsIncomplete, lastSession.codes, lastLive);
        try {
            File directory = new File(getCacheDir(), "reports");
            if (!directory.exists() && !directory.mkdirs()) {
                throw new java.io.IOException("could not create the report folder");
            }
            String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.ROOT)
                    .format(new java.util.Date(session.readAt));
            File text = new File(directory, "fahis-" + stamp + ".txt");
            File pdf = new File(directory, "fahis-" + stamp + ".pdf");
            String body = TextReport.render(session);
            try (FileOutputStream out = new FileOutputStream(text)) {
                out.write(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            try (FileOutputStream out = new FileOutputStream(pdf)) {
                out.write(PdfReport.render(session));
            }
            android.net.Uri pdfUri = androidx.core.content.FileProvider.getUriForFile(this,
                    getPackageName() + ".files", pdf);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/pdf");
            share.putExtra(Intent.EXTRA_STREAM, pdfUri);
            share.putExtra(Intent.EXTRA_SUBJECT, "Fahis report " + stamp);
            share.putExtra(Intent.EXTRA_TEXT, body);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, getString(R.string.share_chooser)));
        } catch (Exception error) {
            toast(error.getMessage() == null ? error.toString() : error.getMessage());
        }
    }

    // -------------------------------------------------------------- helpers

    private int severityColour(TroubleCode.Severity severity) {
        switch (severity) {
            case STOP: return 0xFFC62828;
            case FIX_SOON: return 0xFFB26A00;
            case MONITOR: return 0xFF2F6BFF;
            default: return 0xFF5A6272;
        }
    }

    private int severityBackground(TroubleCode.Severity severity) {
        switch (severity) {
            case STOP: return 0x14C62828;
            case FIX_SOON: return 0x14B26A00;
            case MONITOR: return 0x142F6BFF;
            default: return 0x145A6272;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static String join(List<String> items) {
        StringBuilder text = new StringBuilder();
        for (String item : items) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(item);
        }
        return text.toString();
    }

    private void runOnUi(Runnable action) {
        main.post(action);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
