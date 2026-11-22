package com.jhon1.calfree;

import com.jhon1.calfree.data.Accounts;
import com.jhon1.calfree.data.Goals;


import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Historial de peso al estilo Cal AI: peso actual, registros y botón para sumar uno nuevo. */
public class WeightHistoryActivity extends Activity {

    private String userId;
    private TextView weightLast;
    private TextView weightDelta;
    private LinearLayout weightList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = Accounts.currentId(this);
        if (userId.isEmpty()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_weight);

        FrameLayout root = findViewById(R.id.weightRoot);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars =
                    insets.getInsets(android.view.WindowInsets.Type.systemBars());
            v.setPadding(0, bars.top, 0, bars.bottom);
            return insets;
        });
        root.requestApplyInsets();

        weightLast = findViewById(R.id.weightLast);
        weightDelta = findViewById(R.id.weightDelta);
        weightList = findViewById(R.id.weightList);

        findViewById(R.id.weightBack).setOnClickListener(v -> finish());
        findViewById(R.id.weightAdd).setOnClickListener(v -> showAddDialog());

        render();
    }

    private void render() {
        JSONObject profile = Goals.loadProfile(this, userId);
        JSONArray history = Goals.weightHistory(this, userId);
        double current = profile == null ? 0 : profile.optDouble("weight", 0);

        weightLast.setText(fmt(current));

        double first = history.length() > 0 && history.optJSONObject(0) != null
                ? history.optJSONObject(0).optDouble("kg", current) : current;
        double delta = current - first;
        if (history.length() <= 1 && Math.abs(delta) < 0.05) {
            weightDelta.setText("Sin cambios desde el primer registro");
            weightDelta.setTextColor(color(R.color.textMuted));
        } else if (delta > 0.05) {
            weightDelta.setText("+" + fmt(delta) + " kg desde el inicio");
            weightDelta.setTextColor(color(R.color.warn));
        } else if (delta < -0.05) {
            weightDelta.setText(fmt(delta) + " kg desde el inicio");
            weightDelta.setTextColor(color(R.color.good));
        } else {
            weightDelta.setText("Mantuviste el peso");
            weightDelta.setTextColor(color(R.color.textMuted));
        }

        weightList.removeAllViews();
        if (history.length() == 0) {
            TextView empty = new TextView(this);
            empty.setText("Todavía no registraste tu peso. Sumá el primero y tus metas se ajustan solas.");
            empty.setTextSize(13f);
            empty.setTextColor(color(R.color.textMuted));
            empty.setPadding(dp(18), dp(18), dp(18), dp(18));
            weightList.addView(empty);
            return;
        }

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

        for (int i = history.length() - 1; i >= 0; i--) {
            JSONObject entry = history.optJSONObject(i);
            if (entry == null) {
                continue;
            }
            weightList.addView(buildRow(entry, i == history.length() - 1, i == 0,
                    dateFormat, timeFormat));
        }
    }

    private View buildRow(JSONObject entry, boolean latest, boolean firstEntry,
                          SimpleDateFormat dateFormat, SimpleDateFormat timeFormat) {
        long stamp = entry.optLong("t", 0);
        double kg = entry.optDouble("kg", 0);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(15), dp(16), dp(15));

        View marker = new View(this);
        LinearLayout.LayoutParams markerParams = new LinearLayout.LayoutParams(dp(8), dp(8));
        markerParams.setMarginEnd(dp(14));
        marker.setLayoutParams(markerParams);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(color(latest ? R.color.good : R.color.track));
        marker.setBackground(shape);
        row.addView(marker);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textsParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        texts.setLayoutParams(textsParams);

        TextView date = new TextView(this);
        date.setText(stamp == 0 ? "—" : dateFormat.format(new Date(stamp)));
        date.setTextSize(14f);
        date.setTextColor(color(R.color.textPrimary));
        texts.addView(date);

        TextView hint = new TextView(this);
        String when = stamp == 0 ? "" : timeFormat.format(new Date(stamp));
        if (firstEntry) {
            when = when.isEmpty() ? "Punto de partida" : "Punto de partida · " + when;
        } else if (latest) {
            when = when.isEmpty() ? "Último registro" : "Último registro · " + when;
        }
        hint.setText(when);
        hint.setTextSize(11f);
        hint.setTextColor(color(R.color.textDim));
        texts.addView(hint);

        row.addView(texts);

        TextView value = new TextView(this);
        value.setText(fmt(kg) + " kg");
        value.setTextSize(16f);
        value.setTextColor(color(R.color.textPrimary));
        value.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(value);

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.addView(row);

        if (!firstEntry) {
            View divider = new View(this);
            LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1);
            divider.setLayoutParams(dividerParams);
            divider.setBackgroundColor(0xFF221C2C);
            wrapper.addView(divider);
        }

        return wrapper;
    }

    private void showAddDialog() {
        JSONObject profile = Goals.loadProfile(this, userId);
        if (profile == null) {
            toast("Completá tus datos primero");
            return;
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(24), dp(14), dp(24), dp(4));

        TextView message = new TextView(this);
        message.setText("Con el peso nuevo recalculamos tus calorías y macros.");
        message.setTextSize(14f);
        message.setTextColor(color(R.color.textMuted));
        container.addView(message);

        EditText input = new EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setTextSize(18f);
        input.setTextColor(color(R.color.textPrimary));
        input.setHintTextColor(color(R.color.textDim));
        input.setHint("Peso en kg");
        input.setTypeface(Typeface.DEFAULT_BOLD);
        input.setText(fmt(profile.optDouble("weight", 0)));
        input.setSelectAllOnFocus(true);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        inputParams.topMargin = dp(14);
        input.setLayoutParams(inputParams);
        container.addView(input);

        new AlertDialog.Builder(this)
                .setTitle("Registrar peso")
                .setView(container)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String raw = input.getText().toString().trim().replace(",", ".");
                    double weight;
                    try {
                        weight = Double.parseDouble(raw);
                    } catch (Exception e) {
                        toast("Peso inválido");
                        return;
                    }
                    if (weight < 35 || weight > 300) {
                        toast("El peso parece fuera de rango");
                        return;
                    }
                    JSONObject goals = Goals.updateWeight(this, userId, weight);
                    render();
                    if (goals != null) {
                        toast("Metas recalculadas: " + (int) goals.optDouble("kcal", 0) + " kcal");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private int color(int id) {
        return getResources().getColor(id, getTheme());
    }

    private String fmt(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.getDefault(), "%.1f", value);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
