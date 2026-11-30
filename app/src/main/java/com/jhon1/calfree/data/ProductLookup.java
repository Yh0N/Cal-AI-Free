package com.jhon1.calfree.data;

import android.util.Log;

import com.jhon1.calfree.model.Product;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Busca un producto por código de barras en Open Food Facts (gratis, sin clave).
 * Devuelve null si no está o si el producto no trae datos de nutrición.
 */
public final class ProductLookup {

    private static final String TAG = "CalFreeBarcode";

    private ProductLookup() {
    }

    public static Product find(String code) {
        HttpURLConnection connection = null;
        try {
            String fields = "product_name,product_name_es,generic_name,brands,nutriments,"
                    + "serving_quantity";
            String url = "https://world.openfoodfacts.org/api/v2/product/"
                    + URLEncoder.encode(code, "UTF-8") + ".json?fields=" + fields;
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            connection.setRequestProperty("User-Agent", "CalFree/1.0 (Android)");

            if (connection.getResponseCode() != 200) {
                Log.i(TAG, "producto " + code + " status=" + connection.getResponseCode());
                return null;
            }

            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            JSONObject root = new JSONObject(body.toString());
            if (root.optInt("status", 0) != 1) {
                Log.i(TAG, "producto " + code + " no encontrado");
                return null;
            }
            JSONObject item = root.optJSONObject("product");
            JSONObject nutriments = item == null ? null : item.optJSONObject("nutriments");
            if (nutriments == null) {
                Log.i(TAG, "producto " + code + " sin nutrición");
                return null;
            }

            Product product = new Product();
            product.code = code;
            product.name = firstNonEmpty(item.optString("product_name_es"),
                    item.optString("product_name"), item.optString("generic_name"));
            if (product.name.isEmpty()) {
                Log.i(TAG, "producto " + code + " sin nombre");
                return null;
            }
            product.brand = item.optString("brands", "");
            product.kcal100 = kcalPer100(nutriments);
            product.protein100 = number(nutriments, "proteins_100g");
            product.carbs100 = number(nutriments, "carbohydrates_100g");
            product.fats100 = number(nutriments, "fat_100g");
            product.fiber100 = number(nutriments, "fiber_100g");
            product.sugar100 = number(nutriments, "sugars_100g");
            product.sodium100 = sodiumPer100(nutriments);
            product.serving = parseServing(item.optString("serving_quantity"));

            boolean empty = product.kcal100 <= 0 && product.protein100 <= 0
                    && product.carbs100 <= 0 && product.fats100 <= 0;
            if (empty) {
                Log.i(TAG, "producto " + code + " con nutrición vacía");
                return null;
            }
            Log.i(TAG, "producto " + code + " ok: " + product.name
                    + " " + product.kcal100 + " kcal/100g");
            return product;
        } catch (Exception e) {
            Log.w(TAG, "no pude buscar " + code, e);
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static double kcalPer100(JSONObject nutriments) {
        double kcal = number(nutriments, "energy-kcal_100g");
        if (kcal > 0) {
            return kcal;
        }
        // Algunos productos solo informan energía en kJ.
        double kj = number(nutriments, "energy_100g");
        return kj > 0 ? kj / 4.184 : 0;
    }

    private static double sodiumPer100(JSONObject nutriments) {
        double sodium = number(nutriments, "sodium_100g");
        if (sodium > 0) {
            return sodium * 1000; // gramos a miligramos
        }
        double salt = number(nutriments, "salt_100g");
        return salt > 0 ? salt / 2.5 * 1000 : 0;
    }

    private static double number(JSONObject object, String key) {
        double value = object.optDouble(key, 0);
        return Double.isFinite(value) && value > 0 ? value : 0;
    }

    private static String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "";
    }

    private static double parseServing(String raw) {
        if (raw == null) {
            return 0;
        }
        StringBuilder digits = new StringBuilder();
        boolean dot = false;
        for (char c : raw.toCharArray()) {
            if (Character.isDigit(c)) {
                digits.append(c);
            } else if ((c == '.' || c == ',') && !dot && digits.length() > 0) {
                digits.append('.');
                dot = true;
            } else if (digits.length() > 0) {
                break;
            }
        }
        try {
            double value = Double.parseDouble(digits.toString());
            return value > 0 && value <= 5000 ? value : 0;
        } catch (Exception e) {
            return 0;
        }
    }
}
