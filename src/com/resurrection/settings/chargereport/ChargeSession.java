/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** One recorded charge. Points are [seconds, watts, level, temperature]. */
final class ChargeSession {
    final long start;
    final int from;
    final int to;
    final long minutes;
    final double peak;
    final double temp;
    final int plugged;
    final double[][] points;
    final int real;
    final double fullAt;
    final double xMax;
    final boolean idle;
    final double average;
    final long chargeMinutes;

    ChargeSession(JSONObject session) {
        start = session.optLong("start");
        from = session.optInt("from");
        to = session.optInt("to");
        minutes = session.optLong("minutes");
        peak = session.optDouble("peak", 0);
        temp = session.optDouble("temp", 0);
        plugged = session.optInt("plugged");
        double[][] curve = curve(session.optJSONArray("curve"));
        int count = curve.length;
        double last = count > 0 ? curve[count - 1][0] : 0;
        double full = last;
        for (double[] point : curve) {
            if (point[2] >= to) {
                full = point[0];
                break;
            }
        }
        fullAt = full;
        idle = count > 0 && minutes * 60 > full + 600;
        double end = idle ? Math.min(last, full + Math.max(600, 0.35 * full)) : last;
        List<double[]> kept = new ArrayList<>();
        double[] next = null;
        for (double[] point : curve) {
            if (point[0] <= end) {
                kept.add(point);
            } else if (next == null) {
                next = point;
            }
        }
        real = kept.size();
        if (next != null && real > 0 && kept.get(real - 1)[0] < end) {
            double[] a = kept.get(real - 1);
            double f = (end - a[0]) / (next[0] - a[0]);
            kept.add(new double[] {end, a[1] + (next[1] - a[1]) * f,
                    a[2] + (next[2] - a[2]) * f, a[3] + (next[3] - a[3]) * f});
        }
        points = kept.toArray(new double[0][]);
        xMax = Math.max(1, end);
        double area = 0;
        for (int i = 1; i < count && curve[i][0] <= full; i++) {
            area += (curve[i][0] - curve[i - 1][0]) * (curve[i][1] + curve[i - 1][1]) / 2;
        }
        double span = count > 0 ? full - curve[0][0] : 0;
        average = idle && span > 0 ? area / span : session.optDouble("avg", 0);
        chargeMinutes = idle ? Math.round(full / 60) : minutes;
    }

    int peakIndex() {
        int best = 0;
        for (int i = 1; i < real; i++) {
            if (points[i][1] > points[best][1]) {
                best = i;
            }
        }
        return best;
    }

    private static double[][] curve(JSONArray array) {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; array != null && i < array.length(); i++) {
            JSONArray point = array.optJSONArray(i);
            if (point != null && point.length() >= 4) {
                out.add(new double[] {point.optDouble(0), point.optDouble(1),
                        point.optDouble(2), point.optDouble(3)});
            }
        }
        return out.toArray(new double[0][]);
    }
}
