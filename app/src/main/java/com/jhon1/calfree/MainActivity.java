package com.jhon1.calfree;

import com.jhon1.calfree.ai.GeminiClient;
import com.jhon1.calfree.data.Accounts;
import com.jhon1.calfree.data.Cloud;
import com.jhon1.calfree.data.DayRepository;
import com.jhon1.calfree.data.Goals;
import com.jhon1.calfree.data.ProductLookup;
import com.jhon1.calfree.model.Food;
import com.jhon1.calfree.model.Ingredient;
import com.jhon1.calfree.model.Product;
import com.jhon1.calfree.ui.BarcodeSheet;
import com.jhon1.calfree.ui.MealSheet;
import com.jhon1.calfree.ui.PhotoSheet;
import com.jhon1.calfree.ui.ProgressRingView;
import com.jhon1.calfree.ui.ReviewSheet;
import com.jhon1.calfree.util.Images;


import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ViewFlipper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int REQ_CAMERA = 1;
    private static final int REQ_GALLERY = 2;
    private static final int SCREEN_HOME = 0;
    private static final int SCREEN_PROGRESS = 1;
    private static final int SCREEN_PROFILE = 2;
    private static final String PREFS = Accounts.PREFS;
    private static final String DEFAULT_MODEL = Secrets.DEFAULT_MODEL;

    private static final double GOAL_KCAL = 2000;
    private static final double GOAL_PROTEIN = 120;
    private static final double GOAL_CARBS = 250;
    private static final double GOAL_FATS = 70;
    private static final double GOAL_FIBER = 30;
    private static final double GOAL_SUGAR = 50;
    private static final double GOAL_SODIUM = 2300;

    private double goalKcal = 2000;
    private double goalProtein = 120;
    private double goalCarbs = 250;
    private double goalFats = 70;
    private double goalFiber = 30;
    private double goalSugar = 50;
    private double goalSodium = 2300;
    private TextView proteinTarget;
    private TextView carbsTarget;
    private TextView fatsTarget;

    /** Metas de la cuenta activa; si no tiene plan, usa los valores por defecto. */
    private void loadGoals() {
        JSONObject goals = Goals.loadGoals(this, userId);
        if (goals == null) {
            return;
        }
        // Si cumplió años, la meta se recalcula sola con la edad nueva.
        JSONObject profile = Goals.loadProfile(this, userId);
        if (profile != null && goals.optInt("age", -1) != Goals.age(profile)) {
            JSONObject refreshed = Goals.save(this, userId, profile);
            if (refreshed != null) {
                goals = refreshed;
            }
        }
        goalKcal = goals.optDouble("kcal", goalKcal);
        goalProtein = goals.optDouble("protein", goalProtein);
        goalCarbs = goals.optDouble("carbs", goalCarbs);
        goalFats = goals.optDouble("fats", goalFats);
        goalFiber = goals.optDouble("fiber", goalFiber);
        goalSugar = goals.optDouble("sugar", goalSugar);
        goalSodium = goals.optDouble("sodium", goalSodium);
    }

    private TextView kcalRemaining;
    private TextView kcalSub;
    private TextView proteinValue;
    private TextView carbsValue;
    private TextView fatsValue;
    private TextView fiberValue;
    private TextView sugarValue;
    private TextView sodiumValue;
    private TextView notesText;
    private TextView notesTitle;
    private View notesCard;
    private TextView streak;
    private TextView statusText;
    private View fab;
    private TextView accountAvatar;
    private TextView mealCount;
    private TextView profileEmail;
    private View homeScreen;
    private View profileScreen;
    private View progressScreen;
    private LinearLayout progressBars;
    private TextView progressSubtitle;
    private TextView progressAverage;
    private TextView progressTotalMeals;
    private TextView profileName;
    private TextView profileAvatar;
    private TextView profileSince;
    private TextView profileStreak;
    private TextView profileDays;
    private TextView profileMeals;
    private View recentEmpty;
    private LinearLayout mealList;
    private View processingRow;
    private ProgressRingView processingRing;
    private TextView processingPct;
    private final Handler progressHandler = new Handler(Looper.getMainLooper());
    private Runnable progressTick;
    private float processingProgress;
    /** Índice de la comida que se está corrigiendo, o -1 si es una nueva. */
    private int correctingIndex = -1;
    private ViewFlipper pager;
    private LinearLayout dots;
    private ProgressBar healthBar;

    private TextView kcalGoalSmall;
    private TextView kcalLabel;
    private TextView kcalHint;
    private TextView macroPageKcal;
    private TextView macroPageHint;
    private TextView macroPageTip;
    private TextView proteinPageValue;
    private TextView proteinPageTarget;
    private TextView proteinPagePercent;
    private TextView carbsPageValue;
    private TextView carbsPageTarget;
    private TextView carbsPagePercent;
    private TextView fatsPageValue;
    private TextView fatsPageTarget;
    private TextView fatsPagePercent;
    private ProgressBar proteinPageBar;
    private ProgressBar carbsPageBar;
    private ProgressBar fatsPageBar;
    private RingView proteinPageRing;
    private RingView carbsPageRing;
    private RingView fatsPageRing;
    private boolean showConsumed;
    private float pagerDownX;
    private float pagerDownY;
    private long pagerDownTime;
    private float swipeDownX;
    private float swipeDownY;
    private boolean swipeConsumed;
    private DayRepository days;
    private PhotoSheet photoSheet;
    private TextView fiberTarget;
    private TextView sugarTarget;
    private TextView sodiumTarget;
    private TextView healthScore;
    private TextView healthText;
    private TextView progressStreak;
    private TextView progressBadges;
    private LinearLayout progressWeekDots;
    private RingView kcalRing;
    private RingView proteinRing;
    private RingView carbsRing;
    private RingView fatsRing;
    private RingView fiberRing;
    private RingView sugarRing;
    private RingView sodiumRing;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private SharedPreferences prefs;
    private JSONArray meals = new JSONArray();
    private String userId = "";
    private TextView goalKcalText;
    private TextView goalMacrosText;
    private TextView goalWeightText;
    private TextView weekSummaryKcal;
    private TextView weekSummaryGoal;
    private TextView weekSummaryStatus;
    private ProgressBar weekSummaryBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = Accounts.prefs(this);
        userId = Accounts.currentId(this);
        if (userId.isEmpty()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        days = new DayRepository(this, userId);
        photoSheet = new PhotoSheet(this, new PhotoSheet.Listener() {
            @Override
            public void onCameraRequested() {
                takePhoto();
            }

            @Override
            public void onGalleryRequested() {
                openGallery();
            }

            @Override
            public void onAnalyze(List<Uri> photos) {
                analyze(photos);
            }
        });

        setContentView(R.layout.activity_main);

        applyInsets();

        kcalRemaining = findViewById(R.id.kcalRemaining);
        kcalSub = findViewById(R.id.kcalSub);
        proteinValue = findViewById(R.id.proteinValue);
        carbsValue = findViewById(R.id.carbsValue);
        fatsValue = findViewById(R.id.fatsValue);
        proteinTarget = findViewById(R.id.proteinTarget);
        carbsTarget = findViewById(R.id.carbsTarget);
        fatsTarget = findViewById(R.id.fatsTarget);
        fiberValue = findViewById(R.id.fiberValue);
        sugarValue = findViewById(R.id.sugarValue);
        sodiumValue = findViewById(R.id.sodiumValue);
        fiberTarget = findViewById(R.id.fiberTarget);
        sugarTarget = findViewById(R.id.sugarTarget);
        sodiumTarget = findViewById(R.id.sodiumTarget);
        kcalGoalSmall = findViewById(R.id.kcalGoalSmall);
        kcalLabel = findViewById(R.id.kcalLabel);
        kcalHint = findViewById(R.id.kcalHint);
        weekSummaryKcal = findViewById(R.id.weekSummaryKcal);
        weekSummaryGoal = findViewById(R.id.weekSummaryGoal);
        weekSummaryStatus = findViewById(R.id.weekSummaryStatus);
        weekSummaryBar = findViewById(R.id.weekSummaryBar);
        macroPageKcal = findViewById(R.id.macroPageKcal);
        macroPageHint = findViewById(R.id.macroPageHint);
        macroPageTip = findViewById(R.id.macroPageTip);
        proteinPageValue = findViewById(R.id.proteinPageValue);
        proteinPageTarget = findViewById(R.id.proteinPageTarget);
        proteinPagePercent = findViewById(R.id.proteinPagePercent);
        carbsPageValue = findViewById(R.id.carbsPageValue);
        carbsPageTarget = findViewById(R.id.carbsPageTarget);
        carbsPagePercent = findViewById(R.id.carbsPagePercent);
        fatsPageValue = findViewById(R.id.fatsPageValue);
        fatsPageTarget = findViewById(R.id.fatsPageTarget);
        fatsPagePercent = findViewById(R.id.fatsPagePercent);
        proteinPageBar = findViewById(R.id.proteinPageBar);
        carbsPageBar = findViewById(R.id.carbsPageBar);
        fatsPageBar = findViewById(R.id.fatsPageBar);
        proteinPageRing = findViewById(R.id.proteinPageRing);
        carbsPageRing = findViewById(R.id.carbsPageRing);
        fatsPageRing = findViewById(R.id.fatsPageRing);
        healthScore = findViewById(R.id.healthScore);
        healthText = findViewById(R.id.healthText);
        healthBar = findViewById(R.id.healthBar);
        kcalRing = findViewById(R.id.kcalRing);
        proteinRing = findViewById(R.id.proteinRing);
        carbsRing = findViewById(R.id.carbsRing);
        fatsRing = findViewById(R.id.fatsRing);
        fiberRing = findViewById(R.id.fiberRing);
        sugarRing = findViewById(R.id.sugarRing);
        sodiumRing = findViewById(R.id.sodiumRing);
        notesText = findViewById(R.id.notesText);
        notesTitle = findViewById(R.id.notesTitle);
        notesCard = findViewById(R.id.notesCard);
        streak = findViewById(R.id.streak);
        statusText = findViewById(R.id.statusText);
        fab = findViewById(R.id.fab);
        recentEmpty = findViewById(R.id.recentEmpty);
        mealList = findViewById(R.id.mealList);
        pager = findViewById(R.id.pager);
        dots = findViewById(R.id.dots);
        mealCount = findViewById(R.id.mealCount);

        buildWeekStrip();
        buildDots();
        setupSwipe();
        loadGoals();
        loadDay();
        Cloud.pull(this, userId, () -> runOnUiThread(this::loadDay));

        if (isDebuggable()) {
            String testImage = getIntent().getStringExtra("test_image");
            if (testImage != null && !testImage.isEmpty()) {
                List<Uri> shots = new ArrayList<>();
                shots.add(Uri.fromFile(new File(testImage)));
                analyze(shots);
            }
            String testBarcode = getIntent().getStringExtra("test_barcode");
            if (testBarcode != null && !testBarcode.isEmpty()) {
                lookupBarcode(testBarcode);
            }
        }

        accountAvatar = findViewById(R.id.accountAvatar);
        homeScreen = findViewById(R.id.homeScreen);
        profileScreen = findViewById(R.id.profileScreen);
        progressScreen = findViewById(R.id.progressScreen);
        progressBars = findViewById(R.id.progressBars);
        progressSubtitle = findViewById(R.id.progressSubtitle);
        progressAverage = findViewById(R.id.progressAverage);
        progressTotalMeals = findViewById(R.id.progressTotalMeals);
        progressStreak = findViewById(R.id.progressStreak);
        progressBadges = findViewById(R.id.progressBadges);
        progressWeekDots = findViewById(R.id.progressWeekDots);
        profileName = findViewById(R.id.profileName);
        profileAvatar = findViewById(R.id.profileAvatar);
        profileEmail = findViewById(R.id.profileEmail);
        profileSince = findViewById(R.id.profileSince);
        profileStreak = findViewById(R.id.profileStreak);
        profileDays = findViewById(R.id.profileDays);
        profileMeals = findViewById(R.id.profileMeals);
        goalKcalText = findViewById(R.id.goalKcalText);
        goalMacrosText = findViewById(R.id.goalMacrosText);
        goalWeightText = findViewById(R.id.goalWeightText);

        fab.setOnClickListener(v -> showAddChooser());
        setupRings();
        findViewById(R.id.navHome).setOnClickListener(v -> showScreen(SCREEN_HOME));
        findViewById(R.id.navProgress).setOnClickListener(v -> showScreen(SCREEN_PROGRESS));
        findViewById(R.id.navProfile).setOnClickListener(v -> showScreen(SCREEN_PROFILE));
        accountAvatar.setOnClickListener(v -> showScreen(SCREEN_PROFILE));
        findViewById(R.id.goalCard).setOnClickListener(v -> showWeighDialog());
        findViewById(R.id.profileEdit).setOnClickListener(v -> openPlanEditor());
        findViewById(R.id.profileWeight).setOnClickListener(v -> openWeightHistory());
        findViewById(R.id.profileReminders).setOnClickListener(v -> showRemindersInfo());
        findViewById(R.id.profileRings).setOnClickListener(v -> showRingColors());
        findViewById(R.id.profileReset).setOnClickListener(v -> confirmResetDay());
        findViewById(R.id.profileLogout).setOnClickListener(v -> confirmLogout());
        findViewById(R.id.profileDelete).setOnClickListener(v -> confirmDeleteAccount());

        refreshAccountHeader();
        maybeCheckIn();
    }

    private void applyInsets() {
        View root = findViewById(R.id.appRoot);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars =
                    insets.getInsets(android.view.WindowInsets.Type.systemBars());
            v.setPadding(0, bars.top, 0, bars.bottom);
            return insets;
        });
        root.requestApplyInsets();
    }

    private void setupRings() {
        int track = color(R.color.ringTrack);
        proteinRing.setRingColors(track, color(R.color.protein));
        carbsRing.setRingColors(track, color(R.color.carbs));
        fatsRing.setRingColors(track, color(R.color.fats));
        proteinPageRing.setRingColors(track, color(R.color.protein));
        carbsPageRing.setRingColors(track, color(R.color.carbs));
        fatsPageRing.setRingColors(track, color(R.color.fats));
        proteinPageRing.setStrokeDp(5);
        carbsPageRing.setStrokeDp(5);
        fatsPageRing.setStrokeDp(5);
    }

    /** Alterna entre lo que falta y lo consumido en calorías y macros. */
    private void toggleConsumed() {
        showConsumed = !showConsumed;
        renderNumbers(totals());
    }

    private void loadDay() {
        meals = days.loadToday();
        renderAll();
        notesTitle.setText("Análisis");
        notesText.setText("Tocá el botón + y sacá una foto: te digo las calorías, los macros y los ingredientes al instante.");
        notesCard.setVisibility(meals.length() == 0 ? View.GONE : View.VISIBLE);
    }

    private void saveDay() {
        days.save(meals);
    }

    private double[] totals() {
        double kcal = 0, protein = 0, carbs = 0, fats = 0, fiber = 0, sugar = 0, sodium = 0;
        for (int i = 0; i < meals.length(); i++) {
            JSONObject meal = meals.optJSONObject(i);
            if (meal == null) {
                continue;
            }
            kcal += meal.optDouble("kcal", 0);
            protein += meal.optDouble("protein", 0);
            carbs += meal.optDouble("carbs", 0);
            fats += meal.optDouble("fats", 0);
            fiber += meal.optDouble("fiber", 0);
            sugar += meal.optDouble("sugar", 0);
            sodium += meal.optDouble("sodium", 0);
        }
        return new double[] { kcal, protein, carbs, fats, fiber, sugar, sodium };
    }

    private void renderAll() {
        double[] t = totals();
        renderNumbers(t);
        renderWeekSummary();
        updateHealth(t[0], t[1], t[4], t[5], t[6]);

        streak.setText(String.valueOf(computeStreak()));
        int count = meals.length();
        mealCount.setText(count + (count == 1 ? " comida" : " comidas"));
        renderMeals();
    }

    private void renderNumbers(double[] t) {
        double kcal = t[0], protein = t[1], carbs = t[2], fats = t[3];
        double leftKcal = Math.max(0, goalKcal - kcal);
        double overKcal = Math.max(0, kcal - goalKcal);
        boolean over = overKcal > 0;

        if (showConsumed) {
            kcalLabel.setText("Calorías consumidas");
            kcalRemaining.setText(fmt(kcal));
            kcalRemaining.setTextColor(color(R.color.textPrimary));
            kcalHint.setText("Tocá para ver las restantes");
            kcalGoalSmall.setText("/" + fmt(goalKcal));
        } else if (over) {
            kcalLabel.setText("Calorías de más");
            kcalRemaining.setText("+" + fmt(overKcal));
            kcalRemaining.setTextColor(color(R.color.bad));
            kcalHint.setText("Tocá para ver las consumidas");
            kcalGoalSmall.setText("kcal");
        } else {
            kcalLabel.setText("Calorías restantes");
            kcalRemaining.setText(fmt(leftKcal));
            kcalRemaining.setTextColor(color(R.color.textPrimary));
            kcalHint.setText("Tocá para ver las consumidas");
            kcalGoalSmall.setText("/" + fmt(goalKcal));
        }
        kcalSub.setText(showConsumed
                ? (over
                        ? "de " + fmt(goalKcal) + " kcal · " + fmt(overKcal) + " de más"
                        : "de " + fmt(goalKcal) + " kcal · faltan " + fmt(leftKcal))
                : over
                        ? "Consumiste " + fmt(kcal) + " de " + fmt(goalKcal) + " kcal"
                        : fmt(kcal) + " de " + fmt(goalKcal) + " kcal");
        double kcalShown = showConsumed ? kcal : (over ? goalKcal : leftKcal);
        kcalRing.setRingColors(color(R.color.ringTrack),
                color(over ? R.color.bad : R.color.energy));
        kcalRing.setProgress(goalKcal <= 0 ? 0f : (float) Math.min(1d, kcalShown / goalKcal));

        proteinValue.setText(fmt(showConsumed ? protein : Math.max(0, goalProtein - protein)) + "g");
        carbsValue.setText(fmt(showConsumed ? carbs : Math.max(0, goalCarbs - carbs)) + "g");
        fatsValue.setText(fmt(showConsumed ? fats : Math.max(0, goalFats - fats)) + "g");
        proteinTarget.setText("/" + fmt(goalProtein) + "g");
        carbsTarget.setText("/" + fmt(goalCarbs) + "g");
        fatsTarget.setText("/" + fmt(goalFats) + "g");
        double proteinShown = showConsumed ? protein : Math.max(0, goalProtein - protein);
        double carbsShown = showConsumed ? carbs : Math.max(0, goalCarbs - carbs);
        double fatsShown = showConsumed ? fats : Math.max(0, goalFats - fats);
        proteinRing.setProgress(goalProtein <= 0 ? 0f : (float) Math.min(1d, proteinShown / goalProtein));
        carbsRing.setProgress(goalCarbs <= 0 ? 0f : (float) Math.min(1d, carbsShown / goalCarbs));
        fatsRing.setProgress(goalFats <= 0 ? 0f : (float) Math.min(1d, fatsShown / goalFats));

        double macroKcal = protein * 4 + carbs * 4 + fats * 9;
        macroPageKcal.setText(fmt(Math.round(macroKcal)) + " kcal");
        macroPageHint.setText(showConsumed
                ? "Tocá para ver lo que falta"
                : "Tocá para ver lo consumido");
        macroPageTip.setText(showConsumed
                ? "Hoy sumaste " + fmt(protein) + " g de proteína, " + fmt(carbs) + " g de carbos y "
                        + fmt(fats) + " g de grasas."
                : "Te faltan " + fmt(Math.max(0, goalProtein - protein)) + " g de proteína, "
                        + fmt(Math.max(0, goalCarbs - carbs)) + " g de carbos y "
                        + fmt(Math.max(0, goalFats - fats)) + " g de grasas.");
        showMacro(proteinPageRing, proteinPageValue, proteinPageTarget, proteinPagePercent,
                proteinPageBar, proteinShown, goalProtein);
        showMacro(carbsPageRing, carbsPageValue, carbsPageTarget, carbsPagePercent,
                carbsPageBar, carbsShown, goalCarbs);
        showMacro(fatsPageRing, fatsPageValue, fatsPageTarget, fatsPagePercent,
                fatsPageBar, fatsShown, goalFats);

        fiberValue.setText(fmt(t[4]) + "g");
        sugarValue.setText(fmt(t[5]) + "g");
        sodiumValue.setText(fmt(t[6]) + "mg");
        fiberTarget.setText("/" + fmt(goalFiber) + "g");
        sugarTarget.setText("/" + fmt(goalSugar) + "g");
        sodiumTarget.setText("/" + fmt(goalSodium) + "mg");
        fiberRing.setProgress(goalFiber <= 0 ? 0f : (float) Math.min(1d, t[4] / goalFiber));
        sugarRing.setProgress(goalSugar <= 0 ? 0f : (float) Math.min(1d, t[5] / goalSugar));
        sodiumRing.setProgress(goalSodium <= 0 ? 0f : (float) Math.min(1d, t[6] / goalSodium));
    }

    /** Total de calorías de la semana en curso (domingo a sábado). */
    private void renderWeekSummary() {
        if (weekSummaryKcal == null) {
            return;
        }
        Calendar today = Calendar.getInstance();
        int offset = today.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;
        double total = 0;
        for (int i = 0; i < 7; i++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_MONTH, i - offset);
            total += days.kcal(day);
        }

        double weekGoal = goalKcal * 7;
        weekSummaryKcal.setText(fmt(total));
        weekSummaryGoal.setText("/ " + fmt(weekGoal) + " kcal");

        if (total <= 0) {
            weekSummaryStatus.setText("Sin comidas todavía");
            weekSummaryStatus.setTextColor(color(R.color.textDim));
            weekSummaryBar.setProgress(0);
            weekSummaryBar.setProgressTintList(
                    ColorStateList.valueOf(color(R.color.energy)));
            return;
        }
        double diff = weekGoal - total;
        if (diff < 0) {
            weekSummaryStatus.setText("Te pasaste " + fmt(-diff) + " kcal");
            weekSummaryStatus.setTextColor(color(R.color.bad));
            weekSummaryBar.setProgress(100);
            weekSummaryBar.setProgressTintList(
                    ColorStateList.valueOf(color(R.color.bad)));
        } else {
            weekSummaryStatus.setText("Te quedan " + fmt(diff) + " kcal");
            weekSummaryStatus.setTextColor(color(R.color.textMuted));
            weekSummaryBar.setProgress(weekGoal <= 0 ? 0
                    : (int) Math.round(Math.min(1d, total / weekGoal) * 100));
            weekSummaryBar.setProgressTintList(
                    ColorStateList.valueOf(color(R.color.energy)));
        }
    }

    private void showMacro(RingView ring, TextView value, TextView target, TextView percent,
                           ProgressBar bar, double shown, double goal) {
        value.setText(fmt(shown) + "g");
        target.setText("/ " + fmt(goal) + "g");
        double ratio = goal <= 0 ? 0 : shown / goal;
        ring.setProgress((float) Math.min(1d, ratio));
        bar.setProgress((int) Math.round(Math.min(1d, ratio) * 100));
        percent.setText(Math.round(ratio * 100) + "%");
    }

    /** Puntuación de salud 0 a 10 al estilo Cal AI, según qué tan cerca vas de tus metas. */
    private void updateHealth(double kcal, double protein, double fiber,
                              double sugar, double sodium) {
        if (healthScore == null) {
            return;
        }
        if (kcal <= 0) {
            healthScore.setText("0/10");
            healthBar.setProgress(0);
            healthText.setText("Registrá tus comidas para ver tu puntuación de salud.");
            return;
        }
        int score = 10;
        boolean lowProtein = protein < goalProtein * 0.8;
        boolean lowFiber = fiber < goalFiber * 0.5;
        boolean highSugar = sugar > goalSugar;
        boolean highSodium = sodium > goalSodium;
        boolean overKcal = kcal > goalKcal + 200;
        if (lowProtein) {
            score -= 3;
        }
        if (lowFiber) {
            score -= 2;
        }
        if (highSugar) {
            score -= 2;
        }
        if (highSodium) {
            score -= 2;
        }
        if (overKcal) {
            score -= 2;
        }
        score = Math.max(1, score);

        StringBuilder text = new StringBuilder();
        if (!lowProtein && !lowFiber && !highSugar && !highSodium && !overKcal) {
            text.append("Excelente: tus macros y micronutrientes están dentro de la meta. Seguí así.");
        } else {
            if (lowProtein) {
                text.append("Te falta proteína: sumá huevos, pollo o legumbres. ");
            }
            if (lowFiber) {
                text.append("Subí la fibra con frutas y verduras. ");
            }
            if (highSugar) {
                text.append("Te pasaste de azúcar: ojo con lo dulce. ");
            }
            if (highSodium) {
                text.append("Mucho sodio hoy: bajá la sal y los procesados. ");
            }
            if (overKcal) {
                text.append("Pasaste tu meta de calorías. ");
            }
        }

        healthScore.setText(score + "/10");
        healthBar.setProgress(score * 10);
        healthText.setText(text.toString().trim());
    }

    private int computeStreak() {
        Calendar day = Calendar.getInstance();
        if (!hasMeals(day)) {
            day.add(Calendar.DAY_OF_MONTH, -1);
        }
        int count = 0;
        while (count < 366 && hasMeals(day)) {
            count++;
            day.add(Calendar.DAY_OF_MONTH, -1);
        }
        return count;
    }

    private boolean hasMeals(Calendar day) {
        return days.hasMeals(day);
    }

    private void renderMeals() {
        mealList.removeAllViews();
        boolean empty = meals.length() == 0 && processingRow == null;
        recentEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        mealList.setVisibility(empty ? View.GONE : View.VISIBLE);

        for (int i = meals.length() - 1; i >= 0; i--) {
            JSONObject meal = meals.optJSONObject(i);
            if (meal != null) {
                mealList.addView(buildMealRow(meal, i));
            }
        }
        if (processingRow != null) {
            mealList.addView(processingRow, 0);
        }
    }

    /**
     * Muestra arriba de la lista la foto en proceso con anillo de progreso,
     * como "Separando ingredientes…", mientras Gemini analiza.
     */
    private void startProcessing(Bitmap thumb) {
        stopProgressTicks();
        if (processingRow != null) {
            ViewGroup parent = (ViewGroup) processingRow.getParent();
            if (parent != null) {
                parent.removeView(processingRow);
            }
        }
        processingRow = buildProcessingRow(thumb);
        mealList.addView(processingRow, 0);
        mealList.setVisibility(View.VISIBLE);
        recentEmpty.setVisibility(View.GONE);
        animateProgress();
    }

    private void animateProgress() {
        processingProgress = 6f;
        applyProgress();
        progressTick = new Runnable() {
            @Override
            public void run() {
                processingProgress += Math.max(1f, (92f - processingProgress) * 0.07f);
                if (processingProgress > 92f) {
                    processingProgress = 92f;
                }
                applyProgress();
                if (processingRow != null && processingProgress < 92f) {
                    progressHandler.postDelayed(this, 300);
                }
            }
        };
        progressHandler.postDelayed(progressTick, 300);
    }

    private void applyProgress() {
        if (processingRing != null) {
            processingRing.setProgress(processingProgress / 100f);
        }
        if (processingPct != null) {
            processingPct.setText(Math.round(processingProgress) + "%");
        }
    }

    private void stopProgressTicks() {
        if (progressTick != null) {
            progressHandler.removeCallbacks(progressTick);
            progressTick = null;
        }
    }

    /** Cierra la tarjeta de progreso cuando llega el resultado. */
    private void finishProcessing() {
        stopProgressTicks();
        final View row = processingRow;
        if (row == null) {
            return;
        }
        processingProgress = 100f;
        applyProgress();
        progressHandler.postDelayed(() -> {
            ViewGroup parent = (ViewGroup) row.getParent();
            if (parent != null) {
                parent.removeView(row);
            }
            if (processingRow == row) {
                processingRow = null;
                processingRing = null;
                processingPct = null;
            }
            if (meals.length() == 0) {
                recentEmpty.setVisibility(View.VISIBLE);
                mealList.setVisibility(View.GONE);
            }
        }, 400);
    }

    private View buildProcessingRow(Bitmap thumb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.card_inner);
        row.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.bottomMargin = dp(6);
        row.setLayoutParams(rowParams);

        FrameLayout photoBox = new FrameLayout(this);
        photoBox.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        photoBox.setBackgroundResource(R.drawable.bg_photo_thumb);
        photoBox.setClipToOutline(true);

        if (thumb != null) {
            ImageView image = new ImageView(this);
            image.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setImageBitmap(thumb);
            photoBox.addView(image);
        }

        View scrim = new View(this);
        scrim.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        scrim.setBackgroundColor(Color.parseColor("#66000000"));
        photoBox.addView(scrim);

        processingRing = new ProgressRingView(this);
        processingRing.setLayoutParams(new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER));
        photoBox.addView(processingRing);

        processingPct = new TextView(this);
        processingPct.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        processingPct.setTextColor(Color.WHITE);
        processingPct.setTextSize(9f);
        processingPct.setTypeface(Typeface.DEFAULT_BOLD);
        processingPct.setText("0%");
        photoBox.addView(processingPct);

        row.addView(photoBox);

        LinearLayout column = new LinearLayout(this);
        LinearLayout.LayoutParams columnParams =
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        columnParams.leftMargin = dp(12);
        column.setLayoutParams(columnParams);
        column.setOrientation(LinearLayout.VERTICAL);
        row.addView(column);

        TextView title = new TextView(this);
        title.setText("Separando ingredientes…");
        title.setTextColor(color(R.color.textPrimary));
        title.setTextSize(14f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        column.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Te avisamos acá apenas esté lista");
        sub.setTextColor(color(R.color.textMuted));
        sub.setTextSize(11f);
        sub.setPadding(0, dp(3), 0, 0);
        column.addView(sub);

        return row;
    }

    private View buildMealRow(JSONObject meal, int index) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.card_inner);
        row.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.bottomMargin = dp(6);
        row.setLayoutParams(rowParams);

        FrameLayout icon = new FrameLayout(this);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        icon.setBackgroundResource(R.drawable.bg_photo_thumb);
        icon.setClipToOutline(true);

        Bitmap photo = Images.loadThumbnail(meal.optString("photo", ""), 200);
        if (photo != null) {
            ImageView mealPhoto = new ImageView(this);
            mealPhoto.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            mealPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
            mealPhoto.setImageBitmap(photo);
            icon.addView(mealPhoto);
        } else {
            ImageView mealIcon = new ImageView(this);
            mealIcon.setLayoutParams(new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
            mealIcon.setImageResource(R.drawable.ic_meal);
            mealIcon.setColorFilter(color(R.color.textMuted));
            icon.addView(mealIcon);
        }
        row.addView(icon);

        LinearLayout column = new LinearLayout(this);
        LinearLayout.LayoutParams columnParams =
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        columnParams.leftMargin = dp(12);
        column.setLayoutParams(columnParams);
        column.setOrientation(LinearLayout.VERTICAL);
        row.addView(column);

        TextView name = new TextView(this);
        name.setText(meal.optString("name", "Comida"));
        name.setTextColor(color(R.color.textPrimary));
        name.setTextSize(14f);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        column.addView(name);

        TextView macros = new TextView(this);
        macros.setText("P " + fmt(meal.optDouble("protein", 0)) + " g   ·   C "
                + fmt(meal.optDouble("carbs", 0)) + " g   ·   G "
                + fmt(meal.optDouble("fats", 0)) + " g");
        macros.setTextColor(color(R.color.textMuted));
        macros.setTextSize(11f);
        macros.setPadding(0, dp(3), 0, 0);
        column.addView(macros);

        LinearLayout kcalColumn = new LinearLayout(this);
        LinearLayout.LayoutParams kcalParams =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        kcalParams.leftMargin = dp(10);
        kcalColumn.setLayoutParams(kcalParams);
        kcalColumn.setOrientation(LinearLayout.VERTICAL);
        kcalColumn.setGravity(Gravity.END);
        row.addView(kcalColumn);

        TextView kcal = new TextView(this);
        kcal.setText(fmt(meal.optDouble("kcal", 0)));
        kcal.setTextColor(color(R.color.textPrimary));
        kcal.setTextSize(15f);
        kcal.setTypeface(Typeface.DEFAULT_BOLD);
        kcal.setGravity(Gravity.END);
        kcalColumn.addView(kcal);

        TextView unit = new TextView(this);
        unit.setText("kcal");
        unit.setTextColor(color(R.color.textDim));
        unit.setTextSize(10f);
        unit.setGravity(Gravity.END);
        kcalColumn.addView(unit);

        ImageView trash = new ImageView(this);
        LinearLayout.LayoutParams trashParams = new LinearLayout.LayoutParams(dp(34), dp(34));
        trashParams.leftMargin = dp(2);
        trash.setLayoutParams(trashParams);
        trash.setImageResource(R.drawable.ic_trash);
        trash.setColorFilter(color(R.color.textDim));
        trash.setPadding(dp(8), dp(8), dp(8), dp(8));
        trash.setContentDescription("Eliminar comida");
        trash.setOnClickListener(v -> confirmDelete(meal, index));
        row.addView(trash);

        row.setOnClickListener(v -> showMealDetail(meal, index));

        row.setOnLongClickListener(v -> {
            confirmDelete(meal, index);
            return true;
        });

        return row;
    }

    /** Detalle de una comida guardada, con atajo para corregir el resultado. */
    private void showMealDetail(JSONObject meal, int index) {
        MealSheet sheet = new MealSheet(this, meal, goalKcal, goalProtein, goalFiber,
                goalSugar, goalSodium, () -> correctMeal(meal, index));
        sheet.show();
    }

    /** Vuelve a abrir la revisión con los datos de una comida ya guardada. */
    private void correctMeal(JSONObject meal, int index) {
        Food food = new Food();
        food.name = meal.optString("name", "Comida");
        food.portion = meal.optDouble("portion", 0);
        food.kcal = meal.optDouble("kcal", 0);
        food.protein = meal.optDouble("protein", 0);
        food.carbs = meal.optDouble("carbs", 0);
        food.fats = meal.optDouble("fats", 0);
        food.fiber = meal.optDouble("fiber", 0);
        food.sugar = meal.optDouble("sugar", 0);
        food.sodium = meal.optDouble("sodium", 0);
        food.confidence = meal.optString("confidence", "");
        food.photoPath = meal.optString("photo", "");

        JSONArray ingredients = meal.optJSONArray("ingredients");
        if (ingredients != null) {
            for (int i = 0; i < ingredients.length(); i++) {
                JSONObject item = ingredients.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                Ingredient ingredient = new Ingredient();
                ingredient.name = item.optString("name", "Alimento");
                ingredient.grams = item.optInt("grams", 0);
                ingredient.kcal = item.optDouble("calories", 0);
                food.ingredients.add(ingredient);
            }
        }
        JSONArray assumptions = meal.optJSONArray("assumptions");
        if (assumptions != null) {
            for (int i = 0; i < assumptions.length(); i++) {
                food.assumptions.add(assumptions.optString(i, ""));
            }
        }

        correctingIndex = index;
        showReview(food);
    }

    private void confirmDelete(JSONObject meal, int index) {
        String name = meal.optString("name", "esta comida");
        double kcal = meal.optDouble("kcal", 0);
        String message = "¿Eliminar \"" + name + "\"?";
        if (kcal > 0) {
            message += "\nSe descuentan " + fmt(kcal) + " kcal de tu día.";
        }
        new AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    String photo = meal.optString("photo", "");
                    meals.remove(index);
                    saveDay();
                    Images.deleteFile(photo);
                    renderAll();
                    refreshProfile();
                    if (meals.length() == 0 || name.equals(notesTitle.getText().toString())) {
                        notesTitle.setText("Análisis");
                        notesText.setText("Tocá el botón + y sacá una foto: te digo las calorías, "
                                + "los macros y los ingredientes al instante.");
                        notesCard.setVisibility(View.GONE);
                        statusText.setText("");
                    }
                    toast("Comida eliminada");
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void buildWeekStrip() {
        LinearLayout strip = findViewById(R.id.weekStrip);
        strip.removeAllViews();

        String[] letters = { "D", "L", "M", "M", "J", "V", "S" };
        Calendar today = Calendar.getInstance();
        int offset = today.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;
        strip.setWeightSum(7f);

        for (int i = 0; i < 7; i++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_MONTH, i - offset);

            LinearLayout cell = new LinearLayout(this);
            LinearLayout.LayoutParams cellParams =
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            cell.setLayoutParams(cellParams);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);

            boolean isToday = i == offset;
            int dayIndex = day.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;

            TextView letter = new TextView(this);
            letter.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            letter.setGravity(Gravity.CENTER);
            letter.setText(letters[dayIndex]);
            letter.setTextSize(10f);
            letter.setTextColor(color(isToday ? R.color.textPrimary : R.color.textDim));
            letter.setTypeface(Typeface.DEFAULT, isToday ? Typeface.BOLD : Typeface.NORMAL);
            cell.addView(letter);

            FrameLayout slot = new FrameLayout(this);
            LinearLayout.LayoutParams slotParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
            slotParams.topMargin = dp(6);
            slot.setLayoutParams(slotParams);
            if (isToday) {
                slot.setBackgroundResource(R.drawable.bg_day);
            }

            FrameLayout circle = new FrameLayout(this);
            circle.setLayoutParams(new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER));
            if (isToday) {
                circle.setBackgroundResource(R.drawable.circle_white);
            } else {
                double kcal = days.kcal(day);
                int len = days.load(day).length();
                if (len == 0) {
                    circle.setBackgroundResource(R.drawable.circle_dashed);
                } else if (kcal - goalKcal <= 100) {
                    circle.setBackgroundResource(R.drawable.ring_good);
                } else if (kcal - goalKcal <= 199) {
                    circle.setBackgroundResource(R.drawable.ring_warn);
                } else {
                    circle.setBackgroundResource(R.drawable.ring_bad);
                }
            }

            TextView number = new TextView(this);
            number.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            number.setGravity(Gravity.CENTER);
            number.setText(String.valueOf(day.get(Calendar.DAY_OF_MONTH)));
            number.setTextSize(13f);
            number.setTextColor(isToday ? 0xFF111014 : 0xFFE8E4EF);
            number.setTypeface(Typeface.DEFAULT, isToday ? Typeface.BOLD : Typeface.NORMAL);
            circle.addView(number);
            slot.addView(circle);
            cell.addView(slot);

            strip.addView(cell);
        }
    }

    private void buildDots() {
        dots.removeAllViews();
        for (int i = 0; i < pager.getChildCount(); i++) {
            final int target = i;
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(6), dp(6));
            params.setMargins(dp(4), 0, dp(4), 0);
            dot.setLayoutParams(params);
            dot.setBackgroundResource(i == 0 ? R.drawable.dot_on : R.drawable.dot_off);
            dot.setOnClickListener(v -> {
                int index = pager.getDisplayedChild();
                if (target == index) {
                    return;
                }
                applyPageAnimation(target > index);
                pager.setDisplayedChild(target);
                updateDots(target);
            });
            dots.addView(dot);
        }
    }

    private void updateDots(int index) {
        for (int i = 0; i < dots.getChildCount(); i++) {
            dots.getChildAt(i).setBackgroundResource(
                    i == index ? R.drawable.dot_on : R.drawable.dot_off);
        }
    }

    /**
     * Sobre el carrusel solo se detectan toques (para alternar consumido/restante);
     * el deslizamiento se captura en {@link #dispatchTouchEvent} para que funcione
     * en toda la pantalla de inicio y no solo arriba de la tarjeta.
     */
    private void setupSwipe() {
        pager.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pagerDownX = event.getX();
                    pagerDownY = event.getY();
                    pagerDownTime = event.getEventTime();
                    return true;
                case MotionEvent.ACTION_UP:
                    float dx = event.getX() - pagerDownX;
                    float dy = event.getY() - pagerDownY;
                    if (Math.abs(dx) < dp(10) && Math.abs(dy) < dp(10)
                            && event.getEventTime() - pagerDownTime < 350
                            && pager.getDisplayedChild() <= 1) {
                        // Un toque sobre las tarjetas alterna entre consumido y restante.
                        toggleConsumed();
                    }
                    return true;
                default:
                    return true;
            }
        });
    }

    /**
     * Deslizar de izquierda a derecha (o al revés) en cualquier parte de la
     * pantalla de inicio cambia la página del carrusel.
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                swipeDownX = ev.getX();
                swipeDownY = ev.getY();
                swipeConsumed = false;
                break;
            case MotionEvent.ACTION_MOVE:
                if (!swipeConsumed) {
                    float dx = ev.getX() - swipeDownX;
                    float dy = ev.getY() - swipeDownY;
                    if (Math.abs(dx) > dp(52) && Math.abs(dx) > Math.abs(dy) * 1.6f) {
                        swipeConsumed = true;
                        changePage(dx < 0 ? 1 : -1);
                        MotionEvent cancel = MotionEvent.obtain(ev);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        return true;
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (swipeConsumed) {
                    swipeConsumed = false;
                    return true;
                }
                break;
            default:
                break;
        }
        if (swipeConsumed) {
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }

    private void changePage(int delta) {
        int index = pager.getDisplayedChild();
        int next = Math.max(0, Math.min(pager.getChildCount() - 1, index + delta));
        if (next != index) {
            applyPageAnimation(next > index);
            pager.setDisplayedChild(next);
            updateDots(next);
        }
    }

    /** Animación de deslizamiento acorde a la dirección de la página. */
    private void applyPageAnimation(boolean forward) {
        pager.setInAnimation(this, forward ? R.anim.page_in_right : R.anim.page_in_left);
        pager.setOutAnimation(this, forward ? R.anim.page_out_left : R.anim.page_out_right);
    }

    private void showAddChooser() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_food);

        dialog.findViewById(R.id.rowCamera).setOnClickListener(v -> {
            dialog.dismiss();
            takePhoto();
        });
        dialog.findViewById(R.id.rowGallery).setOnClickListener(v -> {
            dialog.dismiss();
            openGallery();
        });
        dialog.findViewById(R.id.rowBarcode).setOnClickListener(v -> {
            dialog.dismiss();
            scanBarcode();
        });
        dialog.findViewById(R.id.cancelButton).setOnClickListener(v -> dialog.dismiss());

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams params = window.getAttributes();
            params.dimAmount = 0.7f;
            window.setAttributes(params);
            window.setGravity(Gravity.BOTTOM);
        }

        dialog.setOnShowListener(d -> {
            Window shown = dialog.getWindow();
            if (shown != null) {
                shown.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.WRAP_CONTENT);
            }
        });

        dialog.show();
    }

    /** Abre la cámara que lee códigos de barras. */
    private void scanBarcode() {
        startActivityForResult(new Intent(this, BarcodeActivity.class), REQ_BARCODE);
    }

    private void lookupBarcode(String code) {
        AlertDialog loading = new AlertDialog.Builder(this)
                .setMessage("Buscando producto…")
                .setCancelable(false)
                .create();
        loading.show();
        executor.execute(() -> {
            Product product = ProductLookup.find(code);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                loading.dismiss();
                if (product == null) {
                    showBarcodeNotFound(code);
                } else {
                    showBarcodeProduct(product);
                }
            });
        });
    }

    private void showBarcodeProduct(Product product) {
        BarcodeSheet sheet = new BarcodeSheet(this, product, (item, grams) -> {
            double factor = grams / 100;
            Food food = new Food();
            food.name = item.brand.isEmpty() ? item.name : item.name + " · " + item.brand;
            food.portion = grams;
            food.kcal = item.kcal100 * factor;
            food.protein = item.protein100 * factor;
            food.carbs = item.carbs100 * factor;
            food.fats = item.fats100 * factor;
            food.fiber = item.fiber100 * factor;
            food.sugar = item.sugar100 * factor;
            food.sodium = item.sodium100 * factor;
            food.confidence = "alta";
            food.ingredientCount = 1;
            food.ingredients.add(new Ingredient(item.name,
                    (int) Math.round(grams), food.kcal));
            applyFood(food);
        });
        sheet.show();
    }

    private void showBarcodeNotFound(String code) {
        new AlertDialog.Builder(this)
                .setTitle("No encontramos ese producto")
                .setMessage("El código " + code + " no está en Open Food Facts. "
                        + "Podés cargarlo a mano o sacarle una foto.")
                .setPositiveButton("Cargar a mano", (dialog, which) -> showReview(new Food()))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        if (homeScreen != null && homeScreen.getVisibility() != View.VISIBLE) {
            showScreen(SCREEN_HOME);
            return;
        }
        if (pager != null && pager.getDisplayedChild() != 0) {
            applyPageAnimation(false);
            pager.setDisplayedChild(0);
            updateDots(0);
            return;
        }
        super.onBackPressed();
    }

    private void showScreen(int screen) {
        homeScreen.setVisibility(screen == SCREEN_HOME ? View.VISIBLE : View.GONE);
        progressScreen.setVisibility(screen == SCREEN_PROGRESS ? View.VISIBLE : View.GONE);
        profileScreen.setVisibility(screen == SCREEN_PROFILE ? View.VISIBLE : View.GONE);
        fab.setVisibility(screen == SCREEN_HOME ? View.VISIBLE : View.GONE);

        setNavActive(R.id.navHome, R.id.navHomeIcon, R.id.navHomeLabel, screen == SCREEN_HOME);
        setNavActive(R.id.navProgress, R.id.navProgressIcon, R.id.navProgressLabel,
                screen == SCREEN_PROGRESS);
        setNavActive(R.id.navProfile, R.id.navProfileIcon, R.id.navProfileLabel,
                screen == SCREEN_PROFILE);

        if (screen == SCREEN_PROFILE) {
            refreshProfile();
        } else if (screen == SCREEN_PROGRESS) {
            refreshProgress();
        }
    }

    private void setNavActive(int containerId, int iconId, int labelId, boolean active) {
        View container = findViewById(containerId);
        container.setBackgroundResource(active ? R.drawable.bg_nav_pill : 0);
        TextView label = findViewById(labelId);
        label.setTextColor(color(active ? R.color.textPrimary : R.color.textDim));
        findViewById(iconId).setAlpha(active ? 1f : 0.45f);
    }

    private void refreshAccountHeader() {
        JSONObject account = Accounts.find(this, userId);
        String name = account == null ? "" : account.optString("name", "");
        accountAvatar.setText(Accounts.initial(name));
    }

    private void refreshProfile() {
        JSONObject account = Accounts.find(this, userId);
        String name = account == null ? "" : account.optString("name", "");
        profileName.setText(name);
        profileAvatar.setText(Accounts.initial(name));
        String email = account == null ? "" : account.optString("email", "");
        profileEmail.setText(email.isEmpty() ? "Cuenta local" : email);
        long created = account == null ? 0 : account.optLong("created", 0);
        profileSince.setText(created == 0 ? ""
                : "En CalFree desde el " + new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        .format(new Date(created)));
        profileStreak.setText(String.valueOf(computeStreak()));
        profileDays.setText(String.valueOf(days.countDays()));
        profileMeals.setText(String.valueOf(days.countMeals()));

        goalKcalText.setText((int) goalKcal + " kcal");
        goalMacrosText.setText("Proteína " + (int) goalProtein + " g · Carbos "
                + (int) goalCarbs + " g · Grasas " + (int) goalFats + " g");
        JSONObject planProfile = Goals.loadProfile(this, userId);
        if (planProfile == null) {
            goalWeightText.setText("Tocá para completar tus datos y personalizar la meta");
        } else {
            goalWeightText.setText("Peso: " + fmt(planProfile.optDouble("weight", 0))
                    + " kg · Tocá para actualizar");
        }
    }

    // ------------------------------------------------------------ plan / peso

    private static final int REQ_EDIT_PLAN = 51;
    private static final int REQ_BARCODE = 52;

    private void openPlanEditor() {
        Intent intent = new Intent(this, OnboardingActivity.class);
        intent.putExtra("mode", "edit");
        startActivityForResult(intent, REQ_EDIT_PLAN);
    }

    /** Pesar hoy: actualiza el peso y recalcula las metas al instante. */
    private void showWeighDialog() {
        JSONObject profile = Goals.loadProfile(this, userId);
        if (profile == null) {
            openPlanEditor();
            return;
        }
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(24);
        container.setPadding(pad, dp(18), pad, dp(4));

        TextView message = new TextView(this);
        message.setText("¿Cuánto pesás hoy? Con tu peso nuevo se recalculan tus metas.");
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
                .setTitle("Actualizar peso")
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
                    loadGoals();
                    renderAll();
                    refreshProfile();
                    if (goals != null) {
                        toast("Metas recalculadas: " + (int) goals.optDouble("kcal", 0) + " kcal");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Recordatorio cada 7 días: repaso del progreso y actualización de peso. */
    private void maybeCheckIn() {
        if (!Goals.needsCheckIn(this, userId)) {
            return;
        }
        new android.os.Handler(android.os.Looper.getMainLooper())
                .postDelayed(this::showCheckIn, 1200);
    }

    private void showCheckIn() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        double[] week = Goals.weekSummary(this, userId, prefs);
        JSONObject profile = Goals.loadProfile(this, userId);
        if (profile == null) {
            return;
        }
        JSONArray history = Goals.weightHistory(this, userId);
        double firstWeight = history.length() > 0
                && history.optJSONObject(0) != null
                ? history.optJSONObject(0).optDouble("kg", 0) : profile.optDouble("weight", 0);
        double nowWeight = profile.optDouble("weight", 0);
        double delta = nowWeight - firstWeight;

        StringBuilder message = new StringBuilder();
        if (week[1] == 0) {
            message.append("Esta semana no registraste comidas: subí tus fotos con el botón + para ver tu progreso.");
        } else {
            message.append("Promedio de los últimos 7 días: ")
                    .append((int) week[0]).append(" kcal (tu meta: ").append((int) goalKcal).append(" kcal).\n\n");
            if (week[0] <= goalKcal) {
                message.append("Vas bien: por debajo de tu meta. ");
            } else {
                message.append("Por encima de tu meta, ojo con los extras. ");
            }
        }
        message.append("\nPeso actual: ").append(fmt(nowWeight)).append(" kg");
        if (Math.abs(delta) > 0.05) {
            message.append(" (").append(delta > 0 ? "+" : "").append(fmt(delta))
                    .append(" kg desde el inicio)");
        }
        message.append("\n\n¿Actualizás tu peso? Así ajusto tus metas para la próxima semana.");

        new AlertDialog.Builder(this)
                .setTitle("Repaso semanal")
                .setMessage(message.toString())
                .setPositiveButton("Actualizar peso", (dialog, which) -> {
                    Goals.markCheckIn(this, userId);
                    showWeighDialog();
                })
                .setNegativeButton("Después", (dialog, which) ->
                        Goals.markCheckIn(this, userId))
                .show();
    }

    private void openWeightHistory() {
        startActivity(new Intent(this, WeightHistoryActivity.class));
    }

    private void showRemindersInfo() {
        long last = prefs.getLong("checkin_" + userId, 0);
        int days = last == 0 ? 0
                : (int) ((System.currentTimeMillis() - last) / (24L * 60L * 60L * 1000L));
        int left = Math.max(0, 7 - days);

        String message = "Cada 7 días te muestro un repaso con tu promedio de calorías y te pido "
                + "el peso nuevo para recalcular tus metas.\n\n"
                + (last == 0
                        ? "Todavía no hiciste tu primer repaso."
                        : "Último repaso: hace " + days + (days == 1 ? " día" : " días")
                                + ". Próximo en " + left + (left == 1 ? " día" : " días") + ".")
                + "\n\nNo usamos notificaciones: el repaso aparece dentro de la app.";

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(24), dp(20), dp(24), dp(6));

        TextView title = new TextView(this);
        title.setText("Recordatorios de seguimiento");
        title.setTextSize(18f);
        title.setTextColor(color(R.color.textPrimary));
        title.setTypeface(Typeface.DEFAULT_BOLD);
        container.addView(title);

        TextView body = new TextView(this);
        body.setText(message);
        body.setTextSize(13f);
        body.setTextColor(color(R.color.textMuted));
        body.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = dp(10);
        body.setLayoutParams(bodyParams);
        container.addView(body);

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(container)
                .setPositiveButton("Cerrar", null)
                .create();

        container.addView(actionRow(R.drawable.ic_bell, "Hacer el repaso ahora", () -> {
            dialog.dismiss();
            showCheckIn();
        }));

        container.addView(actionRow(R.drawable.ic_refresh, "Reiniciar el conteo de 7 días", () -> {
            Goals.markCheckIn(this, userId);
            dialog.dismiss();
            toast("Conteo reiniciado: el próximo repaso es en 7 días");
        }));

        dialog.show();
    }

    private View actionRow(int iconRes, String text, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.card_soft);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(10);
        row.setLayoutParams(params);

        android.widget.ImageView icon = new android.widget.ImageView(this);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(19), dp(19));
        iconParams.setMarginEnd(dp(14));
        icon.setLayoutParams(iconParams);
        icon.setImageResource(iconRes);
        icon.setColorFilter(color(R.color.textPrimary));
        row.addView(icon);

        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(14f);
        label.setTextColor(color(R.color.textPrimary));
        row.addView(label);

        row.setOnClickListener(v -> action.run());
        return row;
    }

    private void showRingColors() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(24), dp(14), dp(24), dp(4));

        String[][] rows = {
                { String.valueOf(color(R.color.good)), "Justo en la meta (hasta 100 kcal de más)" },
                { String.valueOf(color(R.color.warn)), "Un poco pasado (100 a 199 kcal de más)" },
                { String.valueOf(color(R.color.bad)), "Muy pasado (200 kcal o más)" },
                { String.valueOf(color(R.color.track)), "Sin comidas registradas" },
        };

        for (String[] row : rows) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lineParams.topMargin = dp(12);
            line.setLayoutParams(lineParams);

            View dot = new View(this);
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(16), dp(16));
            dotParams.setMarginEnd(dp(14));
            dot.setLayoutParams(dotParams);
            android.graphics.drawable.GradientDrawable shape =
                    new android.graphics.drawable.GradientDrawable();
            shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setColor(0x00000000);
            shape.setStroke(dp(2), Integer.parseInt(row[0]));
            dot.setBackground(shape);
            line.addView(dot);

            TextView text = new TextView(this);
            text.setText(row[1]);
            text.setTextSize(14f);
            text.setTextColor(color(R.color.textPrimary));
            line.addView(text);

            container.addView(line);
        }

        TextView noteTitle = new TextView(this);
        noteTitle.setText("Así se pintan los días en la tira semanal");
        noteTitle.setTextSize(15f);
        noteTitle.setTextColor(color(R.color.textPrimary));
        noteTitle.setTypeface(Typeface.DEFAULT_BOLD);

        container.addView(noteTitle, 0);

        new AlertDialog.Builder(this)
                .setView(container)
                .setPositiveButton("Entendido", null)
                .show();
    }

    private void refreshProgress() {
        progressBars.removeAllViews();
        String[] letters = { "D", "L", "M", "M", "J", "V", "S" };
        Calendar today = Calendar.getInstance();
        int offset = today.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;

        double totalKcal = 0;
        int daysWithFood = 0;
        int totalMeals = 0;

        for (int i = 0; i < 7; i++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_MONTH, i - offset);

            JSONArray dayMeals = days.load(day);

            double kcal = 0;
            for (int j = 0; j < dayMeals.length(); j++) {
                JSONObject meal = dayMeals.optJSONObject(j);
                if (meal != null) {
                    kcal += meal.optDouble("kcal", 0);
                }
            }

            totalMeals += dayMeals.length();
            if (dayMeals.length() > 0) {
                daysWithFood++;
                totalKcal += kcal;
            }

            progressBars.addView(buildBar(
                    kcal, letters[day.get(Calendar.DAY_OF_WEEK) - 1], i == offset));
        }

        progressSubtitle.setText("Esta semana: " + fmt(totalKcal) + " de "
                + fmt(goalKcal * 7) + " kcal");
        TextView emptyChart = findViewById(R.id.progressEmpty);
        if (emptyChart != null) {
            emptyChart.setVisibility(totalMeals == 0 ? View.VISIBLE : View.GONE);
        }
        TextView goalLabel = findViewById(R.id.progressGoalLabel);
        if (goalLabel != null) {
            goalLabel.setText("meta " + fmt(goalKcal));
        }
        progressAverage.setText(daysWithFood == 0 ? "0" : fmt(totalKcal / daysWithFood));
        progressTotalMeals.setText(String.valueOf(totalMeals));

        progressStreak.setText(String.valueOf(computeStreak()));

        if (progressWeekDots != null) {
            progressWeekDots.removeAllViews();
        }

        int onTarget = 0;
        for (int i = 0; i < 7; i++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_MONTH, i - offset);

            JSONArray dayMeals = days.load(day);
            double kcal = days.kcal(day);

            int dotColor;
            if (dayMeals.length() == 0) {
                dotColor = color(R.color.track);
            } else if (kcal - goalKcal <= 100) {
                dotColor = color(R.color.good);
                onTarget++;
            } else if (kcal - goalKcal <= 199) {
                dotColor = color(R.color.warn);
            } else {
                dotColor = color(R.color.bad);
            }

            View dot = new View(this);
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(9), dp(9));
            dotParams.setMargins(dp(3), 0, dp(3), 0);
            dot.setLayoutParams(dotParams);
            android.graphics.drawable.GradientDrawable shape =
                    new android.graphics.drawable.GradientDrawable();
            shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setColor(dotColor);
            dot.setBackground(shape);
            if (progressWeekDots != null) {
                progressWeekDots.addView(dot);
            }
        }

        if (progressBadges != null) {
            progressBadges.setText(String.valueOf(onTarget));
        }
    }

    private View buildBar(double kcal, String letter, boolean isToday) {
        LinearLayout column = new LinearLayout(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        column.setLayoutParams(params);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);

        TextView value = new TextView(this);
        value.setText(kcal <= 0 ? "" : fmt(kcal));
        value.setTextSize(9f);
        value.setTextColor(color(R.color.textDim));
        column.addView(value);

        View bar = new View(this);
        int height = kcal <= 0 ? dp(4)
                : Math.max(dp(8),
                        Math.round((float) (Math.min(kcal, goalKcal) / goalKcal) * dp(118)));
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(dp(22), height);
        barParams.topMargin = dp(5);
        barParams.bottomMargin = dp(8);
        bar.setLayoutParams(barParams);
        bar.setBackgroundResource(kcal <= 0 ? R.drawable.bar_off : R.drawable.bar_on);
        if (!isToday && kcal > 0) {
            bar.setAlpha(0.55f);
        }
        column.addView(bar);

        TextView label = new TextView(this);
        label.setText(letter);
        label.setTextSize(10f);
        label.setTextColor(color(isToday ? R.color.textPrimary : R.color.textDim));
        label.setTypeface(Typeface.DEFAULT, isToday ? Typeface.BOLD : Typeface.NORMAL);
        column.addView(label);
        return column;
    }

    private void confirmResetDay() {
        new AlertDialog.Builder(this)
                .setMessage("¿Borrar las comidas de hoy?")
                .setPositiveButton("Reiniciar", (dialog, which) -> {
                    for (int i = 0; i < meals.length(); i++) {
                        JSONObject meal = meals.optJSONObject(i);
                        if (meal != null) {
                            Images.deleteFile(meal.optString("photo", ""));
                        }
                    }
                    meals = new JSONArray();
                    saveDay();
                    renderAll();
                    notesTitle.setText("Análisis");
                    notesText.setText("Tocá el botón + y sacá una foto: te digo las calorías, los macros y los ingredientes al instante.");
                    notesCard.setVisibility(View.GONE);
                    statusText.setText("");
                    refreshProfile();
                    toast("Día reiniciado");
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setMessage("¿Salir de tu cuenta?")
                .setPositiveButton("Salir", (dialog, which) -> openLogin())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void confirmDeleteAccount() {
        JSONObject account = Accounts.find(this, userId);
        String name = account == null ? "esta cuenta" : account.optString("name");
        new AlertDialog.Builder(this)
                .setMessage("¿Borrar \"" + name + "\"? Se pierden todas sus comidas.")
                .setPositiveButton("Borrar", (dialog, which) -> {
                    Accounts.delete(this, userId);
                    openLogin();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void openLogin() {
        Accounts.logout(this);
        try {
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut();
        } catch (Throwable ignored) {
        }
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean isDebuggable() {
        return (getApplicationInfo().flags
                & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    private String resolveKey() {
        String stored = prefs.getString("key", "").trim();
        if (!stored.isEmpty()) {
            return stored;
        }
        return Secrets.GEMINI_KEY.trim();
    }

    private String model() {
        String value = prefs.getString("model", DEFAULT_MODEL).trim();
        return value.isEmpty() ? DEFAULT_MODEL : value;
    }

    private void takePhoto() {
        Intent intent = new Intent(this, CameraActivity.class);
        intent.putExtra(CameraActivity.EXTRA_COUNT, photoSheet.count());
        startActivityForResult(intent, REQ_CAMERA);
    }

    private void openGallery() {
        photoSheet.setFromCamera(false);
        Intent intent;
        if (Build.VERSION.SDK_INT >= 33) {
            intent = new Intent(MediaStore.ACTION_PICK_IMAGES);
            intent.setType("image/*");
            intent.putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, 3);
        } else {
            intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }
        try {
            startActivityForResult(intent, REQ_GALLERY);
        } catch (Exception e) {
            // Último recurso: selector clásico de una sola foto.
            Intent fallback = new Intent(Intent.ACTION_PICK,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            fallback.setType("image/*");
            try {
                startActivityForResult(fallback, REQ_GALLERY);
            } catch (Exception ignored) {
                toast("No se pudo abrir la galería");
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_EDIT_PLAN) {
            if (resultCode == RESULT_OK) {
                loadGoals();
                renderAll();
                refreshProfile();
                toast("Plan actualizado");
            }
            return;
        }
        if (requestCode == REQ_BARCODE) {
            if (resultCode == RESULT_OK && data != null) {
                String code = data.getStringExtra(BarcodeActivity.EXTRA_CODE);
                if (code != null && !code.isEmpty()) {
                    lookupBarcode(code);
                }
            }
            return;
        }
        if (resultCode != RESULT_OK) {
            if ((requestCode == REQ_CAMERA || requestCode == REQ_GALLERY)
                    && !photoSheet.isEmpty()) {
                photoSheet.show();
            }
            return;
        }
        if (requestCode == REQ_CAMERA && data != null) {
            photoSheet.setFromCamera(true);
            String path = data.getStringExtra(CameraActivity.EXTRA_PATH);
            if (path != null) {
                photoSheet.add(Uri.fromFile(new File(path)));
                return;
            }
        } else if (requestCode == REQ_GALLERY && data != null) {
            photoSheet.setFromCamera(false);
            List<Uri> picked = new ArrayList<>();
            android.content.ClipData clip = data.getClipData();
            if (clip != null) {
                for (int i = 0; i < clip.getItemCount(); i++) {
                    Uri item = clip.getItemAt(i).getUri();
                    if (item != null && !picked.contains(item)) {
                        picked.add(item);
                    }
                }
            } else if (data.getData() != null) {
                picked.add(data.getData());
            }
            photoSheet.addAll(picked);
            return;
        }
        if (!photoSheet.isEmpty()) {
            photoSheet.show();
        } else {
            toast("No se recibió ninguna imagen");
        }
    }

    private void analyze(List<Uri> photos) {
        String key = resolveKey();
        if (key.isEmpty()) {
            toast("Falta la API key");
            return;
        }
        if (photos == null || photos.isEmpty()) {
            toast("Elegí al menos una foto");
            return;
        }

        correctingIndex = -1;
        applyPageAnimation(false);
        pager.setDisplayedChild(0);
        updateDots(0);
        notesTitle.setText("Analizando…");
        notesText.setText(photos.size() == 1
                ? "Identificando la comida y estimando la porción."
                : "Analizando " + photos.size() + " fotos de la misma comida.");
        notesCard.setVisibility(View.VISIBLE);
        statusText.setText("Analizando…");

        final String apiKey = key;
        final String modelName = model();
        final List<Uri> shots = new ArrayList<>(photos);

        startProcessing(Images.thumb(getContentResolver(), shots.get(0)));

        executor.execute(() -> {
            try {
                Log.i("CalFree", "Analizando " + shots.size() + " foto(s)");
                GeminiClient client = new GeminiClient(apiKey, modelName);
                List<String> encoded = new ArrayList<>();
                for (Uri uri : shots) {
                    encoded.add(Images.encode(getContentResolver(), uri));
                }
                Food food = client.analyzePhotos(encoded);
                food.photoPath = Images.saveMealPhoto(MainActivity.this,
                        getContentResolver(), shots.get(0));
                Log.i("CalFree", "OK modelo=" + client.usedModel() + " kcal=" + food.kcal
                        + " foto=" + (food.photoPath.isEmpty() ? "no" : "sí"));
                runOnUiThread(() -> showReview(food));
            } catch (Exception e) {
                Log.e("CalFree", "Error al analizar", e);
                runOnUiThread(() -> {
                    finishProcessing();
                    notesTitle.setText("Error");
                    notesText.setText(describe(e));
                    statusText.setText("Sin resultado");
                });
            }
        });
    }

    /** Lista enumerada de alimentos detectados, editable antes de calcular. */
    private void showReview(Food food) {
        finishProcessing();
        if (food.ingredients.isEmpty() && food.portion > 0) {
            Ingredient only = new Ingredient();
            only.name = food.name;
            only.grams = (int) Math.round(food.portion);
            food.ingredients.add(only);
        }
        ReviewSheet sheet = new ReviewSheet(this, food, new ReviewSheet.Listener() {
            @Override
            public void onApply(Food result) {
                applyFood(result);
            }

            @Override
            public void onRecalculate(List<String> foods, String photoPath) {
                recalculate(foods, photoPath);
            }

            @Override
            public void onCancel() {
                // Solo se borra la foto si era una comida nueva; al corregir se conserva.
                if (correctingIndex < 0) {
                    Images.deleteFile(food.photoPath);
                }
                correctingIndex = -1;
            }
        });
        sheet.show();
    }
    /** Recalcula con la lista editada (sin fotos) usando el mismo esquema. */
    private void recalculate(List<String> foods, String photoPath) {
        final boolean wasCorrecting = correctingIndex >= 0;
        String key = resolveKey();
        if (key.isEmpty()) {
            // Sin resultado la foto no se va a asociar a ninguna comida.
            if (!wasCorrecting) {
                Images.deleteFile(photoPath);
            }
            correctingIndex = -1;
            toast("Falta la API key");
            return;
        }

        notesTitle.setText("Calculando…");
        notesText.setText("Calculando calorías con la lista ajustada.");
        notesCard.setVisibility(View.VISIBLE);
        statusText.setText("Calculando…");

        final String apiKey = key;
        final String modelName = model();
        final List<String> list = new ArrayList<>(foods);

        executor.execute(() -> {
            try {
                GeminiClient client = new GeminiClient(apiKey, modelName);
                Food food = client.analyzeFoods(list);
                food.photoPath = photoPath == null ? "" : photoPath;
                Log.i("CalFree", "OK recalculado kcal=" + food.kcal);
                runOnUiThread(() -> applyFood(food));
            } catch (Exception e) {
                Log.e("CalFree", "Error al recalcular", e);
                if (!wasCorrecting) {
                    Images.deleteFile(photoPath);
                }
                runOnUiThread(() -> {
                    correctingIndex = -1;
                    notesTitle.setText("Error");
                    notesText.setText(describe(e));
                    statusText.setText("Sin resultado");
                });
            }
        });
    }

    private void applyFood(Food food) {
        JSONObject meal = new JSONObject();
        try {
            meal.put("name", food.name);
            meal.put("portion", food.portion);
            meal.put("kcal", food.kcal);
            meal.put("protein", food.protein);
            meal.put("carbs", food.carbs);
            meal.put("fats", food.fats);
            meal.put("fiber", food.fiber);
            meal.put("sugar", food.sugar);
            meal.put("sodium", food.sodium);
            meal.put("confidence", food.confidence);
            meal.put("photo", food.photoPath == null ? "" : food.photoPath);
            JSONArray assumptions = new JSONArray();
            for (String item : food.assumptions) {
                assumptions.put(item);
            }
            meal.put("assumptions", assumptions);
            JSONArray ingredients = new JSONArray();
            for (Ingredient item : food.ingredients) {
                ingredients.put(new JSONObject()
                        .put("name", item.name)
                        .put("grams", item.grams)
                        .put("calories", item.kcal));
            }
            meal.put("ingredients", ingredients);
        } catch (Exception ignored) {
        }
        try {
            if (correctingIndex >= 0 && correctingIndex < meals.length()) {
                meals.put(correctingIndex, meal);
            } else {
                meals.put(meal);
            }
        } catch (Exception ignored) {
        }
        correctingIndex = -1;
        saveDay();
        renderAll();

        notesTitle.setText(food.name);
        StringBuilder notes = new StringBuilder();
        notes.append("Porción estimada: ").append(fmt(food.portion)).append(" g");
        notes.append("  ·  ").append(fmt(food.kcal)).append(" kcal");
        if (!food.confidence.isEmpty()) {
            notes.append("  ·  confianza ").append(food.confidence);
        }
        if (!food.ingredients.isEmpty()) {
            notes.append("\n\nAlimentos:");
            int index = 1;
            for (Ingredient item : food.ingredients) {
                notes.append("\n").append(index++).append(". ").append(item.name);
                if (item.grams > 0) {
                    notes.append(" · ").append(item.grams).append(" g");
                }
                if (item.kcal > 0) {
                    notes.append(" · ").append(fmt(item.kcal)).append(" kcal");
                }
            }
        }
        if (!food.assumptions.isEmpty()) {
            notes.append("\n\nSupuestos:");
            for (String item : food.assumptions) {
                notes.append("\n• ").append(item);
            }
        }
        notesText.setText(notes.toString());

        statusText.setText(food.ingredientCount + " ingredientes · confianza "
                + (food.confidence.isEmpty() ? "media" : food.confidence));
        toast("Comida agregada");
    }

    private static String describe(Exception e) {
        String message = e.getMessage();
        return message == null || message.isEmpty() ? e.getClass().getSimpleName() : message;
    }

    private static String fmt(double value) {
        if (value == Math.floor(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(Math.round(value * 10) / 10.0);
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
