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

    /** 星期名（避免依赖额外资源，防止资源缺失导致编译失败） */
    private static final String[] WEEK_NAMES = new String[]{
            "周日", "周一", "周二", "周三", "周四", "周五", "周六"
    };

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
                showStatus("点击「定位」自动获取天气，或在上方输入城市名查询");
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
            showStatus("没有授予定位权限，可以手动输入城市名查询");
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
                    showStatus("没有授予定位权限，可以手动输入城市名查询");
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
            showStatus("正在获取当前定位…");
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
                                showStatus("正在获取天气…");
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
                                        ? "未知错误" : message;
                                showError("定位失败：" + msg);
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
                showError("请先输入城市名");
                return;
            }
            setBusy(true);
            hideKeyboard();
            showStatus("正在获取天气…");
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
                                    ? "未知错误" : message;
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
                btnSearch.setText(busy ? "查询中" : "查询");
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
            String msg = (message == null || message.length() == 0) ? "未知错误" : message;
            textStatus.setTextColor(getResources().getColor(R.color.tempHigh));
            textStatus.setText("出错了：" + msg);
            textStatus.setVisibility(View.VISIBLE);
        } catch (Throwable ignored) {
        }
    }

    // ===================== 渲染 =====================

    private void render(WeatherApi.WeatherData data) {
        try {
            if (data == null) {
                showError("没有获取到天气数据");
                return;
            }
            hideStatus();
            String cityName = data.city;
            if (cityName == null || cityName.length() == 0) {
                cityName = "当前位置";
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
                    textTime.setText("更新于 " + t);
                }
            }
            if (textTemp != null) {
                textTemp.setText(fmt1(data.temp) + "°");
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
                textHumidity.setText(data.humidity + "%");
            }
            if (textWind != null) {
                textWind.setText(fmt1(data.wind) + " km/h");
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
                    String week = (i == 0) ? "今天" : weekdayOf(item.date);
                    tvWeek.setText(week == null ? "" : week);
                }
                if (tvDesc != null) {
                    try {
                        tvDesc.setText(getString(WeatherApi.codeToTextRes(item.code)));
                    } catch (Throwable ignored) {
                    }
                }
                if (tvRange != null) {
                    tvRange.setText(fmt1(item.tMin) + "° / " + fmt1(item.tMax) + "°");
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
            // 最后一行不显示分隔线（用 getIdentifier 取 id，避免资源缺失导致编译失败）
            View last = forecastContainer.getChildAt(forecastContainer.getChildCount() - 1);
            if (last != null) {
                int dividerId = 0;
                try {
                    dividerId = getResources().getIdentifier("dividerLine", "id", getPackageName());
                } catch (Throwable ignored) {
                    dividerId = 0;
                }
                if (dividerId != 0) {
                    View divider = last.findViewById(dividerId);
                    if (divider != null) {
                        divider.setVisibility(View.GONE);
                    }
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
            tv.setText("暂无预报数据");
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
            int idx = c.get(Calendar.DAY_OF_WEEK) - 1;
            if (idx >= 0 && idx < WEEK_NAMES.length) {
                return WEEK_NAMES[idx];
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
                return "未知错误";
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