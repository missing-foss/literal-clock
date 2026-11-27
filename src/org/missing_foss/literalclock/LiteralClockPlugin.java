// SPDX-License-Identifier: Apache-2.0
package org.missing_foss.literalclock;

import java.util.Calendar;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.PluginHost;

/**
 * The word clock screensaver. Kiosk Satellite owns when it shows; this
 * publishes the renderer, again when a setting that changes it does, and
 * again when night starts or ends, when it also tints the widgets.
 */
public final class LiteralClockPlugin implements KioskPlugin {
    static final String KEY = "literal_clock";
    static final String TITLE = "Literal Clock";
    static final String ENTRY = "clock/index.html";
    /** How Kiosk Satellite names this screensaver while it is on screen. */
    static final String VIEW = "plugin:literal-clock:" + KEY;

    private final IntSupplier minuteOfDay;
    private final boolean tick;
    private PluginHost host;
    private Map<String, Object> settings;
    private Map<String, Object> published;
    private ScheduledExecutorService ticker;

    // What the host has told us, and the last decision.
    private NightRule.Sensor sensor = NightRule.Sensor.UNKNOWN;
    private Double lux;
    private boolean onScreen;
    private boolean night;
    private String tint;

    public LiteralClockPlugin() {
        this(() -> {
            Calendar now = Calendar.getInstance();
            return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        }, true);
    }

    /** For the tests: a clock of their own, and no ticker thread. */
    LiteralClockPlugin(IntSupplier minuteOfDay, boolean tick) {
        this.minuteOfDay = minuteOfDay;
        this.tick = tick;
    }

    @Override
    public synchronized void start(PluginHost host, Map<String, Object> settings) {
        this.host = host;
        this.settings = settings;
        update();
        // Subscribe first, then read the current state, so no change falls between.
        try {
            host.subscribe("screensaver.view");
            host.subscribe("screensaver.appearance");
            host.subscribe("device.light");
            host.executeCommand("getLightLevel", Collections.emptyMap(), (ok, data, error) -> light(ok, data));
            host.executeCommand("getScreensaverAppearance", Collections.emptyMap(), (ok, data, error) -> {
                if (ok && data instanceof Map) appearance((Map<?, ?>) data);
            });
        } catch (RuntimeException | LinkageError e) {
            // An app without them: the time window decides, and nothing is tinted.
            log("night: host state unavailable, using the time window: " + e);
            sensor = NightRule.Sensor.ABSENT;
            update();
        }
        if (tick) {
            ticker = Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "literal-clock-night");
                thread.setDaemon(true);
                return thread;
            });
            // The rule is read every minute, for the time window.
            ticker.scheduleAtFixedRate(this::minute, 60, 60, TimeUnit.SECONDS);
        }
    }

    @Override
    public synchronized void configure(Map<String, Object> settings) {
        this.settings = settings;
        update();
    }

    /** The minute's check. */
    synchronized void minute() {
        update();
    }

    private synchronized void light(boolean ok, Object data) {
        if (host == null) return;
        Map<?, ?> reading = ok && data instanceof Map ? (Map<?, ?>) data : null;
        if (reading == null || !Boolean.TRUE.equals(reading.get("present"))) {
            sensor = NightRule.Sensor.ABSENT;
        } else {
            sensor = NightRule.Sensor.PRESENT;
            if (reading.get("lux") instanceof Number) lux = ((Number) reading.get("lux")).doubleValue();
        }
        update();
    }

    private synchronized void appearance(Map<?, ?> appearance) {
        if (host == null) return;
        // Only which screensaver is on screen, for the tint: the host's
        // night is its Clock's alone, never reported under this one.
        onScreen = VIEW.equals(appearance.get("view"));
        if (!onScreen) tint = null;
        update();
    }

    @Override
    public synchronized void execute(String command, Map<String, Object> arguments) {}

    @Override
    public synchronized void onEvent(String event, Map<String, Object> payload) {
        if (host == null || payload == null) return;
        if ("ks.device.light".equals(event) && payload.get("lux") instanceof Number) {
            sensor = NightRule.Sensor.PRESENT;
            lux = ((Number) payload.get("lux")).doubleValue();
            update();
        } else if ("ks.screensaver.appearance".equals(event)) {
            appearance(payload);
        } else if ("ks.screensaver.view".equals(event)) {
            boolean shown = VIEW.equals(payload.get("view"));
            // The host drops the tint when the screensaver leaves the screen,
            // so it is set again each time it comes back.
            if (!shown) tint = null;
            onScreen = shown;
            update();
        }
    }

    private void update() {
        if (host == null || settings == null) return;
        night = NightRule.from(settings).night(sensor, lux, minuteOfDay.getAsInt(), night);
        Map<String, Object> options = ClockOptions.from(settings, night);
        // Publishing recreates the page, so only on a change.
        if (!options.equals(published)) {
            host.publishScreensaverAsset(KEY, TITLE, ENTRY, options);
            published = options;
        }
        String wanted = night ? ClockOptions.nightLit(settings) : null;
        if (!onScreen || (wanted == null ? tint == null : wanted.equals(tint))) return;
        try {
            if (wanted != null) {
                host.executeCommand("setScreensaverTint", Collections.singletonMap("color", wanted), (ok, data, error) -> {
                    if (!ok) log("night: tint refused: " + error);
                });
            } else {
                host.executeCommand("clearScreensaverTint", Collections.emptyMap(), (ok, data, error) -> {});
            }
            tint = wanted;
        } catch (RuntimeException | LinkageError e) {
            log("night: tint unavailable: " + e);
            onScreen = false;
        }
    }

    private void log(String message) {
        try {
            host.log(message);
        } catch (RuntimeException e) {
            // Logging must never stop the clock.
        }
    }

    @Override
    public synchronized void stop() {
        // Kiosk Satellite removes the renderer, the tint and the subscriptions when the session ends.
        if (ticker != null) ticker.shutdownNow();
        ticker = null;
        host = null;
        published = null;
        tint = null;
    }
}
