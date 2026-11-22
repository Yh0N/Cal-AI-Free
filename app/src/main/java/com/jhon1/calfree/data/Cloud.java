package com.jhon1.calfree.data;

import android.content.Context;
import android.util.Log;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Sincronización con Firestore: users/<uid>/days/<yyyy-MM-dd>.
 * Primero se guarda local; la nube es un espejo tolerante a fallos.
 * Si Firestore no está activado o no hay red, la app funciona igual.
 */
public final class Cloud {

    private static final String TAG = "CalFreeCloud";

    private Cloud() {
    }

    private static FirebaseFirestore db() {
        try {
            return FirebaseFirestore.getInstance();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Sube el día a la nube (idempotente, silencioso si falla). */
    public static void push(Context context, String userId, String date, JSONArray meals) {
        FirebaseFirestore db = db();
        if (db == null || userId == null || userId.isEmpty()) {
            return;
        }
        final long updatedAt = System.currentTimeMillis();
        Map<String, Object> doc = new HashMap<>();
        // Firestore no sabe serializar org.json.*: hay que convertir a tipos planos.
        doc.put("meals", plain(meals));
        doc.put("updatedAt", updatedAt);
        try {
            db.collection("users").document(userId).collection("days").document(date)
                    .set(doc)
                    .addOnSuccessListener(unused -> {
                        // Guardar marca local para que pull no pise con datos viejos.
                        Accounts.prefs(context).edit()
                                .putLong("upd_log_" + userId + "_" + date, updatedAt)
                                .apply();
                    })
                    .addOnFailureListener(e -> Log.w(TAG, "push " + date + ": " + e.getMessage()));
        } catch (Throwable t) {
            // Un payload raro nunca debe cerrar la app: es solo un espejo en la nube.
            Log.w(TAG, "push " + date + ": " + t);
        }
    }

    /** Convierte JSONObject/JSONArray a Map/List con tipos simples. */
    private static Object plain(Object value) {
        if (value instanceof JSONObject) {
            JSONObject json = (JSONObject) value;
            Map<String, Object> map = new HashMap<>();
            java.util.Iterator<String> keys = json.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                map.put(key, plain(json.opt(key)));
            }
            return map;
        }
        if (value instanceof JSONArray) {
            JSONArray json = (JSONArray) value;
            java.util.List<Object> list = new java.util.ArrayList<>();
            for (int i = 0; i < json.length(); i++) {
                list.add(plain(json.opt(i)));
            }
            return list;
        }
        if (value == null || value == JSONObject.NULL) {
            return null;
        }
        return value;
    }

    /** Baja todos los días de la nube y pisa los locales más viejos. */
    public static void pull(Context context, String userId, Runnable onDone) {
        FirebaseFirestore db = db();
        if (db == null || userId == null || userId.isEmpty()) {
            if (onDone != null) {
                onDone.run();
            }
            return;
        }
        db.collection("users").document(userId).collection("days").get()
                .addOnSuccessListener(query -> {
                    android.content.SharedPreferences.Editor editor =
                            Accounts.prefs(context).edit();
                    boolean changed = false;
                    for (QueryDocumentSnapshot snapshot : query) {
                        String date = snapshot.getId();
                        Long updatedAt = snapshot.getLong("updatedAt");
                        Object mealsObj = snapshot.get("meals");
                        if (mealsObj != null) {
                            String json = toJson(mealsObj);
                            if (json != null) {
                                String key = "log_" + userId + "_" + date;
                                long local = Accounts.prefs(context)
                                        .getLong("upd_" + key, 0);
                                if (updatedAt == null || updatedAt >= local) {
                                    editor.putString(key, json);
                                    editor.putLong("upd_" + key,
                                            updatedAt == null ? 0 : updatedAt);
                                    changed = true;
                                }
                            }
                        }
                    }
                    if (changed) {
                        editor.apply();
                    }
                    if (onDone != null) {
                        onDone.run();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "pull: " + e.getMessage());
                    if (onDone != null) {
                        onDone.run();
                    }
                });
    }

    /** Borra en la nube (cuando se reinicia o borra un día local). */
    public static void deleteDay(String userId, String date) {
        FirebaseFirestore db = db();
        if (db == null || userId == null || userId.isEmpty()) {
            return;
        }
        db.collection("users").document(userId).collection("days").document(date)
                .delete()
                .addOnFailureListener(e -> Log.w(TAG, "delete " + date + ": " + e.getMessage()));
    }

    private static String toJson(Object value) {
        try {
            if (value instanceof JSONArray) {
                return value.toString();
            }
            if (value instanceof java.util.List) {
                JSONArray array = new JSONArray();
                for (Object item : (java.util.List<?>) value) {
                    if (item instanceof Map) {
                        array.put(new JSONObject((Map<?, ?>) item));
                    } else {
                        array.put(item);
                    }
                }
                return array.toString();
            }
            return value.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
