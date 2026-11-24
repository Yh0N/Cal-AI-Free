package com.jhon1.calfree.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Typeface;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.jhon1.calfree.R;
import com.jhon1.calfree.model.Food;
import com.jhon1.calfree.model.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * Hoja de revisión: lista enumerada y editable de alimentos detectados.
 * Si el usuario no cambia nada se reutiliza la estimación de las fotos;
 * si cambia, se recalcula solo con texto.
 */
public final class ReviewSheet {

    public interface Listener {
        void onApply(Food food);

        void onRecalculate(List<String> foods, String photoPath);

        /** El usuario cerró la revisión sin guardar la comida. */
        void onCancel();
    }

    private final Activity activity;
    private final Food food;
    private final Listener listener;
    private Dialog dialog;
    private LinearLayout items;

    public ReviewSheet(Activity activity, Food food, Listener listener) {
        this.activity = activity;
        this.food = food;
        this.listener = listener;
    }

    public void show() {
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_review);

        items = dialog.findViewById(R.id.reviewItems);
        ScrollView scroll = dialog.findViewById(R.id.reviewScroll);
        TextView sub = dialog.findViewById(R.id.reviewSub);
        sub.setText(food.ingredients.size() + " alimento(s) detectados. Cambiá la descripción "
                + "(por ejemplo \"carne sudada\" por \"carne asada\") o agregá lo que falte.");

        for (Ingredient ingredient : food.ingredients) {
            items.addView(reviewRow(ingredient.name, ingredient.grams));
        }
        Log.i("CalFree", "review size=" + food.ingredients.size()
                + " rows=" + items.getChildCount());

        // Altura máxima para que el botón de calcular quede siempre visible.
        scroll.post(() -> {
            int max = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.42f);
            if (scroll.getHeight() > max) {
                ViewGroup.LayoutParams lp = scroll.getLayoutParams();
                lp.height = max;
                scroll.setLayoutParams(lp);
            }
        });

        dialog.findViewById(R.id.addFoodRow).setOnClickListener(v -> {
            Log.i("CalFree", "addFoodRow tapped");
            items.addView(reviewRow("", 0));
        });

        dialog.findViewById(R.id.calcButton).setOnClickListener(v -> calculate());
        dialog.findViewById(R.id.cancelReview).setOnClickListener(v -> {
            dialog.dismiss();
            listener.onCancel();
        });
        dialog.setOnCancelListener(d -> listener.onCancel());

        Sheets.styleBottom(dialog);
        dialog.show();
    }

    private void calculate() {
        List<String> foods = new ArrayList<>();
        boolean changed = false;
        for (int i = 0; i < items.getChildCount(); i++) {
            View row = items.getChildAt(i);
            EditText name = row.findViewWithTag("name");
            EditText grams = row.findViewWithTag("grams");
            String text = name == null ? "" : name.getText().toString().trim();
            String gramText = grams == null ? "" : grams.getText().toString().trim();
            if (text.isEmpty()) {
                continue;
            }
            int value = 0;
            try {
                value = gramText.isEmpty() ? 0 : Integer.parseInt(gramText);
            } catch (Exception ignored) {
            }
            if (i < food.ingredients.size()) {
                Ingredient original = food.ingredients.get(i);
                if (!original.name.equalsIgnoreCase(text) || original.grams != value) {
                    changed = true;
                }
            } else {
                changed = true;
            }
            foods.add(value > 0 ? text + " (" + value + " g)" : text);
        }

        if (foods.isEmpty()) {
            toast("Agregá al menos un alimento");
            return;
        }

        dialog.dismiss();
        if (!changed && foods.size() == food.ingredients.size()) {
            // Nada cambió: usamos la estimación de las fotos, sin otra llamada.
            listener.onApply(food);
        } else {
            listener.onRecalculate(foods, food.photoPath);
        }
    }

    /** Fila de la hoja: número, descripción y gramos. */
    private View reviewRow(String name, int grams) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(8);
        row.setLayoutParams(rowParams);

        TextView number = new TextView(activity);
        number.setText(String.valueOf(items.getChildCount() + 1));
        number.setTextColor(color(R.color.energy));
        number.setTextSize(12f);
        number.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        number.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams numberParams = new LinearLayout.LayoutParams(dp(22), dp(22));
        numberParams.setMarginEnd(dp(8));
        number.setLayoutParams(numberParams);
        number.setBackgroundResource(R.drawable.card);
        row.addView(number);

        EditText field = new EditText(activity);
        field.setTag("name");
        field.setText(name);
        field.setHint("Alimento");
        field.setTextColor(color(R.color.textPrimary));
        field.setHintTextColor(color(R.color.textDim));
        field.setTextSize(13f);
        field.setSingleLine(true);
        field.setBackgroundResource(R.drawable.card);
        field.setPadding(dp(10), dp(9), dp(10), dp(9));
        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        field.setLayoutParams(fieldParams);
        row.addView(field);

        EditText gram = new EditText(activity);
        gram.setTag("grams");
        gram.setInputType(InputType.TYPE_CLASS_NUMBER);
        gram.setText(grams > 0 ? String.valueOf(grams) : "");
        gram.setHint("g");
        gram.setTextColor(color(R.color.textPrimary));
        gram.setHintTextColor(color(R.color.textDim));
        gram.setTextSize(13f);
        gram.setGravity(Gravity.CENTER);
        gram.setSingleLine(true);
        gram.setBackgroundResource(R.drawable.card);
        gram.setPadding(dp(6), dp(9), dp(6), dp(9));
        LinearLayout.LayoutParams gramParams = new LinearLayout.LayoutParams(dp(58),
                LinearLayout.LayoutParams.WRAP_CONTENT);
        gramParams.setMarginStart(dp(8));
        gram.setLayoutParams(gramParams);
        row.addView(gram);

        return row;
    }

    private void toast(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }

    private int color(int resId) {
        return activity.getResources().getColor(resId, activity.getTheme());
    }

    private int dp(int value) {
        return Sheets.dp(activity, value);
    }
}
