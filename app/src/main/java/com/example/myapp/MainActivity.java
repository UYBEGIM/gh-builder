package com.example.myapp;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_LOCATION = 1001;

    private EditText editCity;
    private Button btnSearch;
    private Button btnLocate;
    private TextView textStatus;
    private TextView textCity;
    private TextView textTime;
    private TextView textTemp;
    private TextView textCondition;
    private TextView textHumidity;
    private TextView textWind;
    private ImageView imgWeather;
    private LinearLayout forecastContainer;

    private LocationHelper locationHelper;
    private boolean locating = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);
            bindViews();
            locationHelper = new LocationHelper(this);
            setupListeners();
        } catch (Throwable t) {
            showError(messageOf(t));
            return;
        }
        try {
            if (hasLocationPermission()) {
                startLocate();
            } else {
                showStatus(getString(R.string.status_hint));
                requestLocationPermission();
            }
        } catch (Throwable t) {
            showError(messageOf(t));
        }
    }

    private void bindViews() {
        editCity = (EditText) findViewById(R.id.editCity);
        btnSearch = (Button) findViewById(R.id.btnSearch);
        btnLocate = (Button) findViewById(R.id.btnLocate);
        textStatus = (TextView) findViewById(R.id.textStatus);
        textCity = (TextView) findViewById(R.id.textCity);
        textTime = (TextView) findViewById(R.id.textTime);
        textTemp = (TextView) findViewById(R.id.textTemp);
        textCondition = (TextView) findViewById(R.id.textCondition);
        textHumidity = (TextView) findViewById(R.id.textHumidity);
        textWind = (TextView) findViewById(R.id.textWind);
        imgWeather = (ImageView) findViewById(R.id.imgWeather);
        forecastContainer = (LinearLayout) findViewById(R.id.forecastContainer);
    }

    private void setupListeners() {
        if (btnSearch != null) {
            btnSearch.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        doSearch();
                    } catch (Throwable t) {
                        showError(messageOf(t));
                    }
                }
            });
        }
        if (btnLocate != null) {
            btnLocate.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        startLocate();
                    } catch (Throwable t) {
                        showError(messageOf(t));
                    }
                }
            });
        }
        if (editCity != null) {
            editCity.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                    try {
                        doSearch();
                    } catch (Throwable t) {
                        showError(messageOf(t));
                    }
                    return true;
                }
            });
        }
    }

    // ===================== 定位相关 =====================

    private boolean hasLocationPermission() {
        try {
            int fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION);
            int coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION);
            return fine == PackageManager.PERMISSION_GRANTED
                    || coarse == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    private void requestLocationPermission() {
        try {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQ_LOCATION);
        } catch (Throwable t) {
            showStatus(getString(R.string.permission_denied));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        try {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        } catch (Throwable ignored) {
        }
        try {
            if (requestCode == REQ_LOCATION) {
                if (hasLocationPermission()) {
                    startLocate();
                } else {
                    showStatus(getString(R.string.permission_denied));
                }
            }
        } catch (Throwable t) {
            showStatus(messageOf(t));
        }
    }

    private void startLocate() {
        try {
            if (!hasLocationPermission()) {
                requestLocationPermission();
                return;
            }
            if (locating) {
                return;
            }
            locating = true;
            setBusy(true);
            showStatus(getString(R.string.status_locating));
            if (locationHelper == null) {
                locationHelper = new LocationHelper(this);
            }
            locationHelper.requestLocation(new LocationHelper.Callback() {
                @Override
                public void onLocation(final double lat, final double lon, boolean fromCache) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                locating = false;
                                showStatus(getString(R.string.status_weather));
                                WeatherApi.fetchByCoords(MainActivity.this, lat, lon, weatherCallback());
                            } catch (Throwable t) {
                                locating = false;
                                showError(messageOf(t));
                            }
                        }
                    });
                }

                @Override
                public void onError(final String message) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                locating = false;
                                String msg = (message == null || message.length() == 0)
                                        ? getString(R.string.unknown_error) : message;
                                showError(getString(R.string.locate_failed_prefix, msg));
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                }
            });
        } catch (Throwable t) {
            locating = false;
            showError(messageOf(t));
        }
    }

    // ===================== 手动搜索 =====================

    private void doSearch() {
        try {
            String city = "";
            if (editCity != null && editCity.getText() != null) {
                city = editCity.getText().toString().trim();
            }
            if (city.length() == 0) {
                showError(getString(R.string.err_city_empty));
                return;
            }
            setBusy(true);
            hideKeyboard();
            showStatus(getString(R.string.status_weather));
            WeatherApi.fetch(city, weatherCallback());
        } catch (Throwable t) {
            showError(messageOf(t));
        }
    }

    private void hideKeyboard() {
        try {
            if (editCity != null) {
                editCity.clearFocus();
            }
        } catch (Throwable ignored) {
        }
    }

    private WeatherApi.Callback weatherCallback() {
        return new WeatherApi.Callback() {
            @Override
            public void onSuccess(final WeatherApi.WeatherData data) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            locating = false;
                            setBusy(false);
                            render(data);
                        } catch (Throwable t) {
                            showError(messageOf(t));
                        }
                    }
                });
            }

            @Override
            public void onError(final String message) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            locating = false;
                            String msg = (message == null || message.length() == 0)
                                    ? getString(R.string.unknown_error) : message;
                            showError(msg);
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        };
    }

    // ===================== 界面状态 =====================

    private void setBusy(boolean busy) {
        try {
            if (btnSearch != null) {
                btnSearch.setEnabled(!busy);
                btnSearch.setText(busy ? getString(R.string.loading_short) : getString(R.string.search));
            }
            if (btnLocate != null) {
                btnLocate.setEnabled(!busy);
            }
        } catch (Throwable ignored) {
        }
    }

    private void showStatus(String message) {
        try {
            if (textStatus == null) {
                return;
            }
            textStatus.setTextColor(getResources().getColor(R.color.textSub));
            textStatus.setText(message == null ? "" : message);
            textStatus.setVisibility(View.VISIBLE);
        } catch (Throwable ignored) {
        }
    }

    private void hideStatus() {
        try {
            if (textStatus != null) {
                textStatus.setVisibility(View.GONE);
            }
        } catch (Throwable ignored) {
        }
    }

    private void showError(String message) {
        try {
            setBusy(false);
            if (textStatus == null) {
                return;
            }
            String msg = (message == null || message.length() == 0)
                    ? getString(R.string.unknown_error) : message;
            textStatus.setTextColor(getResources().getColor(R.color.tempHigh));
            textStatus.setText(getString(R.string.error_prefix, msg));
            textStatus.setVisibility(View.VISIBLE);
        } catch (Throwable ignored) {
        }
    }

    // ===================== 渲染 =====================

    private void render(WeatherApi.WeatherData data) {
        try {
            if (data == null) {
                showError(getString(R.string.unknown_error));
                return;
            }
            hideStatus();
            String cityName = data.city;
            if (cityName == null || cityName.length() == 0) {
                cityName = getString(R.string.current_location);
            }
            if (textCity != null) {
                textCity.setText(cityName);
            }
            if (textTime != null) {
                String t = formatTime(data.time);
                if (t == null || t.length() == 0) {
                    textTime.setVisibility(View.GONE);
                } else {
                    textTime.setVisibility(View.VISIBLE);
                    textTime.setText(getString(R.string.updated_format, t));
                }
            }
            if (textTemp != null) {
                textTemp.setText(getString(R.string.temp_format, fmt1(data.temp)));
            }
            if (textCondition != null) {
                String desc = "";
                try {
                    desc = getString(WeatherApi.codeToTextRes(data.code));
                } catch (Throwable ignored) {
                }
                textCondition.setText(desc);
            }
            if (imgWeather != null) {
                try {
                    imgWeather.setImageResource(WeatherApi.codeToIconRes(data.code));
                } catch (Throwable ignored) {
                }
            }
            if (textHumidity != null) {
                textHumidity.setText(getString(R.string.humidity_value, data.humidity));
            }
            if (textWind != null) {
                textWind.setText(getString(R.string.wind_value, fmt1(data.wind)));
            }
            renderForecast(data.days);
        } catch (Throwable t) {
            showError(messageOf(t));
        }
    }

    private void renderForecast(List<WeatherApi.DayItem> days) {
        try {
            if (forecastContainer == null) {
                return;
            }
            forecastContainer.removeAllViews();
            if (days == null || days.isEmpty()) {
                addEmptyForecast();
                return;
            }
            LayoutInflater inflater = LayoutInflater.from(this);
            int count = Math.min(days.size(), 7);
            int added = 0;
            for (int i = 0; i < count; i++) {
                WeatherApi.DayItem item = days.get(i);
                if (item == null) {
                    continue;
                }
                View row = inflater.inflate(R.layout.item_forecast, forecastContainer, false);
                if (row == null) {
                    continue;
                }
                TextView tvDate = (TextView) row.findViewById(R.id.textDate);
                TextView tvWeek = (TextView) row.findViewById(R.id.textWeek);
                TextView tvDesc = (TextView) row.findViewById(R.id.textForecastDesc);
                TextView tvRange = (TextView) row.findViewById(R.id.textForecastTemp);
                ImageView ivIcon = (ImageView) row.findViewById(R.id.imgForecastIcon);

                if (tvDate != null) {
                    tvDate.setText(formatDate(item.date));
                }
                if (tvWeek != null) {
                    String week = (i == 0) ? getString(R.string.today) : weekdayOf(item.date);
                    tvWeek.setText(week == null ? "" : week);
                }
                if (tvDesc != null) {
                    try {
                        tvDesc.setText(getString(WeatherApi.codeToTextRes(item.code)));
                    } catch (Throwable ignored) {
                    }
                }
                if (tvRange != null) {
                    tvRange.setText(getString(R.string.range_format, fmt1(item.tMin), fmt1(item.tMax)));
                }
                if (ivIcon != null) {
                    try {
                        ivIcon.setImageResource(WeatherApi.codeToIconRes(item.code));
                    } catch (Throwable ignored) {
                    }
                }
                forecastContainer.addView(row);
                added++;
            }
            if (added == 0) {
                addEmptyForecast();
                return;
            }
            View last = forecastContainer.getChildAt(forecastContainer.getChildCount() - 1);
            if (last != null) {
                View divider = last.findViewById(R.id.dividerLine);
                if (divider != null) {
                    divider.setVisibility(View.GONE);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void addEmptyForecast() {
        try {
            if (forecastContainer == null) {
                return;
            }
            TextView tv = new TextView(this);
            tv.setText(getString(R.string.no_forecast));
            tv.setTextColor(getResources().getColor(R.color.textSub));
            tv.setTextSize(13f);
            tv.setGravity(Gravity.CENTER);
            int pad = (int) (16 * getResources().getDisplayMetrics().density);
            tv.setPadding(pad, pad, pad, pad);
            forecastContainer.addView(tv);
        } catch (Throwable ignored) {
        }
    }

    // ===================== 工具方法 =====================

    private String fmt1(double v) {
        try {
            return String.format(Locale.US, "%.1f", v);
        } catch (Throwable t) {
            return "--";
        }
    }

    private String formatDate(String raw) {
        try {
            if (raw == null) {
                return "";
            }
            if (raw.length() >= 10) {
                return raw.substring(5, 7) + "-" + raw.substring(8, 10);
            }
            return raw;
        } catch (Throwable t) {
            return raw == null ? "" : raw;
        }
    }

    private String weekdayOf(String date) {
        try {
            if (date == null || date.length() < 10) {
                return "";
            }
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            f.setLenient(false);
            Date d = f.parse(date);
            if (d == null) {
                return "";
            }
            Calendar c = Calendar.getInstance();
            c.setTime(d);
            String[] names = getResources().getStringArray(R.array.weekdays);
            int idx = c.get(Calendar.DAY_OF_WEEK) - 1;
            if (names != null && idx >= 0 && idx < names.length) {
                return names[idx];
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    private String formatTime(String raw) {
        try {
            if (raw == null) {
                return "";
            }
            String s = raw.replace('T', ' ');
            if (s.length() >= 16) {
                return s.substring(5, 10) + " " + s.substring(11, 16);
            }
            return s;
        } catch (Throwable t) {
            return raw == null ? "" : raw;
        }
    }

    private String messageOf(Throwable t) {
        try {
            if (t == null) {
                return getString(R.string.unknown_error);
            }
            String m = t.getMessage();
            if (m == null || m.length() == 0) {
                m = t.getClass().getSimpleName();
            }
            return m;
        } catch (Throwable ignored) {
            return "未知错误";
        }
    }

    @Override
    protected void onDestroy() {
        try {
            if (locationHelper != null) {
                locationHelper.stop();
            }
        } catch (Throwable ignored) {
        }
        try {
            super.onDestroy();
        } catch (Throwable ignored) {
        }
    }
}