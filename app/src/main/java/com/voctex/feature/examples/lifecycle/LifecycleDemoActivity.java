package com.voctex.feature.examples.lifecycle;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.voctex.R;

public class LifecycleDemoActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_life);
    }
}
