package com.dealabs.landchat.activities;

import android.os.Bundle;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.dealabs.landchat.R;

public class ImageViewerActivity extends AppCompatActivity {
    private float scaleFactor = 1.0f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_viewer);

        ImageView iv = findViewById(R.id.ivFullImage);
        String path = getIntent().getStringExtra("media_path");
        if (path != null) {
            Glide.with(this).load(path).into(iv);
        }

        ScaleGestureDetector detector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector d) {
                scaleFactor = Math.max(1.0f, Math.min(4.0f, scaleFactor * d.getScaleFactor()));
                iv.setScaleX(scaleFactor);
                iv.setScaleY(scaleFactor);
                return true;
            }
        });
        iv.setOnTouchListener((v, e) -> {
            detector.onTouchEvent(e);
            return true;
        });

        findViewById(R.id.btnCloseImageViewer).setOnClickListener(v -> finish());
    }
}
