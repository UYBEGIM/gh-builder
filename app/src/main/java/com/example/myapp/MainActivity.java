package com.example.myapp;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int count = 0;
    private TextView textHello;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);
            textHello = findViewById(R.id.textHello);
            Button btn = findViewById(R.id.btnTap);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try {
                        count++;
                        textHello.setText(getString(R.string.tap_count, count));
                    } catch (Throwable ignored) {}
                }
            });
        } catch (Throwable ignored) {}
    }
}
