package com.cypherstudio.companion;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.concurrent.ExecutionException;

public class MainActivity extends AppCompatActivity {
    private static final int CAMERA_PERMISSION = 7;
    private PreviewView previewView;
    private TextView status;
    private Button cameraButton;
    private boolean cameraRunning = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setBackgroundColor(Color.rgb(16,19,24));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24,32,24,24);
        root.setBackgroundColor(Color.rgb(16,19,24));

        TextView title = new TextView(this);
        title.setText("CYPHER STUDIO");
        title.setTextColor(Color.rgb(85,214,190));
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1,-2));

        TextView subtitle = new TextView(this);
        subtitle.setText("ANDROID CAMERA COMPANION");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(12);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0,8,0,18);
        root.addView(subtitle);

        previewView = new PreviewView(this);
        previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        previewView.setBackgroundColor(Color.BLACK);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1,0,1);
        previewParams.bottomMargin = 18;
        root.addView(previewView, previewParams);

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(14);
        status.setText("Phone IP: " + getIp() + "\nCamera: stopped\nStreaming to PC: not available yet");
        status.setPadding(0,0,0,16);
        root.addView(status);

        cameraButton = new Button(this);
        cameraButton.setText("START CAMERA PREVIEW");
        root.addView(cameraButton, new LinearLayout.LayoutParams(-1,-2));
        cameraButton.setOnClickListener(v -> {
            if (cameraRunning) stopCamera();
            else requestOrStartCamera();
        });

        TextView note = new TextView(this);
        note.setText("Keep your phone and PC on the same Wi-Fi network. Wireless video streaming and remote control are the next development step.");
        note.setTextColor(Color.LTGRAY);
        note.setTextSize(12);
        note.setPadding(0,14,0,0);
        root.addView(note);
        setContentView(root);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            cameraButton.setEnabled(true);
        } else {
            cameraButton.setEnabled(false);
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION);
        }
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
                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview);
                cameraRunning = true;
                cameraButton.setText("STOP CAMERA PREVIEW");
                status.setText("Phone IP: " + getIp() + "\nCamera: running\nStreaming to PC: not available yet");
            } catch (ExecutionException | InterruptedException e) {
                status.setText("Camera could not start: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void stopCamera() {
        try {
            ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
            future.addListener(() -> {
                try { future.get().unbindAll(); } catch (Exception ignored) {}
            }, ContextCompat.getMainExecutor(this));
        } catch (Exception ignored) {}
        cameraRunning = false;
        cameraButton.setText("START CAMERA PREVIEW");
        status.setText("Phone IP: " + getIp() + "\nCamera: stopped\nStreaming to PC: not available yet");
    }

    @Override public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            cameraButton.setEnabled(true);
            startCamera();
        } else if (requestCode == CAMERA_PERMISSION) {
            status.setText("Camera permission denied. Enable it in Android Settings to use the preview.");
        }
    }

    private String getIp() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces()))
                for (java.net.InetAddress a : Collections.list(ni.getInetAddresses()))
                    if (!a.isLoopbackAddress() && a instanceof Inet4Address) return a.getHostAddress();
        } catch (Exception ignored) {}
        return "Not available";
    }
}
