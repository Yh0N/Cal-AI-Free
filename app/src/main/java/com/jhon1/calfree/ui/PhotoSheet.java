package com.jhon1.calfree.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.jhon1.calfree.R;
import com.jhon1.calfree.util.Images;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hoja con las fotos elegidas (hasta 3) para analizar una misma comida.
 * Permite sumar desde cámara o galería, quitar cada foto con la X y analizar.
 */
public final class PhotoSheet {

    public interface Listener {
        void onCameraRequested();

        void onGalleryRequested();

        void onAnalyze(List<Uri> photos);
    }

    private static final int MAX_PHOTOS = 3;

    private final Activity activity;
    private final Listener listener;
    private final List<Uri> photos = new ArrayList<>();
    private Dialog dialog;
    private boolean fromCamera;

    public PhotoSheet(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
    }

    public boolean isEmpty() {
        return photos.isEmpty();
    }

    /** Cuántas fotos hay elegidas ahora. */
    public int count() {
        return photos.size();
    }

    public void clear() {
        photos.clear();
        fromCamera = false;
        dismiss();
    }

    /** La última foto volvió de la cámara (cambia el texto de la hoja). */
    public void setFromCamera(boolean fromCamera) {
        this.fromCamera = fromCamera;
    }

    public void add(Uri uri) {
        addAll(Collections.singletonList(uri));
    }

    public void addAll(List<Uri> uris) {
        int dropped = 0;
        for (Uri uri : uris) {
            if (uri == null) {
                continue;
            }
            if (photos.size() >= MAX_PHOTOS) {
                dropped++;
                continue;
            }
            if (!photos.contains(uri)) {
                photos.add(uri);
            }
        }
        if (dropped > 0) {
            toast("Máximo 3 fotos por comida");
        }
        if (photos.isEmpty()) {
            toast("No se recibió ninguna imagen");
            return;
        }
        show();
    }

    public void show() {
        dismiss();
        if (photos.isEmpty()) {
            return;
        }

        final Dialog sheet = new Dialog(activity);
        sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);
        sheet.setContentView(R.layout.dialog_photos);
        dialog = sheet;

        int[] thumbs = { R.id.photoThumb1, R.id.photoThumb2, R.id.photoThumb3 };
        int[] plus = { R.id.photoPlus1, R.id.photoPlus2, R.id.photoPlus3 };
        int[] remove = { R.id.photoRemove1, R.id.photoRemove2, R.id.photoRemove3 };

        for (int i = 0; i < thumbs.length; i++) {
            ImageView thumb = sheet.findViewById(thumbs[i]);
            View plusView = sheet.findViewById(plus[i]);
            View removeView = sheet.findViewById(remove[i]);
            if (i < photos.size()) {
                Bitmap bmp = Images.thumb(activity.getContentResolver(), photos.get(i));
                if (bmp != null) {
                    thumb.setImageBitmap(bmp);
                    thumb.setVisibility(View.VISIBLE);
                    plusView.setVisibility(View.GONE);
                }
                removeView.setVisibility(View.VISIBLE);
                final int index = i;
                removeView.setOnClickListener(v -> {
                    if (index < photos.size()) {
                        photos.remove(index);
                        show();
                    }
                });
            } else {
                thumb.setImageBitmap(null);
                thumb.setVisibility(View.GONE);
                plusView.setVisibility(View.VISIBLE);
                removeView.setVisibility(View.GONE);
            }
        }

        final int count = photos.size();
        final boolean full = count >= MAX_PHOTOS;
        TextView title = sheet.findViewById(R.id.photosTitle);
        TextView sub = sheet.findViewById(R.id.photosSub);
        if (fromCamera && count > 0) {
            title.setText(count == 1
                    ? "Foto tomada. ¿Agregar otra?"
                    : "Fotos tomadas (" + count + "/3)");
            sub.setText(full
                    ? "Máximo 3 fotos. Ya podés analizar la comida."
                    : "Podés sumar hasta 3 fotos de la misma comida desde la cámara o la galería.");
        } else {
            title.setText("Fotos de la comida (" + count + "/3)");
            sub.setText(full
                    ? "Máximo 3 fotos. Ya podés analizar la comida."
                    : "Hasta 3 fotos: la app las analiza juntas para estimar mejor.");
        }

        View camera = sheet.findViewById(R.id.addCamera);
        View gallery = sheet.findViewById(R.id.addGallery);
        camera.setAlpha(full ? 0.35f : 1f);
        gallery.setAlpha(full ? 0.35f : 1f);
        camera.setOnClickListener(v -> {
            if (!full) {
                dismiss();
                listener.onCameraRequested();
            }
        });
        gallery.setOnClickListener(v -> {
            if (!full) {
                dismiss();
                listener.onGalleryRequested();
            }
        });

        TextView analyze = sheet.findViewById(R.id.analyzeButton);
        analyze.setText(count == 1 ? "Analizar la foto" : "Analizar " + count + " fotos");
        analyze.setAlpha(count == 0 ? 0.4f : 1f);
        analyze.setOnClickListener(v -> {
            if (photos.isEmpty()) {
                return;
            }
            List<Uri> chosen = new ArrayList<>(photos);
            photos.clear();
            fromCamera = false;
            dismiss();
            listener.onAnalyze(chosen);
        });

        sheet.findViewById(R.id.cancelPhotos).setOnClickListener(v -> clear());

        Sheets.styleBottom(sheet);
        sheet.show();
    }

    public void dismiss() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        dialog = null;
    }

    private void toast(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
}
