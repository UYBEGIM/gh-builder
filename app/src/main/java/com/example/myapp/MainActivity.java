package com.example.myapp;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final String KEY_COUNT = "count";

    private int count = 0;
    private TextView textHello;
    private Button btnTap;
    private Button btnReset;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);

            textHello = (TextView) findViewById(R.id.textHello);
            btnTap = (Button) findViewById(R.id.btnTap);
            btnReset = (Button) findViewById(R.id.btnReset);

            if (savedInstanceState != null) {
                try {
                    count = savedInstanceState.getInt(KEY_COUNT, 0);
                } catch (Throwable ignored) {
                    count = 0;
                }
                if (count < 0) {
                    count = 0;
                }
            }

            if (btnTap != null) {
                btnTap.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            count++;
                            refresh();
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }

            if (btnReset != null) {
                btnReset.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            count = 0;
                            refresh();
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }

            refresh();
        } catch (Throwable ignored) {
        }
    }

    private void refresh() {
        try {
            if (textHello != null) {
                if (count <= 0) {
                    textHello.setText(getString(R.string.count_zero));
                } else {
                    textHello.setText(getString(R.string.tap_count, count));
                }
            }
            if (btnReset != null) {
                btnReset.setEnabled(count > 0);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        try {
            if (outState != null) {
                outState.putInt(KEY_COUNT, count);
            }
        } catch (Throwable ignored) {
        }
    }
}