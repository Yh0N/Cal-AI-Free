package com.jhon1.calfree;

import com.jhon1.calfree.data.Accounts;
import com.jhon1.calfree.data.Goals;


import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

/**
 * Registro de datos del usuario: sexo, edad, altura, peso, actividad y objetivo.
 * Calcula la meta diaria con Mifflin-St Jeor y la guarda para la cuenta activa.
 */
public class OnboardingActivity extends Activity {

    private static final int STROKE_ON = 0xFFF4F2F7;

    private String sex = "";
    private String activity = "";
    private String goalType = "";
    private double rate = 0.5;
    private boolean editMode = false;
    private Typeface inter;

    private EditText ageInput;
    private EditText heightInput;
    private EditText weightInput;

    private View sexMale;
    private View sexFemale;
    private TextView rhythmLabel;
    private LinearLayout rhythmRow;
    private View rhythmLow;
    private View rhythmMid;
    private View rhythmHigh;
    private TextView resultKcal;
    private TextView resultMacros;
    private TextView resultNote;
    private LinearLayout activityCards;
    private LinearLayout goalCards;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        editMode = "edit".equals(getIntent().getStringExtra("mode"));

        setContentView(buildUi());
        prefill();
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setBackgroundResource(R.drawable.bg_app);
        root.setOrientation(LinearLayout.VERTICAL);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT);
        scroll.setLayoutParams(scrollParams);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(24);
        body.setPadding(pad, dp(40), pad, dp(40));
        scroll.addView(body);
        root.addView(scroll);

        TextView title = label("Creá tu plan", 27, R.color.textPrimary, Typeface.BOLD, -0.03f);
        body.addView(title);

        TextView subtitle = label("Para calcular cuántas calorías te conviene comer cada día.",
                14, R.color.textMuted, Typeface.NORMAL, 0);
        subtitle.setPadding(0, dp(6), 0, 0);
        subtitle.setLineSpacing(dp(2), 1f);
        body.addView(subtitle);

        body.addView(sectionLabel("SEXO"));
        LinearLayout sexRow = new LinearLayout(this);
        sexRow.setOrientation(LinearLayout.HORIZONTAL);
        sexMale = optionCard(sexRow, "Hombre", null, 1f);
        sexFemale = optionCard(sexRow, "Mujer", null, 1f);
        sexMale.setOnClickListener(v -> pickSex("male"));
        sexFemale.setOnClickListener(v -> pickSex("female"));
        body.addView(sexRow);

        body.addView(sectionLabel("TUS DATOS"));
        LinearLayout dataRow = new LinearLayout(this);
        dataRow.setOrientation(LinearLayout.HORIZONTAL);
        ageInput = field(dataRow, "Edad", "años");
        heightInput = field(dataRow, "Altura", "cm");
        weightInput = field(dataRow, "Peso", "kg");
        body.addView(dataRow);

        body.addView(sectionLabel("ACTIVIDAD FÍSICA"));
        activityCards = new LinearLayout(this);
        activityCards.setOrientation(LinearLayout.VERTICAL);
        body.addView(activityCards);
        addActivity("Sedentario", "Trabajo de escritorio, poco movimiento", "sedentary");
        addActivity("Ligeramente activo", "Caminatas o ejercicio 1 a 3 días por semana", "light");
        addActivity("Moderado", "Ejercicio 3 a 5 días por semana", "moderate");
        addActivity("Muy activo", "Ejercicio casi todos los días o trabajo físico", "active");

        body.addView(sectionLabel("OBJETIVO"));
        goalCards = new LinearLayout(this);
        goalCards.setOrientation(LinearLayout.VERTICAL);
        body.addView(goalCards);
        addGoal("Bajar peso", "Déficit calórico para perder grasa", "lose");
        addGoal("Mantener peso", "Comer lo mismo que gastás", "keep");
        addGoal("Subir peso", "Superávit para ganar músculo", "gain");

        rhythmLabel = sectionLabel("RITMO DE PÉRDIDA");
        body.addView(rhythmLabel);
        rhythmRow = new LinearLayout(this);
        rhythmRow.setOrientation(LinearLayout.HORIZONTAL);
        rhythmLow = chip(rhythmRow, "0,25 kg/sem", v -> pickRate(0.25));
        rhythmMid = chip(rhythmRow, "0,5 kg/sem", v -> pickRate(0.5));
        rhythmHigh = chip(rhythmRow, "0,75 kg/sem", v -> pickRate(0.75));
        body.addView(rhythmRow);

        body.addView(sectionLabel("TU META DIARIA"));
        LinearLayout resultCard = cardContainer(R.drawable.card_soft, dp(18));
        resultKcal = label("— kcal", 30, R.color.textPrimary, Typeface.BOLD, -0.03f);
        resultKcal.setGravity(Gravity.CENTER);
        resultCard.addView(resultKcal);
        resultMacros = label("Proteína — · Carbos — · Grasas —", 13,
                R.color.textMuted, Typeface.NORMAL, 0);
        resultMacros.setGravity(Gravity.CENTER);
        resultMacros.setPadding(0, dp(6), 0, 0);
        resultCard.addView(resultMacros);
        resultNote = label("", 12, R.color.textDim, Typeface.NORMAL, 0);
        resultNote.setGravity(Gravity.CENTER);
        resultNote.setPadding(0, dp(8), 0, 0);
        resultNote.setVisibility(View.GONE);
        resultCard.addView(resultNote);
        body.addView(resultCard);

        TextView start = new TextView(this);
        start.setText("Empezar");
        start.setTextSize(15f);
        start.setTypeface(Typeface.DEFAULT_BOLD);
        start.setTextColor(0xFF121016);
        start.setGravity(Gravity.CENTER);
        start.setBackgroundResource(R.drawable.bg_primary);
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        startParams.topMargin = dp(22);
        start.setLayoutParams(startParams);
        start.setOnClickListener(v -> confirm());
        body.addView(start);

        if (editMode) {
            title.setText("Editá tu plan");
            subtitle.setText("Cambiá tus datos y las metas se recalculan al momento.");
            start.setText("Guardar cambios");
        }

        TextView footer = label("Tu plan queda guardado en tu cuenta. "
                + "Si cambia tu peso, las metas se ajustan.", 11,
                R.color.textDim, Typeface.NORMAL, 0);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(14), 0, 0);
        body.addView(footer);

        return root;
    }

    private void prefill() {
        JSONObject profile = Goals.loadProfile(this, Accounts.currentId(this));
        if (profile == null) {
            pickRate(0.5);
            refreshSelections();
            return;
        }
        sex = profile.optString("sex", "");
        activity = profile.optString("activity", "");
        goalType = profile.optString("goalType", "");
        rate = profile.optDouble("rate", 0.5);
        ageInput.setText(String.valueOf(profile.optInt("age", 0)));
        heightInput.setText(fmtNum(profile.optDouble("height", 0)));
        weightInput.setText(fmtNum(profile.optDouble("weight", 0)));
        if (!editMode) {
            // Registro completado hace poco: igual mostramos todo.
        }
        refreshSelections();
        updateResult();
    }

    // ------------------------------------------------------------- selección

    private void pickSex(String value) {
        sex = value;
        refreshSelections();
        updateResult();
    }

    private void pickActivity(String value) {
        activity = value;
        refreshSelections();
        updateResult();
    }

    private void pickGoal(String value) {
        goalType = value;
        refreshSelections();
        updateResult();
    }

    private void pickRate(double value) {
        rate = value;
        refreshSelections();
        updateResult();
    }

    private void refreshSelections() {
        mark(sexMale, "male".equals(sex));
        mark(sexFemale, "female".equals(sex));

        for (int i = 0; i < activityCards.getChildCount(); i++) {
            View card = activityCards.getChildAt(i);
            String value = (String) card.getTag();
            mark(card, value.equals(activity));
        }
        for (int i = 0; i < goalCards.getChildCount(); i++) {
            View card = goalCards.getChildAt(i);
            String value = (String) card.getTag();
            mark(card, value.equals(goalType));
        }

        boolean showRhythm = "lose".equals(goalType);
        rhythmLabel.setVisibility(showRhythm ? View.VISIBLE : View.GONE);
        rhythmRow.setVisibility(showRhythm ? View.VISIBLE : View.GONE);
        if (showRhythm) {
            markChip(rhythmLow, Math.abs(rate - 0.25) < 0.01);
            markChip(rhythmMid, Math.abs(rate - 0.5) < 0.01);
            markChip(rhythmHigh, Math.abs(rate - 0.75) < 0.01);
        }
    }

    /** Pinta el card según esté elegido o no. */
    private void mark(View card, boolean selected) {
        TextView title = (TextView) ((LinearLayout) card).getChildAt(0);
        TextView desc = ((LinearLayout) card).getChildCount() > 1
                ? (TextView) ((LinearLayout) card).getChildAt(1) : null;
        title.setTextColor(color(selected ? R.color.textPrimary : R.color.textMuted));
        if (desc != null) {
            desc.setTextColor(color(selected ? R.color.textMuted : R.color.textDim));
        }
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(selected ? 0xFF241D30 : 0xFF141118);
        bg.setStroke(dp(1), selected ? STROKE_ON : 0xFF252030);
        card.setBackground(bg);
    }

    private void markChip(View chip, boolean selected) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(20));
        bg.setColor(selected ? 0xFFF4F2F7 : 0xFF1B1722);
        chip.setBackground(bg);
        TextView text = (TextView) ((LinearLayout) chip).getChildAt(0);
        text.setTextColor(selected ? 0xFF121016 : color(R.color.textMuted));
    }

    // ---------------------------------------------------------------- cálculo

    private void updateResult() {
        JSONObject profile = currentProfile(true);
        if (profile == null) {
            resultKcal.setText("— kcal");
            resultMacros.setText("Proteína — · Carbos — · Grasas —");
            resultNote.setVisibility(View.GONE);
            return;
        }
        JSONObject goals = Goals.compute(profile);
        long kcal = goals.optLong("kcal", 0);
        resultKcal.setText(kcal + " kcal");
        resultMacros.setText("Proteína " + goals.optLong("protein", 0)
                + " g · Carbos " + goals.optLong("carbs", 0)
                + " g · Grasas " + goals.optLong("fats", 0) + " g");
        if (goals.optBoolean("floored", false)) {
            boolean male = "male".equals(profile.optString("sex"));
            resultNote.setText("Nota: es el piso de seguridad ("
                    + (male ? "1500" : "1200") + " kcal). Bajar más no es saludable.");
            resultNote.setVisibility(View.VISIBLE);
        } else {
            resultNote.setVisibility(View.GONE);
        }
    }

    private JSONObject currentProfile(boolean silent) {
        if (sex.isEmpty()) {
            if (!silent) {
                toast("Elegí tu sexo");
            }
            return null;
        }
        if (activity.isEmpty()) {
            if (!silent) {
                toast("Elegí tu nivel de actividad");
            }
            return null;
        }
        if (goalType.isEmpty()) {
            if (!silent) {
                toast("Elegí tu objetivo");
            }
            return null;
        }
        Integer age = readInt(ageInput, 14, 90, "edad");
        if (age == null) {
            return null;
        }
        Double height = readDouble(heightInput, 120, 230, "altura");
        if (height == null) {
            return null;
        }
        Double weight = readDouble(weightInput, 35, 300, "peso");
        if (weight == null) {
            return null;
        }
        JSONObject profile = new JSONObject();
        try {
            profile.put("sex", sex);
            profile.put("age", age.intValue());
            profile.put("height", height.doubleValue());
            profile.put("weight", weight.doubleValue());
            profile.put("activity", activity);
            profile.put("goalType", goalType);
            profile.put("rate", "lose".equals(goalType) ? rate : 0);
            profile.put("createdAt", System.currentTimeMillis());
        } catch (Exception e) {
            return null;
        }
        return profile;
    }

    private void confirm() {
        JSONObject profile = currentProfile(false);
        if (profile == null) {
            return;
        }
        Goals.save(this, Accounts.currentId(this), profile);
        Goals.markCheckIn(this, Accounts.currentId(this));
        if (editMode) {
            setResult(RESULT_OK);
            finish();
            return;
        }
        Intent_goHome();
    }

    private void Intent_goHome() {
        android.content.Intent intent = new android.content.Intent(this, MainActivity.class);
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // ---------------------------------------------------------------- widgets

    private TextView sectionLabel(String text) {
        TextView view = label(text, 10, R.color.textDim, Typeface.BOLD, 0.08f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(26);
        params.bottomMargin = dp(10);
        view.setLayoutParams(params);
        return view;
    }

    private TextView label(String text, float size, int colorRes, int style, float spacing) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color(colorRes));
        if (inter == null) {
            inter = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.inter);
        }
        view.setTypeface(inter, style);
        view.setLetterSpacing(spacing);
        return view;
    }

    private View optionCard(LinearLayout row, String title, String desc, float weight) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(14), dp(16), dp(14), dp(16));
        LinearLayout.LayoutParams params;
        if (weight > 0) {
            params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
            if (row.getChildCount() > 0) {
                params.leftMargin = dp(8);
            }
        } else {
            params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = dp(8);
        }
        card.setLayoutParams(params);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(15f);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(color(R.color.textMuted));
        titleView.setGravity(Gravity.CENTER);
        card.addView(titleView);

        if (desc != null) {
            TextView descView = new TextView(this);
            descView.setText(desc);
            descView.setTextSize(11f);
            descView.setTextColor(color(R.color.textDim));
            descView.setGravity(Gravity.CENTER);
            descView.setPadding(0, dp(4), 0, 0);
            card.addView(descView);
        }
        row.addView(card);
        return card;
    }

    private void addActivity(String title, String desc, String value) {
        View card = optionCard(activityCards, title, desc, 0);
        card.setTag(value);
        card.setOnClickListener(v -> pickActivity(value));
    }

    private void addGoal(String title, String desc, String value) {
        View card = optionCard(goalCards, title, desc, 0);
        card.setTag(value);
        card.setOnClickListener(v -> pickGoal(value));
    }

    private View chip(LinearLayout row, String text, View.OnClickListener listener) {
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.VERTICAL);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(4), dp(12), dp(4), dp(12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (row.getChildCount() > 0) {
            params.leftMargin = dp(8);
        }
        chip.setLayoutParams(params);

        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(12f);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setGravity(Gravity.CENTER);
        label.setTextColor(color(R.color.textMuted));
        chip.addView(label);

        chip.setOnClickListener(listener);
        row.addView(chip);
        return chip;
    }

    private EditText field(LinearLayout row, String label, String unit) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (row.getChildCount() > 0) {
            params.leftMargin = dp(8);
        }
        column.setLayoutParams(params);

        TextView header = new TextView(this);
        header.setText(label + " (" + unit + ")");
        header.setTextSize(11f);
        header.setTextColor(color(R.color.textDim));
        column.addView(header);

        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setTextSize(16f);
        input.setTextColor(color(R.color.textPrimary));
        input.setHintTextColor(color(R.color.textDim));
        input.setHint("0");
        input.setBackground(null);
        input.setPadding(0, dp(6), 0, dp(6));
        input.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        input.setLayoutParams(inputParams);
        column.addView(input);

        View underline = new View(this);
        underline.setBackgroundColor(color(R.color.track));
        underline.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
        column.addView(underline);

        row.addView(column);
        return input;
    }

    private LinearLayout cardContainer(int bgRes, int padding) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(bgRes);
        card.setPadding(dp(padding), dp(padding), dp(padding), dp(padding));
        return card;
    }

    // ---------------------------------------------------------------- utils

    private Integer readInt(EditText input, int min, int max, String name) {
        Double value = readDouble(input, min, max, name);
        return value == null ? null : (int) Math.round(value);
    }

    private Double readDouble(EditText input, double min, double max, String name) {
        String raw = input.getText().toString().trim().replace(",", ".");
        if (raw.isEmpty()) {
            toast("Falta tu " + name);
            return null;
        }
        double value;
        try {
            value = Double.parseDouble(raw);
        } catch (Exception e) {
            toast("Revisá tu " + name);
            return null;
        }
        if (value < min || value > max) {
            toast("Tu " + name + " parece fuera de rango");
            return null;
        }
        return value;
    }

    private String fmtNum(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    private int color(int resId) {
        return getResources().getColor(resId, getTheme());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
