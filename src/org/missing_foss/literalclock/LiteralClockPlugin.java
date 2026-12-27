// SPDX-License-Identifier: Apache-2.0
package org.missing_foss.literalclock;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.PluginHost;

/**
 * The word clock screensaver. Kiosk Satellite owns when it shows; this
 * publishes the renderer, again when a setting that changes it does, and
 * again when night starts or ends, when it also tints the widgets, and when
 * a slide button steps the carousel.
 */
public final class LiteralClockPlugin implements KioskPlugin {
    static final String KEY = "literal_clock";
    static final String TITLE = "Literal Clock";
    static final String ENTRY = "clock/index.html";
    /** How Kiosk Satellite names this screensaver while it is on screen. */
    static final String VIEW = "plugin:literal-clock:" + KEY;

    /** Minutes of local time since the start of 1970, as the page counts its days. */
    private final LongSupplier localMinutes;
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

    // The slide buttons, for the page: the clock's slot from which the carousel
    // turns again, and how far its place in the list is from the clock's own.
    private boolean stepped;
    private int held;
    private int offset;

    public LiteralClockPlugin() {
        this(() -> {
            Calendar now = Calendar.getInstance();
            return Math.floorDiv(now.getTimeInMillis() + now.get(Calendar.ZONE_OFFSET) + now.get(Calendar.DST_OFFSET), 60000L);
        }, true);
    }

    /** For the tests: a clock of their own, and no ticker thread. */
    LiteralClockPlugin(LongSupplier localMinutes, boolean tick) {
        this.localMinutes = localMinutes;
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
        // On its own: an app without the slide event refuses it, and night goes on.
        try {
            host.subscribe("screensaver.slide");
        } catch (RuntimeException | LinkageError olderApp) {}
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
        // Another list or interval: the steps taken in the old one mean nothing in it.
        if (this.settings != null && !carousel(this.settings).equals(carousel(settings))) stepped = false;
        this.settings = settings;
        update();
    }

    private static String carousel(Map<String, Object> settings) {
        Map<String, Object> options = ClockOptions.from(settings);
        return options.get("carousel") + "\n" + options.get("carouselEvery") + "\n" + options.get("carouselLanguages");
    }

    /** The minute's check. It must not throw: the ticker drops a task that does, and with it the time window. */
    synchronized void minute() {
        try {
            update();
        } catch (IllegalStateException busy) {
            // Too soon after quick presses: the next check publishes it.
        }
    }

    /**
     * A slide button: the next or the previous language of the list. It stays
     * until the clock's first boundary at least a full period away, and the
     * carousel goes on from there. Rows that repeat the language on screen
     * are passed over, so a press always changes it.
     */
    private void step(int by) {
        Map<String, Object> options = ClockOptions.from(settings);
        String[] names = ((String) options.get("carouselLanguages")).split("\n");
        if (!Boolean.TRUE.equals(options.get("carousel")) || new HashSet<>(Arrays.asList(names)).size() < 2) return;
        // The page's own count, in wordclock.js: carouselName.
        Object every = options.get("carouselEvery");
        int period = "5 minutes".equals(every) ? 5 : "1 day".equals(every) ? 1440 : 60;
        int slot = (int) Math.floorDiv(localMinutes.getAsLong(), (long) period);
        int place = !stepped ? slot : (slot == held - 1 ? held : slot) + offset;
        String shown = names[Math.floorMod(place, names.length)];
        do place += by; while (names[Math.floorMod(place, names.length)].equals(shown));
        stepped = true;
        held = slot + 1;
        offset = Math.floorMod(place - held, names.length);
        try {
            update();
        } catch (IllegalStateException busy) {
            // The app takes four publications a second: quicker presses show together, a second later.
            if (ticker != null) ticker.schedule(this::minute, 1, TimeUnit.SECONDS);
        }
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
        } else if ("ks.screensaver.slide".equals(event)) {
            if ("next".equals(payload.get("direction"))) step(1);
            else if ("previous".equals(payload.get("direction"))) step(-1);
        }
    }

    private void update() {
        if (host == null || settings == null) return;
        night = NightRule.from(settings).night(sensor, lux, (int) Math.floorMod(localMinutes.getAsLong(), 1440L), night);
        Map<String, Object> options = ClockOptions.from(settings, night);
        if (stepped) {
            options.put("carouselHeld", held);
            options.put("carouselOffset", offset);
        }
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
        stepped = false;
    }
}
