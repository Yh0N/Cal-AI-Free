package com.jhon1.calfree;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CameraActivity extends Activity implements TextureView.SurfaceTextureListener {

    public static final String EXTRA_PATH = "path";
    /** Fotos que ya estaban elegidas antes de abrir la cámara. */
    public static final String EXTRA_COUNT = "count";

    private static final String TAG = "CalFreeCam";
    private static final int REQ_PERMISSION = 10;

    private TextureView textureView;
    private View shutter;
    private View flipButton;
    private CameraManager cameraManager;
    private CameraDevice cameraDevice;
    private CameraCaptureSession captureSession;
    private ImageReader imageReader;
    private String cameraId;
    private int lensFacing = CameraCharacteristics.LENS_FACING_BACK;
    private Size previewSize;
    private Size captureSize;
    private HandlerThread backgroundThread;
    private Handler backgroundHandler;
    private boolean capturing;
    private boolean flipAvailable;
    private int frameCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera);

        textureView = findViewById(R.id.preview);
        shutter = findViewById(R.id.shutter);
        flipButton = findViewById(R.id.flip);
        cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);

        textureView.setSurfaceTextureListener(this);
        shutter.setOnClickListener(v -> takePicture());
        findViewById(R.id.close).setOnClickListener(v -> finish());

        TextView counter = findViewById(R.id.camCount);
        int already = getIntent().getIntExtra(EXTRA_COUNT, 0);
        counter.setText(Math.min(already + 1, 3) + "/3");
        flipButton.setOnClickListener(v -> {
            if (!flipAvailable) {
                return;
            }
            lensFacing = lensFacing == CameraCharacteristics.LENS_FACING_BACK
                    ? CameraCharacteristics.LENS_FACING_FRONT
                    : CameraCharacteristics.LENS_FACING_BACK;
            closeCamera();
            if (textureView.isAvailable()) {
                openCamera();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        startBackgroundThread();
        if (textureView.isAvailable()) {
            if (hasPermission()) {
                openCamera();
            } else {
                requestPermissions(new String[] { Manifest.permission.CAMERA }, REQ_PERMISSION);
            }
        }
    }

    @Override
    protected void onPause() {
        closeCamera();
        stopBackgroundThread();
        super.onPause();
    }

    private boolean hasPermission() {
        return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_PERMISSION) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Necesito la cámara para analizar la comida",
                        Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
        Log.i(TAG, "superficie disponible " + width + "x" + height);
        if (hasPermission()) {
            if (cameraDevice == null) {
                openCamera();
            } else {
                startPreview();
            }
        } else {
            requestPermissions(new String[] { Manifest.permission.CAMERA }, REQ_PERMISSION);
        }
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
        Log.i(TAG, "superficie redimensionada " + width + "x" + height);
        configureTransform(width, height);
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture surface) {
        frameCount++;
        if (frameCount == 1 || frameCount % 60 == 0) {
            Log.i(TAG, "frames=" + frameCount);
        }
    }

    private void startBackgroundThread() {
        backgroundThread = new HandlerThread("camera");
        backgroundThread.start();
        backgroundHandler = new Handler(backgroundThread.getLooper());
    }

    private void stopBackgroundThread() {
        if (backgroundThread != null) {
            backgroundThread.quitSafely();
            try {
                backgroundThread.join();
            } catch (InterruptedException ignored) {
            }
            backgroundThread = null;
            backgroundHandler = null;
        }
    }

    private String pickCameraId() throws CameraAccessException {
        String fallback = null;
        List<Integer> facings = new ArrayList<>();
        for (String id : cameraManager.getCameraIdList()) {
            CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(id);
            Integer facing = characteristics.get(CameraCharacteristics.LENS_FACING);
            if (facing != null) {
                facings.add(facing);
            }
            if (facing != null && facing == lensFacing) {
                return id;
            }
            if (fallback == null && (facing == null || facing == CameraCharacteristics.LENS_FACING_BACK)) {
                fallback = id;
            }
        }
        flipAvailable = facings.contains(CameraCharacteristics.LENS_FACING_BACK)
                && facings.contains(CameraCharacteristics.LENS_FACING_FRONT);
        flipButton.setVisibility(flipAvailable ? View.VISIBLE : View.GONE);
        return fallback;
    }

    private void openCamera() {
        if (cameraDevice != null || backgroundHandler == null) {
            return;
        }
        try {
            cameraId = pickCameraId();
            if (cameraId == null) {
                toast("No encontré una cámara disponible");
                finish();
                return;
            }

            CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(cameraId);
            StreamConfigurationMap map =
                    characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map == null) {
                toast("La cámara no está disponible");
                finish();
                return;
            }

            previewSize = choosePreviewSize(map.getOutputSizes(SurfaceTexture.class));
            captureSize = chooseCaptureSize(map.getOutputSizes(ImageFormat.JPEG), previewSize);
            Log.i(TAG, "cámara=" + cameraId + " preview=" + previewSize + " captura=" + captureSize
                    + " sensor=" + characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION)
                    + " facing=" + lensFacing);
            if (previewSize == null || captureSize == null) {
                toast("La cámara no soporta el formato esperado");
                finish();
                return;
            }

            imageReader = ImageReader.newInstance(
                    captureSize.getWidth(), captureSize.getHeight(), ImageFormat.JPEG, 2);
            imageReader.setOnImageAvailableListener(this::onJpegReady, backgroundHandler);

            if (!hasPermission()) {
                return;
            }

            cameraManager.openCamera(cameraId, new CameraDevice.StateCallback() {
                @Override
                public void onOpened(CameraDevice camera) {
                    cameraDevice = camera;
                    startPreview();
                }

                @Override
                public void onDisconnected(CameraDevice camera) {
                    camera.close();
                    cameraDevice = null;
                }

                @Override
                public void onError(CameraDevice camera, int error) {
                    camera.close();
                    cameraDevice = null;
                    runOnUiThread(() -> {
                        toast("Error de cámara (" + error + ")");
                        finish();
                    });
                }
            }, backgroundHandler);
        } catch (SecurityException e) {
            toast("Falta el permiso de cámara");
            finish();
        } catch (CameraAccessException e) {
            toast("No pude abrir la cámara: " + e.getMessage());
            finish();
        }
    }

    private Size choosePreviewSize(Size[] sizes) {
        if (sizes == null) {
            return null;
        }
        Size best = null;
        for (Size size : sizes) {
            int w = size.getWidth();
            int h = size.getHeight();
            if (w > 1920 || h > 1080) {
                continue;
            }
            if (Math.abs((double) w / h - 16.0 / 9.0) > 0.02) {
                continue;
            }
            if (best == null || w * h > best.getWidth() * best.getHeight()) {
                best = size;
            }
        }
        if (best != null) {
            return best;
        }
        for (Size size : sizes) {
            if (size.getWidth() > 1920 || size.getHeight() > 1080) {
                continue;
            }
            if (best == null
                    || size.getWidth() * size.getHeight() > best.getWidth() * best.getHeight()) {
                best = size;
            }
        }
        if (best == null) {
            for (Size size : sizes) {
                if (best == null
                        || size.getWidth() * size.getHeight() > best.getWidth() * best.getHeight()) {
                    best = size;
                }
            }
        }
        return best;
    }

    private Size chooseCaptureSize(Size[] sizes, Size preview) {
        if (sizes == null) {
            return null;
        }
        double ratio = preview == null ? 16.0 / 9.0
                : (double) preview.getWidth() / preview.getHeight();
        Size best = null;
        for (Size size : sizes) {
            int w = size.getWidth();
            if (w > 1920) {
                continue;
            }
            if (Math.abs((double) w / size.getHeight() - ratio) > 0.02) {
                continue;
            }
            if (best == null || w * size.getHeight() > best.getWidth() * best.getHeight()) {
                best = size;
            }
        }
        if (best == null) {
            return chooseCaptureSize(sizes);
        }
        return best;
    }

    private Size chooseCaptureSize(Size[] sizes) {
        if (sizes == null) {
            return null;
        }
        Size best = null;
        for (Size size : sizes) {
            if (size.getWidth() > 1920) {
                continue;
            }
            if (best == null
                    || size.getWidth() * size.getHeight() > best.getWidth() * best.getHeight()) {
                best = size;
            }
        }
        if (best == null) {
            best = sizes[0];
        }
        return best;
    }

    private void startPreview() {
        try {
            SurfaceTexture texture = textureView.getSurfaceTexture();
            if (texture == null || previewSize == null || imageReader == null) {
                return;
            }
            texture.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());
            Surface previewSurface = new Surface(texture);

            CaptureRequest.Builder builder =
                    cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            builder.addTarget(previewSurface);
            builder.set(CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            builder.set(CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON);

            cameraDevice.createCaptureSession(
                    Arrays.asList(previewSurface, imageReader.getSurface()),
                    new CameraCaptureSession.StateCallback() {
                        @Override
                        public void onConfigured(CameraCaptureSession session) {
                            if (cameraDevice == null) {
                                return;
                            }
                            captureSession = session;
                            try {
                                session.setRepeatingRequest(builder.build(), null, backgroundHandler);
                                Log.i(TAG, "vista previa andando");
                            } catch (CameraAccessException e) {
                                Log.e(TAG, "no pude repetir la vista previa", e);
                            }
                        }

                        @Override
                        public void onConfigureFailed(CameraCaptureSession session) {
                            Log.e(TAG, "falló la configuración de la sesión");
                            runOnUiThread(() -> toast("No pude iniciar la vista previa"));
                        }
                    },
                    backgroundHandler);

            configureTransform(textureView.getWidth(), textureView.getHeight());
        } catch (CameraAccessException e) {
            toast("Error al abrir la vista previa");
        }
    }

    private void takePicture() {
        if (cameraDevice == null || captureSession == null || capturing) {
            Log.w(TAG, "shutter ignorado device=" + cameraDevice + " session=" + captureSession
                    + " capturing=" + capturing);
            return;
        }
        try {
            capturing = true;
            Log.i(TAG, "sacando foto");
            CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(cameraId);
            int sensorOrientation =
                    characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);

            CaptureRequest.Builder builder =
                    cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            builder.addTarget(imageReader.getSurface());
            builder.set(CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            builder.set(CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON);
            builder.set(CaptureRequest.JPEG_ORIENTATION,
                    jpegOrientation(sensorOrientation));

            captureSession.capture(builder.build(), null, backgroundHandler);
        } catch (CameraAccessException e) {
            capturing = false;
            Log.e(TAG, "no pude capturar", e);
            toast("No pude sacar la foto");
        }
    }

    private int jpegOrientation(int sensorOrientation) {
        int degrees = 0;
        switch (getWindowManager().getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90:
                degrees = 90;
                break;
            case Surface.ROTATION_180:
                degrees = 180;
                break;
            case Surface.ROTATION_270:
                degrees = 270;
                break;
            default:
                degrees = 0;
                break;
        }
        if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            return (sensorOrientation + degrees) % 360;
        }
        return (sensorOrientation - degrees + 360) % 360;
    }

    private void onJpegReady(ImageReader reader) {
        Image image = null;
        try {
            image = reader.acquireLatestImage();
            if (image == null) {
                return;
            }
            ByteBuffer buffer = image.getPlanes()[0].getBuffer();
            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);

            File file = new File(getCacheDir(), "cam_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(bytes);
            }
            Log.i(TAG, "foto guardada " + file.getAbsolutePath() + " " + bytes.length + " bytes");

            runOnUiThread(() -> {
                Intent data = new Intent();
                data.putExtra(EXTRA_PATH, file.getAbsolutePath());
                setResult(RESULT_OK, data);
                finish();
            });
        } catch (Exception e) {
            Log.e(TAG, "no pude guardar la foto", e);
            runOnUiThread(() -> toast("No pude guardar la foto"));
        } finally {
            if (image != null) {
                image.close();
            }
            capturing = false;
        }
    }

    private void configureTransform(int viewWidth, int viewHeight) {
        if (previewSize == null || viewWidth == 0 || viewHeight == 0) {
            return;
        }
        // El TextureView ya aplica la orientación del sensor (gira el buffer), pero no
        // compensa la rotación de la pantalla ni el estiramiento por diferencia de
        // relación de aspecto. Acá deshacemos ese estiramiento, escalamos parejo
        // (recorte centrado, sin deformar) y compensamos la rotación de pantalla.
        int sensorOrientation = sensorOrientation();
        int displayDegrees = displayRotationDegrees();
        int sign = lensFacing == CameraCharacteristics.LENS_FACING_FRONT ? 1 : -1;
        boolean rotationRequired =
                ((sensorOrientation - displayDegrees * sign + 360) % 360) % 180 != 0;

        float scaleX;
        float scaleY;
        if (sensorOrientation == 0) {
            scaleX = rotationRequired
                    ? viewWidth / (float) previewSize.getWidth()
                    : viewWidth / (float) previewSize.getHeight();
            scaleY = rotationRequired
                    ? viewHeight / (float) previewSize.getHeight()
                    : viewHeight / (float) previewSize.getWidth();
        } else {
            scaleX = rotationRequired
                    ? viewWidth / (float) previewSize.getHeight()
                    : viewWidth / (float) previewSize.getWidth();
            scaleY = rotationRequired
                    ? viewHeight / (float) previewSize.getWidth()
                    : viewHeight / (float) previewSize.getHeight();
        }
        float finalScale = Math.max(scaleX, scaleY);
        float centerX = viewWidth / 2f;
        float centerY = viewHeight / 2f;

        Matrix matrix = new Matrix();
        matrix.setScale(1f / scaleX * finalScale, 1f / scaleY * finalScale, centerX, centerY);
        matrix.postRotate(-displayDegrees, centerX, centerY);
        if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            matrix.postScale(-1f, 1f, centerX, centerY);
        }
        textureView.setTransform(matrix);
        Log.i(TAG, "transform " + viewWidth + "x" + viewHeight + " preview=" + previewSize
                + " sensor=" + sensorOrientation + " display=" + displayDegrees
                + " giro=" + rotationRequired + " escala=" + (1f / scaleX * finalScale)
                + "x" + (1f / scaleY * finalScale));
    }

    private int sensorOrientation() {
        int sensorOrientation = 90;
        try {
            if (cameraId != null) {
                CameraCharacteristics characteristics =
                        cameraManager.getCameraCharacteristics(cameraId);
                Integer value = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
                if (value != null) {
                    sensorOrientation = value;
                }
            }
        } catch (CameraAccessException ignored) {
        }
        return sensorOrientation;
    }

    private int displayRotationDegrees() {
        switch (getWindowManager().getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90:
                return 90;
            case Surface.ROTATION_180:
                return 180;
            case Surface.ROTATION_270:
                return 270;
            default:
                return 0;
        }
    }

    private void closeCamera() {
        if (captureSession != null) {
            captureSession.close();
            captureSession = null;
        }
        if (cameraDevice != null) {
            cameraDevice.close();
            cameraDevice = null;
        }
        if (imageReader != null) {
            imageReader.close();
            imageReader = null;
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
