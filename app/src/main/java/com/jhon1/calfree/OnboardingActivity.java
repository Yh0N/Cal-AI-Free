package com.jhon1.calfree;

import com.jhon1.calfree.data.Accounts;
import com.jhon1.calfree.data.Goals;


import android.app.Activity;
import android.app.DatePickerDialog;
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

/**
 * Registro de datos del usuario: sexo, fecha de nacimiento, altura, peso,
 * actividad y objetivo. Calcula la meta diaria con Mifflin-St Jeor y la guarda
 * para la cuenta activa.
 */
public class OnboardingActivity extends Activity {

    private static final String TAG_TITLE = "optionTitle";
    private static final String TAG_DESC = "optionDesc";
    private static final String TAG_CHECK = "optionCheck";

    private String sex = "";
    private String activity = "";
    private String goalType = "";
    private double rate = 0.5;
    private String birthDate = "";
    private boolean editMode = false;
    private Typeface inter;

    private TextView birthInput;
    private TextView birthAge;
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
    private View notice;
    private TextView noticeText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        editMode = "edit".equals(getIntent().getStringExtra("mode"));

        setContentView(buildUi());
        prefill();
    }

    private View buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundResource(R.drawable.bg_app);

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
        sexRow.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout sexGroup = cardContainer(R.drawable.card, dp(6));
        sexGroup.addView(sexRow);
        body.addView(sexGroup);

        body.addView(sectionLabel("TUS DATOS"));
        body.addView(birthField());
        LinearLayout dataRow = new LinearLayout(this);
        dataRow.setOrientation(LinearLayout.HORIZONTAL);
        heightInput = field(dataRow, "Altura", "cm");
        weightInput = field(dataRow, "Peso", "kg");
        body.addView(dataRow);

        body.addView(sectionLabel("ACTIVIDAD FÍSICA"));
        activityCards = new LinearLayout(this);
        activityCards.setOrientation(LinearLayout.VERTICAL);
        activityCards.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout activityGroup = cardContainer(R.drawable.card, dp(6));
        activityGroup.addView(activityCards);
        body.addView(activityGroup);
        addActivity("Sedentario", "Trabajo de escritorio, poco movimiento", "sedentary");
        addActivity("Ligeramente activo", "Caminatas o ejercicio 1 a 3 días por semana", "light");
        addActivity("Moderado", "Ejercicio 3 a 5 días por semana", "moderate");
        addActivity("Muy activo", "Ejercicio casi todos los días o trabajo físico", "active");

        body.addView(sectionLabel("OBJETIVO"));
        goalCards = new LinearLayout(this);
        goalCards.setOrientation(LinearLayout.VERTICAL);
        goalCards.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout goalGroup = cardContainer(R.drawable.card, dp(6));
        goalGroup.addView(goalCards);
        body.addView(goalGroup);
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

        root.addView(buildNotice());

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
        birthDate = profile.optString("birthDate", "");
        if (birthDate.isEmpty()) {
            // Perfil viejo: conservamos la edad guardada como fecha aproximada.
            int savedAge = profile.optInt("age", 0);
            if (savedAge > 0) {
                Calendar birth = Calendar.getInstance();
                birth.add(Calendar.YEAR, -savedAge);
                birthDate = isoDate(birth);
            }
        }
        updateBirthLabel();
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
        TextView title = card.findViewWithTag(TAG_TITLE);
        if (title == null) {
            return;
        }
        TextView desc = card.findViewWithTag(TAG_DESC);
        FrameLayout check = card.findViewWithTag(TAG_CHECK);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        if (check == null) {
            bg.setColor(selected ? 0xFFF4F2F7 : 0x00000000);
            title.setTextColor(selected ? 0xFF121016 : color(R.color.textMuted));
        } else {
            bg.setColor(selected ? 0xFF241D30 : 0x00000000);
            title.setTextColor(selected ? color(R.color.textPrimary) : color(R.color.textMuted));
            if (desc != null) {
                desc.setTextColor(selected ? color(R.color.textMuted) : color(R.color.textDim));
            }
            GradientDrawable indicator = new GradientDrawable();
            indicator.setShape(GradientDrawable.OVAL);
            indicator.setColor(selected ? 0xFFF4F2F7 : 0x00000000);
            indicator.setStroke(dp(1), selected ? 0xFFF4F2F7 : 0xFF3A3247);
            check.setBackground(indicator);
            ImageView icon = (ImageView) check.getChildAt(0);
            icon.setAlpha(selected ? 1f : 0f);
        }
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
        if (birthDate.isEmpty()) {
            if (!silent) {
                toast("Falta tu fecha de nacimiento");
            }
            return null;
        }
        int age = ageFromBirthDate(birthDate);
        if (age < 14 || age > 90) {
            if (!silent) {
                toast("Revisá tu fecha de nacimiento");
            }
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
            profile.put("birthDate", birthDate);
            profile.put("age", age);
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
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams params;
        if (weight > 0) {
            params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
            if (row.getChildCount() > 0) {
                params.leftMargin = dp(8);
            }
            card.setMinimumHeight(dp(52));
        } else {
            params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = dp(2);
            card.setMinimumHeight(dp(56));
        }
        card.setLayoutParams(params);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (desc == null) {
            content.setGravity(Gravity.CENTER);
        }

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(15f);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(color(R.color.textMuted));
        titleView.setGravity(desc == null ? Gravity.CENTER : Gravity.START);
        titleView.setTag(TAG_TITLE);
        content.addView(titleView);

        if (desc != null) {
            TextView descView = new TextView(this);
            descView.setText(desc);
            descView.setTextSize(11f);
            descView.setTextColor(color(R.color.textDim));
            descView.setPadding(0, dp(4), 0, 0);
            descView.setLineSpacing(dp(1), 1f);
            descView.setTag(TAG_DESC);
            content.addView(descView);
        }
        card.addView(content);

        if (desc != null) {
            FrameLayout check = new FrameLayout(this);
            LinearLayout.LayoutParams checkParams =
                    new LinearLayout.LayoutParams(dp(22), dp(22));
            checkParams.leftMargin = dp(12);
            check.setLayoutParams(checkParams);
            check.setTag(TAG_CHECK);

            ImageView icon = new ImageView(this);
            icon.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            icon.setImageResource(R.drawable.ic_check);
            icon.setColorFilter(0xFF121016);
            icon.setAlpha(0f);
            check.addView(icon);
            card.addView(check);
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

    /** Fecha de nacimiento: se toca y se elige en el calendario. */
    private View birthField() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        column.setClickable(true);
        column.setFocusable(true);

        TextView header = new TextView(this);
        header.setText("Fecha de nacimiento (día/mes/año)");
        header.setTextSize(11f);
        header.setTextColor(color(R.color.textDim));
        column.addView(header);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        birthInput = new TextView(this);
        birthInput.setText("Elegí tu fecha");
        birthInput.setTextSize(16f);
        birthInput.setTextColor(color(R.color.textDim));
        birthInput.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(birthInput, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        birthAge = new TextView(this);
        birthAge.setTextSize(12f);
        birthAge.setTextColor(color(R.color.textMuted));
        row.addView(birthAge);
        column.addView(row);

        View underline = new View(this);
        underline.setBackgroundColor(color(R.color.track));
        underline.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
        column.addView(underline);

        column.setOnClickListener(v -> showDatePicker());
        return column;
    }

    private void showDatePicker() {
        Calendar initial = Calendar.getInstance();
        if (!birthDate.isEmpty()) {
            try {
                String[] parts = birthDate.split("-");
                initial.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1,
                        Integer.parseInt(parts[2]));
            } catch (Exception ignored) {
            }
        } else {
            initial.add(Calendar.YEAR, -25);
        }
        DatePickerDialog dialog = new DatePickerDialog(this,
                (picker, year, month, day) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, day);
                    birthDate = isoDate(picked);
                    updateBirthLabel();
                    updateResult();
                },
                initial.get(Calendar.YEAR), initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH));
        Calendar min = Calendar.getInstance();
        min.add(Calendar.YEAR, -90);
        Calendar max = Calendar.getInstance();
        max.add(Calendar.YEAR, -14);
        dialog.getDatePicker().setMinDate(min.getTimeInMillis());
        dialog.getDatePicker().setMaxDate(max.getTimeInMillis());
        dialog.show();
    }

    private void updateBirthLabel() {
        if (birthInput == null) {
            return;
        }
        if (birthDate.isEmpty()) {
            birthInput.setText("Elegí tu fecha");
            birthInput.setTextColor(color(R.color.textDim));
            birthAge.setText("");
            return;
        }
        birthInput.setText(displayDate(birthDate));
        birthInput.setTextColor(color(R.color.textPrimary));
        birthAge.setText(ageFromBirthDate(birthDate) + " años");
    }

    private static String isoDate(Calendar date) {
        return String.format(Locale.ROOT, "%04d-%02d-%02d",
                date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1,
                date.get(Calendar.DAY_OF_MONTH));
    }

    private static String displayDate(String iso) {
        try {
            String[] parts = iso.split("-");
            return parts[2] + "/" + parts[1] + "/" + parts[0];
        } catch (Exception e) {
            return iso;
        }
    }

    private static int ageFromBirthDate(String iso) {
        try {
            java.time.LocalDate birth = java.time.LocalDate.parse(iso);
            return java.time.Period.between(birth, java.time.LocalDate.now()).getYears();
        } catch (Exception e) {
            return 0;
        }
    }

    private LinearLayout cardContainer(int bgRes, int padding) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(bgRes);
        card.setPadding(dp(padding), dp(padding), dp(padding), dp(padding));
        return card;
    }

    // ---------------------------------------------------------------- utils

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

    private int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    private void toast(String message) {
        showNotice(message);
    }

    private View buildNotice() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(14), dp(12), dp(16), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(0xFF241D30);
        bg.setStroke(dp(1), 0xFF3A3247);
        box.setBackground(bg);
        box.setElevation(dp(8));

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.TOP;
        params.setMargins(dp(20), statusBarHeight() + dp(12), dp(20), 0);
        box.setLayoutParams(params);

        ImageView icon = new ImageView(this);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(18), dp(18));
        iconParams.rightMargin = dp(10);
        icon.setLayoutParams(iconParams);
        icon.setImageResource(R.drawable.ic_info);
        icon.setColorFilter(0xFFF4F2F7);
        box.addView(icon);

        noticeText = new TextView(this);
        noticeText.setTextSize(13f);
        noticeText.setTextColor(0xFFF4F2F7);
        noticeText.setLineSpacing(dp(2), 1f);
        box.addView(noticeText, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        box.setVisibility(View.GONE);
        notice = box;
        return box;
    }

    private void showNotice(String message) {
        if (notice == null) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            return;
        }
        noticeText.setText(message);
        notice.animate().cancel();
        notice.setVisibility(View.VISIBLE);
        notice.setAlpha(0f);
        notice.setTranslationY(-dp(10));
        notice.animate().alpha(1f).translationY(0f).setDuration(180).start();
        notice.removeCallbacks(hideNotice);
        notice.postDelayed(hideNotice, 2600);
    }

    private final Runnable hideNotice = () -> {
        if (notice == null) {
            return;
        }
        notice.animate().alpha(0f).translationY(-dp(10)).setDuration(160)
                .withEndAction(() -> notice.setVisibility(View.GONE)).start();
    };
}
