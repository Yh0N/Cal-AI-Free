package com.jhon1.calfree;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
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
import android.os.Vibrator;
import android.util.Log;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;
import android.widget.Toast;

import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import java.util.Arrays;

/** Vista previa de la cámara que lee un código de barras y lo devuelve. */
public class BarcodeActivity extends Activity implements TextureView.SurfaceTextureListener {

    public static final String EXTRA_CODE = "code";

    private static final String TAG = "CalFreeScan";
    private static final int REQ_PERMISSION = 12;

    private TextureView textureView;
    private CameraManager cameraManager;
    private CameraDevice cameraDevice;
    private CameraCaptureSession captureSession;
    private ImageReader imageReader;
    private String cameraId;
    private Size previewSize;
    private HandlerThread backgroundThread;
    private Handler backgroundHandler;
    private BarcodeScanner scanner;
    private boolean processing;
    private boolean finished;
    private int frames;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_barcode);

        textureView = findViewById(R.id.barcodePreview);
        cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        textureView.setSurfaceTextureListener(this);
        findViewById(R.id.barcodeClose).setOnClickListener(v -> finish());

        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                        Barcode.FORMAT_CODE_128,
                        Barcode.FORMAT_CODE_39,
                        Barcode.FORMAT_QR_CODE)
                .build();
        scanner = BarcodeScanning.getClient(options);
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

    @Override
    protected void onDestroy() {
        if (scanner != null) {
            scanner.close();
        }
        super.onDestroy();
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
                Toast.makeText(this, "Necesito la cámara para leer el código",
                        Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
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
        configureTransform(width, height);
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture surface) {
    }

    private void startBackgroundThread() {
        backgroundThread = new HandlerThread("barcode");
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

    private String pickBackCamera() throws CameraAccessException {
        for (String id : cameraManager.getCameraIdList()) {
            CameraCharacteristics characteristics = cameraManager.getCameraCharacteristics(id);
            Integer facing = characteristics.get(CameraCharacteristics.LENS_FACING);
            if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                return id;
            }
        }
        String[] ids = cameraManager.getCameraIdList();
        return ids.length > 0 ? ids[0] : null;
    }

    private void openCamera() {
        if (cameraDevice != null || backgroundHandler == null) {
            return;
        }
        try {
            cameraId = pickBackCamera();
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

            previewSize = chooseSize(map.getOutputSizes(SurfaceTexture.class), false);
            Size analysis = chooseSize(map.getOutputSizes(ImageFormat.YUV_420_888), true);
            if (previewSize == null || analysis == null) {
                toast("La cámara no soporta el formato esperado");
                finish();
                return;
            }
            Log.i(TAG, "cámara=" + cameraId + " preview=" + previewSize + " análisis=" + analysis);

            imageReader = ImageReader.newInstance(
                    analysis.getWidth(), analysis.getHeight(), ImageFormat.YUV_420_888, 2);
            imageReader.setOnImageAvailableListener(this::onFrame, backgroundHandler);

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

    /** Elige 16:9 hasta 1280x720 para análisis, y hasta 1920x1080 para la vista previa. */
    private Size chooseSize(Size[] sizes, boolean small) {
        if (sizes == null) {
            return null;
        }
        int maxW = small ? 1280 : 1920;
        int maxH = small ? 720 : 1080;
        Size best = null;
        for (Size size : sizes) {
            int w = size.getWidth();
            int h = size.getHeight();
            if (w > maxW || h > maxH) {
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
            if (size.getWidth() <= maxW && size.getHeight() <= maxH) {
                if (best == null
                        || size.getWidth() * size.getHeight() > best.getWidth() * best.getHeight()) {
                    best = size;
                }
            }
        }
        return best != null ? best : sizes[0];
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
            builder.addTarget(imageReader.getSurface());
            builder.set(CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);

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
                                session.setRepeatingRequest(builder.build(), null,
                                        backgroundHandler);
                                Log.i(TAG, "vista previa andando");
                            } catch (CameraAccessException e) {
                                Log.e(TAG, "no pude repetir la vista previa", e);
                            }
                        }

                        @Override
                        public void onConfigureFailed(CameraCaptureSession session) {
                            runOnUiThread(() -> toast("No pude iniciar la vista previa"));
                        }
                    },
                    backgroundHandler);

            configureTransform(textureView.getWidth(), textureView.getHeight());
        } catch (CameraAccessException e) {
            toast("Error al abrir la vista previa");
        }
    }

    private void onFrame(ImageReader reader) {
        Image image = reader.acquireLatestImage();
        if (image == null) {
            return;
        }
        frames++;
        if (frames == 1 || frames % 120 == 0) {
            Log.i(TAG, "frames=" + frames);
        }
        if (processing || finished) {
            image.close();
            return;
        }
        processing = true;
        try {
            InputImage input = InputImage.fromMediaImage(image, rotationDegrees());
            scanner.process(input)
                    .addOnSuccessListener(barcodes -> {
                        for (Barcode barcode : barcodes) {
                            String value = barcode.getRawValue();
                            if (value != null && !value.trim().isEmpty()) {
                                finishWith(value.trim());
                                return;
                            }
                        }
                    })
                    .addOnCompleteListener(task -> {
                        image.close();
                        processing = false;
                    });
        } catch (Exception e) {
            Log.w(TAG, "no pude procesar el cuadro", e);
            image.close();
            processing = false;
        }
    }

    private void finishWith(String code) {
        if (finished) {
            return;
        }
        finished = true;
        Log.i(TAG, "código leído " + code);
        try {
            Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null) {
                vibrator.vibrate(60);
            }
        } catch (Exception ignored) {
        }
        runOnUiThread(() -> {
            Intent data = new Intent();
            data.putExtra(EXTRA_CODE, code);
            setResult(RESULT_OK, data);
            finish();
        });
    }

    private int rotationDegrees() {
        int sensor = 90;
        try {
            if (cameraId != null) {
                Integer value = cameraManager.getCameraCharacteristics(cameraId)
                        .get(CameraCharacteristics.SENSOR_ORIENTATION);
                if (value != null) {
                    sensor = value;
                }
            }
        } catch (CameraAccessException ignored) {
        }
        return (sensor - displayRotationDegrees() + 360) % 360;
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

    private void configureTransform(int viewWidth, int viewHeight) {
        if (previewSize == null || viewWidth == 0 || viewHeight == 0) {
            return;
        }
        int sensor = 90;
        try {
            if (cameraId != null) {
                Integer value = cameraManager.getCameraCharacteristics(cameraId)
                        .get(CameraCharacteristics.SENSOR_ORIENTATION);
                if (value != null) {
                    sensor = value;
                }
            }
        } catch (CameraAccessException ignored) {
        }
        int displayDegrees = displayRotationDegrees();
        boolean rotationRequired = ((sensor - displayDegrees + 360) % 360) % 180 != 0;

        float scaleX;
        float scaleY;
        if (sensor == 0) {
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
        textureView.setTransform(matrix);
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
