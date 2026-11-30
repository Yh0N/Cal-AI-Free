package com.jhon1.calfree.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.jhon1.calfree.R;
import com.jhon1.calfree.model.Product;

/** Hoja con el producto escaneado: muestra sus valores y pide los gramos. */
public final class BarcodeSheet {

    public interface Listener {
        void onAdd(Product product, double grams);
    }

    private final Activity activity;
    private final Product product;
    private final Listener listener;
    private Dialog dialog;
    private EditText gramsInput;
    private TextView preview;

    public BarcodeSheet(Activity activity, Product product, Listener listener) {
        this.activity = activity;
        this.product = product;
        this.listener = listener;
    }

    public void show() {
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_barcode);

        TextView name = dialog.findViewById(R.id.barcodeName);
        TextView brand = dialog.findViewById(R.id.barcodeBrand);
        TextView per100 = dialog.findViewById(R.id.barcodePer100);
        gramsInput = dialog.findViewById(R.id.barcodeGrams);
        preview = dialog.findViewById(R.id.barcodePreview);

        name.setText(product.name);
        if (product.brand.isEmpty()) {
            brand.setVisibility(View.GONE);
        } else {
            brand.setText(product.brand);
        }
        per100.setText("Por 100 g: " + fmt(product.kcal100) + " kcal · P "
                + fmt(product.protein100) + " g · C " + fmt(product.carbs100)
                + " g · G " + fmt(product.fats100) + " g");

        double serving = product.serving > 0 ? product.serving : 100;
        gramsInput.setText(fmt(serving));
        gramsInput.setSelection(gramsInput.getText().length());
        updatePreview();

        gramsInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        dialog.findViewById(R.id.barcodeAdd).setOnClickListener(v -> {
            double grams = grams();
            if (grams < 1 || grams > 5000) {
                Toast.makeText(activity, "Cantidad inválida", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            listener.onAdd(product, grams);
        });
        dialog.findViewById(R.id.barcodeCancel).setOnClickListener(v -> dialog.dismiss());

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

    private void updatePreview() {
        double grams = grams();
        if (grams <= 0) {
            preview.setText("Ingresá los gramos para ver las calorías");
            return;
        }
        double factor = grams / 100;
        preview.setText(fmt(product.kcal100 * factor) + " kcal · P "
                + fmt(product.protein100 * factor) + " g · C "
                + fmt(product.carbs100 * factor) + " g · G "
                + fmt(product.fats100 * factor) + " g");
    }

    private double grams() {
        String raw = gramsInput.getText().toString().trim().replace(",", ".");
        try {
            return Double.parseDouble(raw);
        } catch (Exception e) {
            return 0;
        }
    }

    private static String fmt(double value) {
        if (value == Math.floor(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(Math.round(value * 10) / 10.0);
    }
}
