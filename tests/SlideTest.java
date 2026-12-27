// SPDX-License-Identifier: Apache-2.0
package org.missing_foss.literalclock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The slide buttons: what the plugin publishes for the page when one is pressed. Run by NightTest. */
final class SlideTest {
    /** An app before the event: it refuses this one subscription alone. */
    static final class BeforeSlides extends NightTest.Host {
        @Override public void subscribe(String event) {
            if (event.equals("screensaver.slide")) throw new IllegalArgumentException("Unknown event");
            super.subscribe(event);
        }
    }

    /** An app that has taken its four publications this second. */
    static final class Busy extends NightTest.Host {
        boolean busy;
        @Override public void publishScreensaverAsset(String key, String title, String entry, Map<String, Object> data) {
            if (busy) throw new IllegalStateException("At most four screensaver changes per second are supported");
            super.publishScreensaverAsset(key, title, entry, data);
        }
    }

    static long now;

    static Map<String, Object> carousel(String every, String... names) {
        List<Object> rows = new ArrayList<>();
        for (String name : names) rows.add(NightTest.map("language", name));
        return NightTest.map("nightMode", false, "carousel", true, "carouselEvery", every, "carouselLanguages", rows);
    }

    static void press(LiteralClockPlugin plugin, String direction) {
        plugin.onEvent("ks.screensaver.slide", NightTest.map("direction", direction));
    }

    /** The place in a list of n the page shows, by its own rule (wordclock.js, carouselName). */
    static int place(NightTest.Host host, int period, int n) {
        int slot = (int) (now / period);
        Object held = host.options.get("carouselHeld"), offset = host.options.get("carouselOffset");
        if (held != null) slot = (slot == (Integer) held - 1 ? (Integer) held : slot) + (Integer) offset;
        return Math.floorMod(slot, n);
    }

    static void steps(String every, int period) {
        // Slot 300 of three languages: the clock is at the first.
        now = 300L * period + period - 1;
        NightTest.Host host = new NightTest.Host();
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> now, false);
        plugin.start(host, carousel(every, "English", "Deutsch", "Français"));
        assert host.subscribed.contains("screensaver.slide") : host.subscribed;
        assert place(host, period, 3) == 0 && !host.options.containsKey("carouselHeld") : "the clock's own place";
        press(plugin, "next");
        assert place(host, period, 3) == 1 : every + ": next is the second";
        now += 1;
        assert place(host, period, 3) == 1 : every + ": a boundary a minute later doesn't take it away";
        now += period - 1;
        assert place(host, period, 3) == 1 : every + ": a full period on, still there until the boundary";
        now += 1;
        assert place(host, period, 3) == 2 : every + ": then the carousel goes on from there";
        now += period;
        assert place(host, period, 3) == 0 : every + ": at its usual pace";

        press(plugin, "previous");
        assert place(host, period, 3) == 2 : every + ": previous wraps to the last";
        press(plugin, "next");
        assert place(host, period, 3) == 0 : every + ": next wraps to the first";
        press(plugin, "previous");
        press(plugin, "previous");
        assert place(host, period, 3) == 1 : every + ": two presses, two languages";
        int published = host.publications;
        press(plugin, "sideways");
        assert host.publications == published : "an unknown direction does nothing";

        // Another list starts from the clock again; another colour doesn't.
        Map<String, Object> settings = carousel(every, "English", "Deutsch", "Français");
        settings.put("litColor", "#123456");
        plugin.configure(settings);
        assert place(host, period, 3) == 1 && host.options.containsKey("carouselHeld") : "a colour keeps the step";
        plugin.configure(carousel(every, "Deutsch", "English"));
        assert !host.options.containsKey("carouselHeld") : "another list drops it";
        plugin.stop();
        press(plugin, "next");
    }

    static void nothingToStep() {
        for (Map<String, Object> settings : new Map[] {
                carousel("1 hour", "English"), carousel("1 hour", "English", "English"), carousel("1 hour"), off()}) {
            NightTest.Host host = new NightTest.Host();
            LiteralClockPlugin plugin = new LiteralClockPlugin(() -> now, false);
            plugin.start(host, settings);
            int published = host.publications;
            press(plugin, "next");
            press(plugin, "previous");
            assert host.publications == published : "nothing to step: " + settings;
            plugin.stop();
        }
    }

    static Map<String, Object> off() {
        Map<String, Object> settings = carousel("1 hour", "English", "Deutsch");
        settings.put("carousel", false);
        return settings;
    }

    static void repeats() {
        now = 300 * 60;
        NightTest.Host host = new NightTest.Host();
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> now, false);
        plugin.start(host, carousel("1 hour", "English", "English", "Deutsch"));
        press(plugin, "next");
        assert place(host, 60, 3) == 2 : "past the second English, which would look like nothing happened";
        plugin.stop();
    }

    static void olderApp() {
        BeforeSlides host = new BeforeSlides();
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> now, false);
        plugin.start(host, new java.util.HashMap<>());
        assert host.subscribed.contains("device.light") && host.commands.contains("getLightLevel") : "night goes on without it";
        plugin.onEvent("ks.device.light", NightTest.map("lux", 1.0));
        assert "#822222".equals(host.options.get("lit")) : "and still follows the light sensor";
        plugin.stop();
    }

    static void tooFast() {
        now = 300 * 60;
        Busy host = new Busy();
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> now, false);
        plugin.start(host, carousel("1 hour", "English", "Deutsch", "Français"));
        host.busy = true;
        press(plugin, "next");
        press(plugin, "next");
        host.busy = false;
        plugin.minute();
        assert place(host, 60, 3) == 2 : "presses the app was too busy for are not lost";
        plugin.stop();
    }

    /** The minute's check falls among quick presses, just as the time window opens. */
    static void busyMinute() {
        now = 22 * 60 - 1;
        Busy host = new Busy();
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> now, false);
        Map<String, Object> settings = carousel("1 hour", "English", "Deutsch");
        settings.put("nightMode", true);
        settings.put("nightBy", "Time window");
        plugin.start(host, settings);
        assert "#FFFFFF".equals(host.options.get("lit")) : "21:59: day";
        host.busy = true;
        press(plugin, "next");
        now++;
        plugin.minute(); // Thrown from here, the refusal would end the ticker's checks for good.
        host.busy = false;
        now++;
        plugin.minute();
        assert "#822222".equals(host.options.get("lit")) && host.options.containsKey("carouselHeld")
                : "the next check publishes both the night and the step";
        plugin.stop();
    }

    static void restart() {
        now = 300 * 60;
        NightTest.Host host = new NightTest.Host();
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> now, false);
        plugin.start(host, carousel("1 hour", "English", "Deutsch"));
        press(plugin, "next");
        assert host.options.containsKey("carouselHeld");
        plugin.stop();
        plugin.start(host, carousel("1 hour", "English", "Deutsch"));
        assert !host.options.containsKey("carouselHeld") : "a restart goes back to the clock's own turn";
        plugin.stop();
    }

    static void run() {
        steps("5 minutes", 5);
        steps("1 hour", 60);
        steps("1 day", 1440);
        nothingToStep();
        repeats();
        olderApp();
        tooFast();
        busyMinute();
        restart();
    }
}
