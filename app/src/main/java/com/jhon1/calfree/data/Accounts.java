package com.jhon1.calfree.data;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cuentas: cada persona entra con su correo de Google y ve solo sus comidas.
 * No hay servidor: los datos viven en este teléfono.
 */
public final class Accounts {

    public static final String PREFS = "calfree";
    private static final String KEY_ACCOUNTS = "accounts";
    private static final String KEY_SESSION = "session";

    private Accounts() {
    }

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static JSONArray list(Context context) {
        try {
            return new JSONArray(prefs(context).getString(KEY_ACCOUNTS, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static JSONObject find(Context context, String id) {
        JSONArray accounts = list(context);
        for (int i = 0; i < accounts.length(); i++) {
            JSONObject account = accounts.optJSONObject(i);
            if (account != null && id.equals(account.optString("id"))) {
                return account;
            }
        }
        return null;
    }

    public static JSONObject findByEmail(Context context, String email) {
        if (email == null) {
            return null;
        }
        String needle = email.trim().toLowerCase(Locale.ROOT);
        JSONArray accounts = list(context);
        for (int i = 0; i < accounts.length(); i++) {
            JSONObject account = accounts.optJSONObject(i);
            if (account != null
                    && account.optString("email", "").toLowerCase(Locale.ROOT).equals(needle)) {
                return account;
            }
        }
        return null;
    }

    public static String currentId(Context context) {
        return prefs(context).getString(KEY_SESSION, "");
    }

    public static JSONObject current(Context context) {
        String id = currentId(context);
        return id.isEmpty() ? null : find(context, id);
    }

    public static String currentName(Context context) {
        JSONObject account = current(context);
        return account == null ? "" : account.optString("name", "");
    }

    public static void login(Context context, String id) {
        prefs(context).edit().putString(KEY_SESSION, id).apply();
    }

    public static void logout(Context context) {
        prefs(context).edit().remove(KEY_SESSION).apply();
    }

    /** Cuentas de Google disponibles en el teléfono (puede devolver vacío). */
    public static List<String> googleAccounts(Context context) {
        List<String> emails = new ArrayList<>();
        try {
            AccountManager manager = AccountManager.get(context);
            Account[] accounts = manager.getAccountsByType("com.google");
            for (Account account : accounts) {
                if (account.name != null && !account.name.isEmpty()
                        && !emails.contains(account.name)) {
                    emails.add(account.name);
                }
            }
        } catch (Throwable ignored) {
        }
        return emails;
    }

    public static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        String value = email.trim();
        int at = value.indexOf('@');
        return at > 0 && at < value.length() - 3 && value.indexOf('.', at) > at + 1
                && !value.contains(" ");
    }

    private static String emailId(String email) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(
                    email.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
            StringBuilder id = new StringBuilder("g");
            for (int i = 0; i < 6; i++) {
                id.append(String.format(Locale.US, "%02x", bytes[i]));
            }
            return id.toString();
        } catch (Exception e) {
            return "g" + Math.abs(email.toLowerCase(Locale.ROOT).hashCode());
        }
    }

    /** Crea (o reutiliza) la cuenta de un correo de Google. */
    public static JSONObject loginWithEmail(Context context, String email) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        JSONObject existing = findByEmail(context, normalized);
        if (existing != null) {
            return existing;
        }

        JSONArray accounts = list(context);
        JSONObject account = new JSONObject();
        try {
            account.put("id", emailId(normalized));
            account.put("name", displayName(normalized));
            account.put("email", normalized);
            account.put("type", "google");
            account.put("created", System.currentTimeMillis());
        } catch (Exception ignored) {
            return null;
        }
        accounts.put(account);

        SharedPreferences.Editor editor = prefs(context).edit();
        editor.putString(KEY_ACCOUNTS, accounts.toString());
        editor.apply();

        if (accounts.length() == 1) {
            adoptLegacyLogs(context, account.optString("id"));
        }
        return account;
    }

    /**
     * Crea (o reutiliza) la cuenta a partir del login real de Firebase.
     * Si ya existía una cuenta local con ese correo, sus comidas pasan al UID de Firebase.
     */
    public static JSONObject loginFirebase(Context context, String uid, String email, String name) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        JSONArray accounts = list(context);

        // Buscar la cuenta existente dentro de la misma lista (por correo).
        JSONObject target = null;
        for (int i = 0; i < accounts.length(); i++) {
            JSONObject account = accounts.optJSONObject(i);
            if (account != null
                    && account.optString("email", "").toLowerCase(Locale.ROOT).equals(normalized)) {
                target = account;
                break;
            }
        }

        SharedPreferences.Editor editor = prefs(context).edit();
        try {
            if (target == null) {
                target = new JSONObject();
                target.put("id", uid);
                target.put("name", name == null || name.isEmpty()
                        ? displayName(normalized) : name);
                target.put("email", normalized);
                target.put("type", "google");
                target.put("created", System.currentTimeMillis());
                accounts.put(target);
            } else {
                target.put("email", normalized);
                if (name != null && !name.isEmpty()) {
                    target.put("name", name);
                }
                String oldId = target.optString("id");
                if (!uid.equals(oldId)) {
                    // Renombrar claves de registros: log_<oldId>_<fecha> -> log_<uid>_<fecha>
                    Map<String, String> renames = new java.util.LinkedHashMap<>();
                    String prefix = "log_" + oldId + "_";
                    for (Map.Entry<String, ?> entry : prefs(context).getAll().entrySet()) {
                        String key = entry.getKey();
                        if (key.startsWith(prefix) && entry.getValue() instanceof String) {
                            renames.put("log_" + uid + "_" + key.substring(prefix.length()),
                                    (String) entry.getValue());
                            renames.put("REMOVE:" + key, null);
                        }
                    }
                    for (Map.Entry<String, String> rename : renames.entrySet()) {
                        if (rename.getKey().startsWith("REMOVE:")) {
                            editor.remove(rename.getKey().substring(7));
                        } else {
                            editor.putString(rename.getKey(), rename.getValue());
                        }
                    }
                    target.put("id", uid);
                }
            }
            editor.putString(KEY_ACCOUNTS, accounts.toString());
        } catch (Exception e) {
            return null;
        }
        editor.apply();
        login(context, uid);
        return target;
    }

    /** "juan.perez99@gmail.com" -> "Juan Perez" */
    public static String displayName(String email) {
        if (email == null) {
            return "Cuenta";
        }
        String local = email;
        int at = email.indexOf('@');
        if (at > 0) {
            local = email.substring(0, at);
        }
        local = local.replaceAll("[0-9]+", " ").replaceAll("[._\\-]+", " ").trim();
        if (local.isEmpty()) {
            return "Cuenta";
        }
        StringBuilder name = new StringBuilder();
        for (String part : local.split("\\s+")) {
            if (part.isEmpty()) {
                continue;
            }
            if (name.length() > 0) {
                name.append(' ');
            }
            name.append(part.substring(0, 1).toUpperCase(Locale.ROOT));
            if (part.length() > 1) {
                name.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return name.toString();
    }

    public static void delete(Context context, String id) {
        JSONArray accounts = list(context);
        JSONArray remaining = new JSONArray();
        for (int i = 0; i < accounts.length(); i++) {
            JSONObject account = accounts.optJSONObject(i);
            if (account != null && !id.equals(account.optString("id"))) {
                remaining.put(account);
            }
        }
        SharedPreferences.Editor editor = prefs(context).edit();
        editor.putString(KEY_ACCOUNTS, remaining.toString());

        Map<String, ?> all = prefs(context).getAll();
        String prefix = "log_" + id + "_";
        for (String key : all.keySet()) {
            if (key.startsWith(prefix)) {
                editor.remove(key);
            }
        }
        editor.apply();

        if (id.equals(currentId(context))) {
            logout(context);
        }
    }

    public static String logKey(String userId, Calendar day) {
        return "log_" + userId + "_"
                + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(day.getTime());
    }

    public static String logKey(String userId) {
        return logKey(userId, Calendar.getInstance());
    }

    /**
     * Las primeras versiones guardaban un solo registro diario sin dueño.
     * Al crear la primera cuenta esos datos pasan a ser suyos.
     */
    public static void adoptLegacyLogs(Context context, String userId) {
        SharedPreferences prefs = prefs(context);
        SharedPreferences.Editor editor = prefs.edit();
        boolean changed = false;
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            String key = entry.getKey();
            if (!key.matches("log_\\d{4}-\\d{2}-\\d{2}")) {
                continue;
            }
            Object value = entry.getValue();
            if (value instanceof String) {
                editor.putString("log_" + userId + "_" + key.substring(4), (String) value);
                editor.remove(key);
                changed = true;
            }
        }
        if (changed) {
            editor.apply();
        }
    }

    public static String initial(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            return "?";
        }
        return trimmed.substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
