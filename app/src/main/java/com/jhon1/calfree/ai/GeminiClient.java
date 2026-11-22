package com.jhon1.calfree.ai;

import com.jhon1.calfree.model.Food;
import com.jhon1.calfree.model.Ingredient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Cliente de Gemini para estimar comidas.
 *
 * <p>Responsabilidades: prompt, esquema JSON, llamada HTTP con fallback de modelos y
 * parseo de la respuesta a {@link Food}. No conoce Android ni la UI.
 */
public final class GeminiClient {

    private static final String[] FALLBACK_MODELS = {
            "gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-flash-lite-latest"
    };

    private static final String PHOTO_PROMPT =
            "Eres experto en nutrición. Las fotos (una a tres) muestran la misma comida desde "
            + "distintos ángulos. Identificá todos los alimentos que aparecen, incluso los que se "
            + "ven solo en alguna foto, y no los cuentes dos veces. "
            + "En \"ingredients\" enumerá cada alimento con una descripción concreta del método de "
            + "cocción (por ejemplo: \"papas fritas en aceite\", \"carne asada\", \"arroz blanco\"), "
            + "sus gramos y sus calorías. Usá un nombre por alimento; no agrupes todo en uno. "
            + "Estimá la porción total en gramos de forma realista y calculá calorías y macros. "
            + "Explicá los supuestos que usaste (referencia de porción, aceite oculto, etc). "
            + "Indicá la confianza: baja, media o alta. "
            + "Escribí en español rioplatense el nombre, los ingredientes y los supuestos. "
            + "Todos los valores numéricos deben ser enteros, sin decimales. "
            + "Mantené las claves del JSON en inglés. Respondé solo con JSON.";

    private static final String TEXT_PROMPT =
            "Eres experto en nutrición. Calculá calorías y macros de esta comida "
            + "a partir de esta lista de alimentos. Estimá porciones realistas cuando "
            + "falte el peso. Detallá los ingredientes con gramos y calorías. "
            + "Explicá los supuestos. Indicá la confianza: baja, media o alta. "
            + "Escribí en español rioplatense el nombre, los ingredientes y los supuestos. "
            + "Todos los valores numéricos deben ser enteros. "
            + "Mantené las claves del JSON en inglés. Respondé solo con JSON.\n\nAlimentos:";

    private final String apiKey;
    private final String preferredModel;
    private String usedModel = "";

    public GeminiClient(String apiKey, String preferredModel) {
        this.apiKey = apiKey;
        this.preferredModel = preferredModel;
    }

    /** Modelo que respondió la última llamada (útil para logs). */
    public String usedModel() {
        return usedModel;
    }

    /** Analiza de 1 a 3 fotos de la misma comida (imágenes en base64). */
    public Food analyzePhotos(List<String> images) throws Exception {
        return parse(call(PHOTO_PROMPT, images));
    }

    /** Recalcula a partir de una lista de alimentos ya editada por el usuario. */
    public Food analyzeFoods(List<String> foods) throws Exception {
        StringBuilder prompt = new StringBuilder(TEXT_PROMPT);
        for (String food : foods) {
            prompt.append("\n- ").append(food);
        }
        return parse(call(prompt.toString(), new ArrayList<>()));
    }

    private String call(String prompt, List<String> images) throws Exception {
        JSONArray parts = new JSONArray().put(new JSONObject().put("text", prompt));
        for (String base64 : images) {
            parts.put(new JSONObject().put("inline_data",
                    new JSONObject().put("mime_type", "image/jpeg").put("data", base64)));
        }

        JSONObject generationConfig = new JSONObject()
                .put("responseMimeType", "application/json")
                .put("temperature", 0.2)
                .put("maxOutputTokens", 4096)
                .put("responseSchema", buildSchema());

        JSONObject request = new JSONObject()
                .put("contents", new JSONArray().put(new JSONObject().put("parts", parts)))
                .put("generationConfig", generationConfig);

        byte[] payload = request.toString().getBytes(StandardCharsets.UTF_8);
        String lastError = null;

        for (String candidate : modelChain()) {
            String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + candidate + ":generateContent";

            HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(30000);
            connection.setReadTimeout(120000);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("x-goog-api-key", apiKey);

            try (OutputStream out = connection.getOutputStream()) {
                out.write(payload);
            }

            int code = connection.getResponseCode();
            InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            String body = readAll(stream);
            connection.disconnect();

            if (code == 200) {
                usedModel = candidate;
                return body;
            }

            lastError = "HTTP " + code + ": " + shorten(body);
            if (code != 404 && code != 503) {
                break;
            }
        }

        throw new IOException(lastError == null ? "sin respuesta del modelo" : lastError);
    }

    private List<String> modelChain() {
        List<String> chain = new ArrayList<>();
        if (preferredModel != null && !preferredModel.trim().isEmpty()) {
            chain.add(preferredModel.trim());
        }
        for (String fallback : FALLBACK_MODELS) {
            if (!chain.contains(fallback)) {
                chain.add(fallback);
            }
        }
        return chain;
    }

    private JSONObject buildSchema() throws Exception {
        JSONObject ingredient = new JSONObject()
                .put("type", "object")
                .put("properties", new JSONObject()
                        .put("name", new JSONObject().put("type", "string"))
                        .put("grams", new JSONObject().put("type", "integer"))
                        .put("calories", new JSONObject().put("type", "integer")))
                .put("required", new JSONArray().put("name"));

        JSONObject properties = new JSONObject()
                .put("name", new JSONObject().put("type", "string"))
                .put("portion_grams", new JSONObject().put("type", "integer"))
                .put("calories", new JSONObject().put("type", "integer"))
                .put("protein", new JSONObject().put("type", "integer"))
                .put("carbs", new JSONObject().put("type", "integer"))
                .put("fats", new JSONObject().put("type", "integer"))
                .put("fiber", new JSONObject().put("type", "integer"))
                .put("sugar", new JSONObject().put("type", "integer"))
                .put("sodium", new JSONObject().put("type", "integer"))
                .put("ingredients", new JSONObject()
                        .put("type", "array")
                        .put("items", ingredient))
                .put("assumptions", new JSONObject()
                        .put("type", "array")
                        .put("items", new JSONObject().put("type", "string")))
                .put("confidence", new JSONObject().put("type", "string"));

        return new JSONObject()
                .put("type", "object")
                .put("properties", properties)
                .put("required", new JSONArray()
                        .put("name").put("portion_grams").put("calories")
                        .put("protein").put("carbs").put("fats")
                        .put("fiber").put("sugar").put("sodium")
                        .put("ingredients").put("assumptions").put("confidence"));
    }

    private Food parse(String responseBody) throws Exception {
        JSONObject root = new JSONObject(responseBody);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new IOException("respuesta vacía del modelo");
        }
        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
        JSONArray parts = content == null ? null : content.optJSONArray("parts");
        if (parts == null || parts.length() == 0) {
            throw new IOException("respuesta sin contenido");
        }
        String text = parts.getJSONObject(0).optString("text", "").trim();
        if (text.startsWith("```")) {
            int first = text.indexOf('\n');
            int last = text.lastIndexOf("```");
            if (first > 0 && last > first) {
                text = text.substring(first + 1, last).trim();
            }
        }

        JSONObject json = new JSONObject(sanitizeNumbers(text));
        Food food = new Food();
        food.name = json.optString("name", "Comida");
        food.portion = json.optDouble("portion_grams", 0);
        food.kcal = json.optDouble("calories", 0);
        food.protein = json.optDouble("protein", 0);
        food.carbs = json.optDouble("carbs", 0);
        food.fats = json.optDouble("fats", 0);
        food.fiber = json.optDouble("fiber", 0);
        food.sugar = json.optDouble("sugar", 0);
        food.sodium = json.optDouble("sodium", 0);
        food.confidence = json.optString("confidence", "");

        JSONArray ingredients = json.optJSONArray("ingredients");
        food.ingredientCount = ingredients == null ? 0 : ingredients.length();
        if (ingredients != null) {
            for (int i = 0; i < ingredients.length(); i++) {
                JSONObject item = ingredients.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                String name = item.optString("name", "").trim();
                if (!name.isEmpty()) {
                    food.ingredients.add(new Ingredient(name,
                            item.optInt("grams", 0), item.optDouble("calories", 0)));
                }
            }
        }

        JSONArray assumptions = json.optJSONArray("assumptions");
        if (assumptions != null) {
            for (int i = 0; i < assumptions.length(); i++) {
                String item = assumptions.optString(i, "");
                if (!item.isEmpty()) {
                    food.assumptions.add(item);
                }
            }
        }
        return food;
    }

    private static String sanitizeNumbers(String text) {
        // El modelo a veces devuelve decimales larguísimos (7.050000...0) que rompen el JSON.
        return text.replaceAll("(\\.\\d{1,3})\\d{6,}", "$1");
    }

    private static String readAll(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = stream.read(chunk)) > 0) {
            buffer.write(chunk, 0, read);
        }
        stream.close();
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String shorten(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > 400 ? trimmed.substring(0, 400) + "..." : trimmed;
    }
}
