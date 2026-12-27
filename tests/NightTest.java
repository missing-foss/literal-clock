// SPDX-License-Identifier: Apache-2.0
package org.missing_foss.literalclock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import me.jxl.kiosk.plugins.PluginHost;

/** Night: the rule, and the plugin following it with the colours and the widget tint. */
public final class NightTest {
    /** A host with the night commands, answering at once. */
    static class Host implements PluginHost {
        final List<String> subscribed = new ArrayList<>();
        final List<String> commands = new ArrayList<>();
        Map<String, Object> light = map("present", true, "lux", 20.0);
        Map<String, Object> appearance = map("view", null, "night", false);
        Map<String, Object> options;
        int publications;

        public void publishScreensaverAsset(String key, String title, String entry, Map<String, Object> data) {
            options = new HashMap<>(data);
            publications++;
        }
        public void subscribe(String event) { subscribed.add(event); }
        public void executeCommand(String command, Map<String, Object> arguments, CommandCallback callback) {
            commands.add(arguments.isEmpty() ? command : command + " " + arguments.get("color"));
            if (command.equals("getLightLevel")) callback.onResult(light != null, light, light != null ? null : "failed");
            else if (command.equals("getScreensaverAppearance")) callback.onResult(true, appearance, null);
            else callback.onResult(true, null, null);
        }
        public void showWindow(String title, String message, String buttonLabel) { throw new AssertionError("no window"); }
        public void hideWindow() {}
        public void log(String message) {}

        String lastTint() {
            for (int i = commands.size() - 1; i >= 0; i--) {
                if (commands.get(i).contains("ScreensaverTint")) return commands.get(i);
            }
            return null;
        }
    }

    /** An app from before the night commands: SDK defaults throw. */
    static final class OldHost implements PluginHost {
        Map<String, Object> options;
        public void publishScreensaverAsset(String key, String title, String entry, Map<String, Object> data) {
            options = new HashMap<>(data);
        }
        public void showWindow(String title, String message, String buttonLabel) {}
        public void hideWindow() {}
        public void log(String message) {}
    }

    static Map<String, Object> map(Object... pairs) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], pairs[i + 1]);
        return m;
    }

    static int clock = 14 * 60;

    static void rule() {
        NightRule light = NightRule.from(new HashMap<>());
        NightRule.Sensor on = NightRule.Sensor.PRESENT;
        assert light.enabled && light.byLight && light.darkBelow == 5 : "on, by the light sensor, 5 lux by default";
        assert light.from == 22 * 60 && light.to == 7 * 60 : "22:00 to 07:00 by default";
        assert light.night(on, 5.0, clock, false) : "night at 5 lux";
        assert !light.night(on, 5.1, clock, false) : "day above 5 lux";
        assert light.night(on, 6.25, clock, true) : "night stays up to 6.25 lux";
        assert !light.night(on, 6.3, clock, true) : "day again above 6.25 lux";
        assert light.night(on, null, clock, true) && !light.night(on, null, clock, false)
                : "no reading yet keeps the last decision";
        assert !light.night(NightRule.Sensor.UNKNOWN, 0.0, 23 * 60, false) : "an unanswered sensor keeps it too";
        assert light.night(NightRule.Sensor.ABSENT, null, 23 * 60, false) : "no sensor: the time window";
        assert !light.night(NightRule.Sensor.ABSENT, null, 12 * 60, true) : "no sensor, noon: day";

        NightRule off = NightRule.from(map("nightMode", false));
        assert !off.night(on, 0.0, 23 * 60, true) : "Night mode off: always day";

        NightRule window = NightRule.from(map("nightBy", "Time window", "nightFrom", "22:00", "nightTo", "07:00"));
        assert window.night(on, 500.0, 23 * 60, false) : "the window ignores the sensor";
        assert window.night(on, 0.0, 22 * 60, false) && window.night(on, 0.0, 6 * 60 + 59, false);
        assert !window.night(on, 0.0, 7 * 60, false) && !window.night(on, 0.0, 21 * 60 + 59, false);
        NightRule early = NightRule.from(map("nightBy", "Time window", "nightFrom", "01:00", "nightTo", "05:00"));
        assert early.night(on, 0.0, 60, false) && !early.night(on, 0.0, 5 * 60, false)
                && !early.night(on, 0.0, 23 * 60, false) : "a window inside one day";
        NightRule none = NightRule.from(map("nightBy", "Time window", "nightFrom", "03:00", "nightTo", "03:00"));
        assert !none.night(on, 0.0, 3 * 60, false) : "an empty window is never night";

        NightRule bad = NightRule.from(map("nightLux", -1.0, "nightFrom", "25:00", "nightTo", 7));
        assert bad.darkBelow == 5 && bad.from == 22 * 60 && bad.to == 7 * 60 : "bad values fall back";
    }

    static void plugin() {
        Host host = new Host();
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> clock, false);
        Map<String, Object> settings = new HashMap<>();
        plugin.start(host, settings);
        assert host.subscribed.contains("screensaver.view") && host.subscribed.contains("screensaver.appearance")
                && host.subscribed.contains("device.light") : host.subscribed;
        assert "#FFFFFF".equals(host.options.get("lit")) : "20 lux: day";
        int published = host.publications;

        plugin.onEvent("ks.device.light", map("lux", 3.0));
        assert host.publications == published + 1 : "night publishes again";
        assert "#822222".equals(host.options.get("lit")) && "#1A0A0A".equals(host.options.get("unlit"))
                && "#000000".equals(host.options.get("background")) : host.options;
        assert host.lastTint() == null : "no tint while the screensaver is not on screen";

        plugin.onEvent("ks.screensaver.view", map("view", LiteralClockPlugin.VIEW));
        assert "setScreensaverTint #822222".equals(host.lastTint()) : "on screen at night: the widgets turn red";
        int tints = host.commands.size();
        plugin.onEvent("ks.device.light", map("lux", 6.0));
        assert host.publications == published + 1 && host.commands.size() == tints : "6 lux stays night, unchanged";

        plugin.onEvent("ks.device.light", map("lux", 7.0));
        assert "#FFFFFF".equals(host.options.get("lit")) : "7 lux: day";
        assert "clearScreensaverTint".equals(host.lastTint()) : "by day the widgets get their colours back";

        plugin.onEvent("ks.device.light", map("lux", 1.0));
        plugin.onEvent("ks.screensaver.view", map("view", null));
        int before = host.commands.size();
        plugin.onEvent("ks.screensaver.view", map("view", LiteralClockPlugin.VIEW));
        assert host.commands.size() == before + 1 && "setScreensaverTint #822222".equals(host.lastTint())
                : "the tint is set again each time the screensaver shows";
        plugin.onEvent("ks.screensaver.view", map("view", "clock"));
        plugin.onEvent("ks.device.light", map("lux", 50.0));
        assert "setScreensaverTint #822222".equals(host.lastTint()) : "no clearing under another screensaver";

        settings = map("nightLitColor", "#334455", "nightUnlitColor", "#010203", "nightBackgroundColor", "#0A0B0C");
        plugin.configure(settings);
        plugin.onEvent("ks.device.light", map("lux", 0.0));
        assert "#334455".equals(host.options.get("lit")) && "#010203".equals(host.options.get("unlit"))
                && "#0A0B0C".equals(host.options.get("background")) : "the night colours are settings";
        plugin.onEvent("ks.screensaver.view", map("view", LiteralClockPlugin.VIEW));
        assert "setScreensaverTint #334455".equals(host.lastTint()) : "the widgets take the night lit colour";

        settings.put("nightMode", false);
        plugin.configure(settings);
        assert "#FFFFFF".equals(host.options.get("lit")) && "clearScreensaverTint".equals(host.lastTint())
                : "Night mode off: day, tint cleared";

        plugin.stop();
        int after = host.publications;
        plugin.onEvent("ks.device.light", map("lux", 50.0));
        plugin.minute();
        assert host.publications == after : "nothing after stop";
    }

    static void hostNightIgnored() {
        // Kiosk Satellite's night is its Clock's alone: a night: true in the
        // appearance, even under this screensaver, doesn't make it night.
        Host host = new Host();
        host.light = map("present", true, "lux", 300.0);
        host.appearance = map("view", LiteralClockPlugin.VIEW, "night", true);
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> clock, false);
        plugin.start(host, new HashMap<>());
        assert "#FFFFFF".equals(host.options.get("lit")) : "300 lux: day, whatever the host says";
        plugin.onEvent("ks.screensaver.appearance", map("view", LiteralClockPlugin.VIEW, "night", true));
        assert "#FFFFFF".equals(host.options.get("lit")) : "still day";
        plugin.onEvent("ks.device.light", map("lux", 2.0));
        assert "#822222".equals(host.options.get("lit")) : "the room goes dark: night";
        plugin.stop();
    }

    static void noSensor() {
        Host host = new Host();
        host.light = map("present", false, "lux", null);
        clock = 23 * 60;
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> clock, false);
        plugin.start(host, new HashMap<>());
        assert "#822222".equals(host.options.get("lit")) : "no sensor, 23:00: night by the window";
        clock = 7 * 60;
        plugin.minute();
        assert "#FFFFFF".equals(host.options.get("lit")) : "07:00: day, at the minute's check";
        plugin.stop();

        host = new Host();
        host.light = null;
        clock = 23 * 60;
        plugin = new LiteralClockPlugin(() -> clock, false);
        plugin.start(host, new HashMap<>());
        assert "#822222".equals(host.options.get("lit")) : "a failed light read is no sensor";
        plugin.stop();
    }

    static void oldApp() {
        OldHost host = new OldHost();
        clock = 23 * 60;
        LiteralClockPlugin plugin = new LiteralClockPlugin(() -> clock, false);
        plugin.start(host, new HashMap<>());
        assert "#822222".equals(host.options.get("lit")) : "without the host's commands, the window decides";
        clock = 12 * 60;
        plugin.minute();
        assert "#FFFFFF".equals(host.options.get("lit"));
        plugin.stop();
        clock = 14 * 60;
    }

    public static void main(String[] args) {
        rule();
        plugin();
        hostNightIgnored();
        noSensor();
        oldApp();
        SlideTest.run();
        System.out.println("NightTest: ok");
    }
}
