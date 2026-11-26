package com.jhon1.calfree.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.jhon1.calfree.R;
import com.jhon1.calfree.model.HealthScore;
import com.jhon1.calfree.util.Images;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

/**
 * Hoja con el detalle de una comida ya guardada: foto, porción, macros,
 * puntuación de salud e ingredientes. Permite volver a corregir el resultado.
 */
public final class MealSheet {

    public interface Listener {
        void onCorrect();
    }

    private final Activity activity;
    private final JSONObject meal;
    private final double goalKcal;
    private final double goalProtein;
    private final double goalFiber;
    private final double goalSugar;
    private final double goalSodium;
    private final Listener listener;
    private Dialog dialog;

    public MealSheet(Activity activity, JSONObject meal, double goalKcal, double goalProtein,
                     double goalFiber, double goalSugar, double goalSodium, Listener listener) {
        this.activity = activity;
        this.meal = meal;
        this.goalKcal = goalKcal;
        this.goalProtein = goalProtein;
        this.goalFiber = goalFiber;
        this.goalSugar = goalSugar;
        this.goalSodium = goalSodium;
        this.listener = listener;
    }

    public void show() {
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_meal);

        bindPhoto();
        bindSummary();
        bindIngredients();
        bindScore();

        ScrollView scroll = dialog.findViewById(R.id.mealScroll);
        scroll.post(() -> {
            int max = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.52f);
            if (scroll.getHeight() > max) {
                ViewGroup.LayoutParams lp = scroll.getLayoutParams();
                lp.height = max;
                scroll.setLayoutParams(lp);
            }
        });

        dialog.findViewById(R.id.mealCorrect).setOnClickListener(v -> {
            dialog.dismiss();
            listener.onCorrect();
        });
        dialog.findViewById(R.id.mealDone).setOnClickListener(v -> dialog.dismiss());

        Sheets.styleBottom(dialog);
        dialog.show();
    }

    public void dismiss() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        dialog = null;
    }

    private void bindPhoto() {
        ImageView photo = dialog.findViewById(R.id.mealDetailPhoto);
        ImageView icon = dialog.findViewById(R.id.mealDetailIcon);
        Bitmap bitmap = Images.loadThumbnail(meal.optString("photo", ""), 260);
        if (bitmap != null) {
            photo.setImageBitmap(bitmap);
            icon.setVisibility(View.GONE);
        } else {
            photo.setVisibility(View.GONE);
            icon.setVisibility(View.VISIBLE);
        }
    }

    private void bindSummary() {
        String name = meal.optString("name", "Comida");
        TextView nameView = dialog.findViewById(R.id.mealDetailName);
        nameView.setText(name);

        double portion = meal.optDouble("portion", 0);
        String confidence = meal.optString("confidence", "");
        TextView sub = dialog.findViewById(R.id.mealDetailSub);
        StringBuilder subText = new StringBuilder();
        subText.append(portion > 0 ? "Porción estimada" : "Comida registrada");
        if (!confidence.isEmpty()) {
            subText.append("  ·  confianza ").append(confidence);
        }
        sub.setText(subText.toString());

        ((TextView) dialog.findViewById(R.id.mealDetailKcal))
                .setText(fmt(meal.optDouble("kcal", 0)));
        ((TextView) dialog.findViewById(R.id.mealDetailPortion))
                .setText(fmt(portion) + " g");
        ((TextView) dialog.findViewById(R.id.mealDetailProtein))
                .setText(fmt(meal.optDouble("protein", 0)) + " g");
        ((TextView) dialog.findViewById(R.id.mealDetailCarbs))
                .setText(fmt(meal.optDouble("carbs", 0)) + " g");
        ((TextView) dialog.findViewById(R.id.mealDetailFats))
                .setText(fmt(meal.optDouble("fats", 0)) + " g");
    }

    private void bindScore() {
        HealthScore.Result result = HealthScore.forMeal(
                meal.optDouble("kcal", 0),
                meal.optDouble("protein", 0),
                meal.optDouble("fiber", 0),
                meal.optDouble("sugar", 0),
                meal.optDouble("sodium", 0),
                goalKcal, goalProtein, goalFiber, goalSugar, goalSodium);
        ((TextView) dialog.findViewById(R.id.mealDetailScore)).setText(result.score + "/10");
        ((TextView) dialog.findViewById(R.id.mealDetailScoreText)).setText(result.hint);
    }

    private void bindIngredients() {
        LinearLayout list = dialog.findViewById(R.id.mealDetailIngredients);
        TextView empty = dialog.findViewById(R.id.mealDetailEmptyIngredients);
        JSONArray ingredients = meal.optJSONArray("ingredients");

        if (ingredients == null || ingredients.length() == 0) {
            list.setVisibility(View.GONE);
            empty.setVisibility(View.VISIBLE);
            return;
        }
        empty.setVisibility(View.GONE);

        for (int i = 0; i < ingredients.length(); i++) {
            JSONObject item = ingredients.optJSONObject(i);
            if (item == null) {
                continue;
            }
            list.addView(ingredientRow(i + 1, item));
        }
    }

    private View ingredientRow(int number, JSONObject item) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(6);
        row.setLayoutParams(rowParams);

        TextView badge = new TextView(activity);
        badge.setText(String.valueOf(number));
        badge.setTextColor(color(R.color.energy));
        badge.setTextSize(10f);
        badge.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setBackgroundResource(R.drawable.card);
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(dp(22), dp(22));
        badgeParams.setMarginEnd(dp(8));
        badge.setLayoutParams(badgeParams);
        row.addView(badge);

        TextView name = new TextView(activity);
        name.setText(item.optString("name", "Alimento"));
        name.setTextColor(color(R.color.textPrimary));
        name.setTextSize(13f);
        name.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(name);

        int grams = item.optInt("grams", 0);
        TextView gramsView = new TextView(activity);
        gramsView.setText(grams > 0 ? grams + " g" : "");
        gramsView.setTextColor(color(R.color.textMuted));
        gramsView.setTextSize(12f);
        row.addView(gramsView);

        return row;
    }

    private String fmt(double value) {
        if (Math.abs(value - Math.round(value)) < 0.05d) {
            return String.format(Locale.getDefault(), "%.0f", value);
        }
        return String.format(Locale.getDefault(), "%.1f", value);
    }

    private int color(int resId) {
        return activity.getResources().getColor(resId, activity.getTheme());
    }

    private int dp(int value) {
        return Sheets.dp(activity, value);
    }
}
