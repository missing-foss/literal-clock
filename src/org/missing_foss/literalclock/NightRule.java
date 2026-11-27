// SPDX-License-Identifier: Apache-2.0
package org.missing_foss.literalclock;

import java.util.Map;

/**
 * When the clock shows its night colours: the room's light decides, or a
 * time window on a tablet without a light sensor. Kiosk Satellite's own
 * Night mode belongs to its Clock screensaver and is never reported under a
 * plugin's, so it plays no part here.
 */
final class NightRule {
    /** Day again only above the threshold by a quarter, as the stock Clock does. */
    static final double HYSTERESIS = 1.25;

    /** What is known of the light sensor. */
    enum Sensor { UNKNOWN, ABSENT, PRESENT }

    final boolean enabled;
    final boolean byLight;
    final double darkBelow;
    final int from;
    final int to;

    NightRule(boolean enabled, boolean byLight, double darkBelow, int from, int to) {
        this.enabled = enabled;
        this.byLight = byLight;
        this.darkBelow = darkBelow;
        this.from = from;
        this.to = to;
    }

    static NightRule from(Map<String, Object> settings) {
        Object lux = settings.get("nightLux");
        double darkBelow = lux instanceof Number ? ((Number) lux).doubleValue() : 5;
        if (!Double.isFinite(darkBelow) || darkBelow < 0) darkBelow = 5;
        return new NightRule(
                !Boolean.FALSE.equals(settings.get("nightMode")),
                !"Time window".equals(settings.get("nightBy")),
                darkBelow,
                minuteOfDay(settings.get("nightFrom"), 22 * 60),
                minuteOfDay(settings.get("nightTo"), 7 * 60));
    }

    /** "HH:MM" as minutes after midnight, or the fallback. */
    static int minuteOfDay(Object value, int fallback) {
        if (!(value instanceof String) || !((String) value).matches("([01][0-9]|2[0-3]):[0-5][0-9]")) return fallback;
        String time = (String) value;
        return Integer.parseInt(time.substring(0, 2)) * 60 + Integer.parseInt(time.substring(3));
    }

    /**
     * Whether it is night now. lux is the latest reading, or null when there
     * is none yet; wasNight is the last decision, for the hysteresis and for a
     * sensor that has not answered yet.
     */
    boolean night(Sensor sensor, Double lux, int minute, boolean wasNight) {
        if (!enabled) return false;
        if (byLight && sensor == Sensor.PRESENT) {
            if (lux == null) return wasNight;
            return lux <= (wasNight ? darkBelow * HYSTERESIS : darkBelow);
        }
        if (byLight && sensor == Sensor.UNKNOWN) return wasNight;
        return inWindow(minute);
    }

    boolean inWindow(int minute) {
        if (from == to) return false;
        return from < to ? minute >= from && minute < to : minute >= from || minute < to;
    }
}
