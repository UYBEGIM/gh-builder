package com.wd.grzy;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);

            bindCopyRow(R.id.rowMail, R.string.contact_mail_value);
            bindCopyRow(R.id.rowPhone, R.string.contact_phone_value);
            bindCopyRow(R.id.rowLocation, R.string.contact_location_value);
        } catch (Throwable ignored) {
        }
    }

    private void bindCopyRow(int rowId, final int textResId) {
        try {
            View row = findViewById(rowId);
            if (row == null) {
                return;
            }
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        String value = getString(textResId);
                        copyToClipboard(value);
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private void copyToClipboard(String value) {
        try {
            if (value == null || value.length() == 0) {
                return;
            }
            ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (manager != null) {
                manager.setPrimaryClip(ClipData.newPlainText("profile", value));
            }
            Toast.makeText(this, getString(R.string.copied, value), Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }
}