package com.jhon1.calfree.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

/**
 * Perfil y metas por cuenta (Mifflin-St Jeor).
 * El perfil se guarda en profile_<uid>, las metas en goals_<uid>.
 * Cuando cambia el peso, las metas se recalculan solas.
 */
public final class Goals {

    public static final double FALLBACK_KCAL = 2000;
    public static final double FALLBACK_PROTEIN = 120;
    public static final double FALLBACK_CARBS = 250;
    public static final double FALLBACK_FATS = 70;
    public static final double FALLBACK_FIBER = 30;
    public static final double FALLBACK_SUGAR = 50;
    public static final double FALLBACK_SODIUM = 2300;

    private static final long CHECK_IN_MS = 7L * 24 * 60 * 60 * 1000;

    private Goals() {
    }

    // ---------------------------------------------------------------- storage

    public static JSONObject loadProfile(Context context, String uid) {
        try {
            String raw = Accounts.prefs(context).getString("profile_" + uid, "");
            if (raw.isEmpty()) {
                return null;
            }
            return new JSONObject(raw);
        } catch (Exception e) {
            return null;
        }
    }

    public static JSONObject loadGoals(Context context, String uid) {
        try {
            String raw = Accounts.prefs(context).getString("goals_" + uid, "");
            if (raw.isEmpty()) {
                return null;
            }
            return new JSONObject(raw);
        } catch (Exception e) {
            return null;
        }
    }

    /** Guarda el perfil y recalcula las metas. Devuelve las metas nuevas. */
    public static JSONObject save(Context context, String uid, JSONObject profile) {
        JSONObject goals = compute(profile);
        SharedPreferences.Editor editor = Accounts.prefs(context).edit();
        editor.putString("profile_" + uid, profile.toString());
        editor.putString("goals_" + uid, goals.toString());
        if (!Accounts.prefs(context).contains("checkin_" + uid)) {
            editor.putLong("checkin_" + uid, System.currentTimeMillis());
        }
        // Historial de peso: primer registro pesa como punto de partida.
        try {
            JSONArray history = new JSONArray(
                    Accounts.prefs(context).getString("weighhist_" + uid, "[]"));
            boolean exists = false;
            for (int i = 0; i < history.length(); i++) {
                if (Math.abs(history.getJSONObject(i).optDouble("kg", 0)
                        - profile.optDouble("weight", 0)) < 0.01) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                JSONObject entry = new JSONObject();
                entry.put("t", System.currentTimeMillis());
                entry.put("kg", profile.optDouble("weight", 0));
                history.put(entry);
                editor.putString("weighhist_" + uid, history.toString());
            }
        } catch (Exception ignored) {
        }
        editor.apply();
        return goals;
    }

    /** Actualiza el peso y recalcula las metas. Devuelve las metas nuevas. */
    public static JSONObject updateWeight(Context context, String uid, double weight) {
        JSONObject profile = loadProfile(context, uid);
        if (profile == null) {
            return null;
        }
        try {
            profile.put("weight", weight);
        } catch (Exception ignored) {
        }
        SharedPreferences.Editor editor = Accounts.prefs(context).edit();
        try {
            JSONArray history = new JSONArray(
                    Accounts.prefs(context).getString("weighhist_" + uid, "[]"));
            JSONObject entry = new JSONObject();
            entry.put("t", System.currentTimeMillis());
            entry.put("kg", weight);
            history.put(entry);
            // Máximo 50 registros: dejamos el primero y los últimos 49.
            while (history.length() > 50) {
                JSONArray trimmed = new JSONArray();
                trimmed.put(history.getJSONObject(0));
                for (int i = history.length() - 49; i < history.length(); i++) {
                    trimmed.put(history.getJSONObject(i));
                }
                history = trimmed;
            }
            editor.putString("weighhist_" + uid, history.toString());
        } catch (Exception ignored) {
        }
        JSONObject goals = compute(profile);
        editor.putString("profile_" + uid, profile.toString());
        editor.putString("goals_" + uid, goals.toString());
        editor.apply();
        return goals;
    }

    public static JSONArray weightHistory(Context context, String uid) {
        try {
            return new JSONArray(Accounts.prefs(context).getString("weighhist_" + uid, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    // ---------------------------------------------------------------- check-in

    public static boolean needsCheckIn(Context context, String uid) {
        if (loadProfile(context, uid) == null) {
            return false;
        }
        long last = Accounts.prefs(context).getLong("checkin_" + uid, 0);
        return last == 0 || System.currentTimeMillis() - last >= CHECK_IN_MS;
    }

    public static void markCheckIn(Context context, String uid) {
        Accounts.prefs(context).edit().putLong("checkin_" + uid, System.currentTimeMillis()).apply();
    }

    /** Promedio de kcal de los últimos 7 días (solo días con comida registrada). */
    public static double[] weekSummary(Context context, String uid, SharedPreferences prefs) {
        double total = 0;
        int daysWithFood = 0;
        for (int i = 1; i <= 7; i++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_MONTH, -i);
            String key = "log_" + uid + "_" + keyFor(day);
            JSONArray meals = new JSONArray();
            try {
                meals = new JSONArray(prefs.getString(key, "[]"));
            } catch (Exception ignored) {
            }
            double kcal = 0;
            for (int j = 0; j < meals.length(); j++) {
                JSONObject meal = meals.optJSONObject(j);
                if (meal != null) {
                    kcal += meal.optDouble("kcal", 0);
                }
            }
            if (meals.length() > 0) {
                daysWithFood++;
                total += kcal;
            }
        }
        return new double[]{daysWithFood == 0 ? 0 : total / daysWithFood, daysWithFood};
    }

    private static String keyFor(Calendar day) {
        return String.format(Locale.ROOT, "%04d-%02d-%02d",
                day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1,
                day.get(Calendar.DAY_OF_MONTH));
    }

    // ---------------------------------------------------------------- cálculo

    /**
     * Edad actual a partir de la fecha de nacimiento.
     * Si el perfil viejo no tiene `birthDate`, usa la edad guardada.
     */
    public static int age(JSONObject profile) {
        String birth = profile.optString("birthDate", "");
        if (!birth.isEmpty()) {
            try {
                java.time.LocalDate date = java.time.LocalDate.parse(birth);
                int years = java.time.Period.between(date, java.time.LocalDate.now()).getYears();
                if (years >= 0) {
                    return years;
                }
            } catch (Exception ignored) {
            }
        }
        return profile.optInt("age", 0);
    }

    /** Metas a partir del perfil. Claves del perfil en inglés. */
    public static JSONObject compute(JSONObject profile) {
        boolean male = "male".equals(profile.optString("sex"));
        double weight = profile.optDouble("weight", 0);
        double height = profile.optDouble("height", 0);
        int age = age(profile);

        double bmr = 10 * weight + 6.25 * height - 5 * age + (male ? 5 : -161);
        double tdee = bmr * activityFactor(profile.optString("activity", "sedentary"));

        String goalType = profile.optString("goalType", "lose");
        double kcal = tdee;
        if ("lose".equals(goalType)) {
            kcal = tdee - deficitFor(profile.optDouble("rate", 0.5));
        } else if ("gain".equals(goalType)) {
            kcal = tdee + 300;
        }

        double floor = male ? 1500 : 1200;
        boolean floored = kcal < floor;
        if (floored) {
            kcal = floor;
        }
        long kcalRounded = Math.max(1000, Math.round(kcal / 5) * 5);

        double protein = Math.round(1.8 * weight);
        double fats = Math.round(kcalRounded * 0.25 / 9);
        double carbs = Math.round(Math.max(50,
                (kcalRounded - protein * 4 - fats * 9) / 4));
        double fiber = Math.round(14 * kcalRounded / 1000);
        double sugar = Math.round(kcalRounded * 0.10 / 4);

        JSONObject goals = new JSONObject();
        try {
            goals.put("kcal", kcalRounded);
            goals.put("age", age);
            goals.put("protein", protein);
            goals.put("carbs", carbs);
            goals.put("fats", fats);
            goals.put("fiber", fiber);
            goals.put("sugar", sugar);
            goals.put("sodium", 2300);
            goals.put("floored", floored);
            goals.put("computedAt", System.currentTimeMillis());
        } catch (Exception ignored) {
        }
        return goals;
    }

    private static double deficitFor(double rate) {
        if (rate <= 0.3) {
            return 250;
        }
        if (rate <= 0.6) {
            return 500;
        }
        return 750;
    }

    public static double activityFactor(String activity) {
        if ("light".equals(activity)) {
            return 1.375;
        }
        if ("moderate".equals(activity)) {
            return 1.55;
        }
        if ("active".equals(activity)) {
            return 1.725;
        }
        return 1.2;
    }
}
