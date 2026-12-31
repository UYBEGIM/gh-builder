package com.alive.checkin;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private EditText etHours;
    private CheckBox cbGuard;
    private CheckBox cbAutoSend;
    private TextView textTip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_settings);
            etHours = (EditText) findViewById(R.id.etHours);
            cbGuard = (CheckBox) findViewById(R.id.cbGuard);
            cbAutoSend = (CheckBox) findViewById(R.id.cbAutoSend);
            textTip = (TextView) findViewById(R.id.textTip);
            Button btnSave = (Button) findViewById(R.id.btnSave);
            Button btnBack = (Button) findViewById(R.id.btnBack);

            if (etHours != null) {
                etHours.setInputType(InputType.TYPE_CLASS_NUMBER);
                etHours.setSingleLine(true);
            }
            if (textTip != null) {
                textTip.setText(getString(R.string.settings_tip));
            }

            load();

            if (btnSave != null) {
                btnSave.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            save();
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
            if (btnBack != null) {
                btnBack.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            finish();
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        } catch (Throwable ignored) {
        }
    }

    private void load() {
        try {
            int hours = Prefs.getTimeoutHours(this);
            if (hours <= 0) {
                hours = 12;
            }
            if (etHours != null) {
                etHours.setText(String.valueOf(hours));
            }
            if (cbGuard != null) {
                cbGuard.setChecked(Prefs.isGuardEnabled(this));
            }
            if (cbAutoSend != null) {
                cbAutoSend.setChecked(Prefs.isAutoSendAlert(this));
            }
        } catch (Throwable ignored) {
        }
    }

    private void save() {
        try {
            int hours = 12;
            if (etHours != null) {
                String text = etHours.getText().toString().trim();
                try {
                    hours = Integer.parseInt(text);
                } catch (Throwable t) {
                    hours = -1;
                }
            }
            if (hours < 1 || hours > 168) {
                toast(getString(R.string.settings_hours_invalid));
                return;
            }
            Prefs.setTimeoutHours(this, hours);

            boolean guardOn = cbGuard != null && cbGuard.isChecked();
            boolean autoSend = cbAutoSend != null && cbAutoSend.isChecked();
            Prefs.setGuardEnabled(this, guardOn);
            Prefs.setAutoSendAlert(this, autoSend);

            if (guardOn) {
                Guard.schedule(this);
            } else {
                Guard.cancel(this);
                Notifier.cancelResident(this);
                Notifier.cancelAlert(this);
            }
            Guard.checkNow(getApplicationContext());
            toast(getString(R.string.settings_saved));
        } catch (Throwable ignored) {
        }
    }

    private void toast(String text) {
        try {
            Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }
}