package com.cypherstudio.companion;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final int CAMERA_PERMISSION = 7;
    private PreviewView previewView;
    private TextView status;
    private Button cameraButton;
    private boolean cameraRunning = false;
    private volatile byte[] latestJpeg;
    private volatile boolean serverRunning = false;
    private ServerSocket serverSocket;
    private ExecutorService cameraExecutor;
    private Thread serverThread;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setBackgroundColor(0xFF101318);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24,32,24,24);
        root.setBackgroundColor(0xFF101318);

        TextView title = new TextView(this);
        title.setText("CYPHER STUDIO");
        title.setTextColor(0xFF55D6BE);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1,-2));

        TextView subtitle = new TextView(this);
        subtitle.setText("ANDROID CAMERA COMPANION");
        subtitle.setTextColor(0xFFCCCCCC);
        subtitle.setTextSize(12);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0,8,0,18);
        root.addView(subtitle);

        previewView = new PreviewView(this);
        previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        previewView.setBackgroundColor(0xFF000000);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1,0,1);
        previewParams.bottomMargin = 18;
        root.addView(previewView, previewParams);

        status = new TextView(this);
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(14);
        status.setPadding(0,0,0,16);
        root.addView(status);

        cameraButton = new Button(this);
        cameraButton.setText("START CAMERA + STREAM");
        root.addView(cameraButton, new LinearLayout.LayoutParams(-1,-2));
        cameraButton.setOnClickListener(v -> {
            if (cameraRunning) stopCamera();
            else requestOrStartCamera();
        });

        TextView note = new TextView(this);
        note.setText("Keep this app open. Connect your PC to this phone's hotspot, then connect from CYPHER STUDIO using the IP address above.");
        note.setTextColor(0xFFCCCCCC);
        note.setTextSize(12);
        note.setPadding(0,14,0,0);
        root.addView(note);
        setContentView(root);
        updateStatus();

        cameraExecutor = Executors.newSingleThreadExecutor();
        cameraButton.setEnabled(false);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            cameraButton.setEnabled(true);
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION);
        }
        startServer();
    }

    private void updateStatus() {
        status.setText("Phone IP: " + getIp() + "\nCamera: " + (cameraRunning ? "running" : "stopped")
                + "\nPC stream: " + (serverRunning ? "ready on port 8080" : "starting"));
    }

    private void requestOrStartCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION);
            return;
        }
        startCamera();
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());
                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new android.util.Size(640, 480))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(cameraExecutor, image -> {
                    try {
                        byte[] jpeg = imageToJpeg(image);
                        if (jpeg != null) latestJpeg = jpeg;
                    } catch (Exception ignored) {
                    } finally {
                        image.close();
                    }
                });
                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis);
                cameraRunning = true;
                cameraButton.setText("STOP CAMERA + STREAM");
                updateStatus();
            } catch (Exception e) {
                status.setText("Camera error: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private byte[] imageToJpeg(ImageProxy image) {
        ImageProxy.PlaneProxy[] planes = image.getPlanes();
        ByteBuffer yBuffer = planes[0].getBuffer();
        ByteBuffer uBuffer = planes[1].getBuffer();
        ByteBuffer vBuffer = planes[2].getBuffer();
        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();
        byte[] nv21 = new byte[ySize + uSize + vSize];
        yBuffer.get(nv21, 0, ySize);
        byte[] u = new byte[uSize];
        byte[] v = new byte[vSize];
        uBuffer.get(u);
        vBuffer.get(v);
        int pos = ySize;
        int chromaWidth = image.getWidth() / 2;
        int chromaHeight = image.getHeight() / 2;
        int uRow = planes[1].getRowStride(), vRow = planes[2].getRowStride();
        int uPixel = planes[1].getPixelStride(), vPixel = planes[2].getPixelStride();
        for (int row=0; row<chromaHeight; row++) {
            for (int col=0; col<chromaWidth; col++) {
                int vi = row*vRow + col*vPixel;
                int ui = row*uRow + col*uPixel;
                if (vi < v.length && ui < u.length) {
                    nv21[pos++] = v[vi];
                    nv21[pos++] = u[ui];
                }
            }
        }
        YuvImage yuv = new YuvImage(nv21, ImageFormat.NV21, image.getWidth(), image.getHeight(), null);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuv.compressToJpeg(new Rect(0,0,image.getWidth(),image.getHeight()), 65, out);
        return out.toByteArray();
    }

    private void startServer() {
        serverThread = new Thread(() -> {
            try (ServerSocket server = new ServerSocket(8080)) {
                serverSocket = server;
                serverRunning = true;
                runOnUiThread(this::updateStatus);
                while (serverRunning) {
                    try (Socket client = server.accept()) {
                        client.setSoTimeout(10000);
                        OutputStream out = client.getOutputStream();
                        String headers = "HTTP/1.1 200 OK\r\n"
                                + "Connection: close\r\n"
                                + "Cache-Control: no-cache\r\n"
                                + "Content-Type: multipart/x-mixed-replace; boundary=frame\r\n\r\n";
                        out.write(headers.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                        out.flush();
                        while (serverRunning && !client.isClosed()) {
                            byte[] frame = latestJpeg;
                            if (frame == null) {
                                try { Thread.sleep(100); } catch (InterruptedException e) { break; }
                                continue;
                            }
                            out.write("--frame\r\nContent-Type: image/jpeg\r\nContent-Length: ".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                            out.write(Integer.toString(frame.length).getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                            out.write("\r\n\r\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                            out.write(frame);
                            out.write("\r\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                            out.flush();
                            try { Thread.sleep(100); } catch (InterruptedException e) { break; }
                        }
                    } catch (Exception ignored) {}
                }
            } catch (Exception e) {
                serverRunning = false;
                runOnUiThread(this::updateStatus);
            }
        }, "Cypher-MJPEG-Server");
        serverThread.start();
    }

    private void stopCamera() {
        try {
            ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
            future.addListener(() -> { try { future.get().unbindAll(); } catch (Exception ignored) {} },
                    ContextCompat.getMainExecutor(this));
        } catch (Exception ignored) {}
        cameraRunning = false;
        latestJpeg = null;
        cameraButton.setText("START CAMERA + STREAM");
        updateStatus();
    }

    @Override public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            cameraButton.setEnabled(true);
            startCamera();
        } else if (requestCode == CAMERA_PERMISSION) {
            status.setText("Camera permission denied. Enable it in Android Settings.");
        }
    }

    private String getIp() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (java.net.InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (!a.isLoopbackAddress() && a instanceof Inet4Address) {
                        String ip = a.getHostAddress();
                        if (ip.startsWith("10.") || ip.startsWith("192.168.") || ip.startsWith("172.")) return ip;
                    }
                }
            }
        } catch (Exception ignored) {}
        return "Not available";
    }

    @Override protected void onDestroy() {
        serverRunning = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) {}
        if (cameraExecutor != null) cameraExecutor.shutdown();
        super.onDestroy();
    }
}
