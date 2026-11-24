package com.jhon1.calfree.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Map;

/**
 * Comidas de un día.
 *
 * <p>Centraliza la clave `log_<uid>_<fecha>`, la lectura/escritura en
 * SharedPreferences y el espejo opcional en Firestore. Las Activities no
 * necesitan conocer el formato de las claves.
 */
public final class DayRepository {

    private final Context context;
    private final SharedPreferences prefs;
    private final String userId;
    private final String prefix;

    public DayRepository(Context context, String userId) {
        this.context = context.getApplicationContext();
        this.prefs = Accounts.prefs(context);
        this.userId = userId;
        this.prefix = "log_" + userId + "_";
    }

    /** Clave de guardado para un día concreto. */
    public String key(Calendar day) {
        return Accounts.logKey(userId, day);
    }

    /** Clave de hoy. */
    public String todayKey() {
        return key(Calendar.getInstance());
    }

    /** Comidas de un día (lista vacía si no hay nada guardado). */
    public JSONArray load(Calendar day) {
        try {
            return new JSONArray(prefs.getString(key(day), "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    /** Comidas de hoy. */
    public JSONArray loadToday() {
        return load(Calendar.getInstance());
    }

    /** Guarda el día de hoy en local y lo espeja en la nube (si está disponible). */
    public void save(JSONArray meals) {
        String key = todayKey();
        prefs.edit().putString(key, meals.toString()).apply();
        if (key.startsWith(prefix)) {
            Cloud.push(context, userId, key.substring(prefix.length()), meals);
        }
    }

    /** ¿Ese día tiene al menos una comida? */
    public boolean hasMeals(Calendar day) {
        return load(day).length() > 0;
    }

    /** Calorías totales de un día. */
    public double kcal(Calendar day) {
        JSONArray dayMeals = load(day);
        double kcal = 0;
        for (int i = 0; i < dayMeals.length(); i++) {
            JSONObject meal = dayMeals.optJSONObject(i);
            if (meal != null) {
                kcal += meal.optDouble("kcal", 0);
            }
        }
        return kcal;
    }

    /** Cantidad de días con al menos una comida registrada. */
    public int countDays() {
        int count = 0;
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            if (!entry.getKey().startsWith(prefix) || !(entry.getValue() instanceof String)) {
                continue;
            }
            try {
                if (new JSONArray((String) entry.getValue()).length() > 0) {
                    count++;
                }
            } catch (Exception ignored) {
            }
        }
        return count;
    }

    /** Cantidad total de comidas registradas en todos los días. */
    public int countMeals() {
        int count = 0;
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            if (!entry.getKey().startsWith(prefix) || !(entry.getValue() instanceof String)) {
                continue;
            }
            try {
                count += new JSONArray((String) entry.getValue()).length();
            } catch (Exception ignored) {
            }
        }
        return count;
    }
}
