package com.example.myapp;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String API_URL = "https://api.open-meteo.com/v1/forecast"
            + "?latitude=39.9042&longitude=116.4074"
            + "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m"
            + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
            + "&timezone=Asia%2FShanghai&forecast_days=7";

    private TextView textCity;
    private TextView textTemp;
    private TextView textCondition;
    private TextView textHumidity;
    private TextView textWind;
    private TextView textUpdate;
    private LinearLayout forecastContainer;
    private Button btnRefresh;

    private Handler uiHandler;
    private boolean loading = false;

    private static class DayItem {
        String dateText;
        int code;
        int max;
        int min;
    }

    private static class WeatherResult {
        int currentTemp;
        int humidity;
        double wind;
        int currentCode;
        List<DayItem> days;
        String updateTime;
        boolean demo;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            uiHandler = new Handler(Looper.getMainLooper());
        } catch (Throwable t) {
            uiHandler = null;
        }
        try {
            setContentView(R.layout.activity_main);
        } catch (Throwable t) {
            return;
        }
        try {
            textCity = findViewById(R.id.textCity);
            textTemp = findViewById(R.id.textTemp);
            textCondition = findViewById(R.id.textCondition);
            textHumidity = findViewById(R.id.textHumidity);
            textWind = findViewById(R.id.textWind);
            textUpdate = findViewById(R.id.textUpdate);
            forecastContainer = findViewById(R.id.forecastContainer);
            btnRefresh = findViewById(R.id.btnRefresh);
            if (btnRefresh != null) {
                btnRefresh.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            refreshWeather();
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        } catch (Throwable ignored) {
        }

        try {
            render(buildDemoData());
        } catch (Throwable ignored) {
        }
        try {
            refreshWeather();
        } catch (Throwable ignored) {
        }
    }

    private void post(Runnable r) {
        try {
            if (uiHandler != null && r != null) {
                uiHandler.post(r);
            }
        } catch (Throwable ignored) {
        }
    }

    private void setRefreshEnabled(boolean enabled) {
        try {
            if (btnRefresh != null) {
                btnRefresh.setEnabled(enabled);
            }
        } catch (Throwable ignored) {
        }
    }

    private void refreshWeather() {
        if (loading) {
            return;
        }
        loading = true;
        setRefreshEnabled(false);
        try {
            if (textUpdate != null) {
                textUpdate.setText(R.string.loading);
            }
        } catch (Throwable ignored) {
        }

        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                WeatherResult result = null;
                try {
                    String json = httpGet(API_URL);
                    if (json != null && json.length() > 0) {
                        result = parseWeather(json);
                    }
                } catch (Throwable ignored) {
                    result = null;
                }
                final WeatherResult finalResult = result;
                post(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (finalResult != null) {
                                render(finalResult);
                            } else {
                                render(buildDemoData());
                                try {
                                    Toast.makeText(MainActivity.this,
                                            R.string.network_failed, Toast.LENGTH_SHORT).show();
                                } catch (Throwable ignoredToast) {
                                }
                            }
                        } catch (Throwable ignored) {
                        } finally {
                            loading = false;
                            setRefreshEnabled(true);
                        }
                    }
                });
            }
        });
        try {
            worker.start();
        } catch (Throwable t) {
            loading = false;
            setRefreshEnabled(true);
        }
    }

    private String httpGet(String address) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(address);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            InputStream in;
            if (code >= 200 && code < 300) {
                in = conn.getInputStream();
            } else {
                in = conn.getErrorStream();
            }
            if (in == null) {
                return "";
            }
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(in, Charset.forName("UTF-8")));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            return sb.toString();
        } finally {
            if (conn != null) {
                try {
                    conn.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private WeatherResult parseWeather(String json) throws Exception {
        JSONObject root = new JSONObject(json);
        if (root == null) {
            throw new Exception("empty root");
        }
        WeatherResult r = new WeatherResult();
        r.demo = false;
        r.updateTime = timeText();

        JSONObject cur = root.optJSONObject("current");
        if (cur != null) {
            r.currentTemp = (int) Math.round(cur.optDouble("temperature_2m", 0));
            r.humidity = cur.optInt("relative_humidity_2m", 0);
            r.wind = cur.optDouble("wind_speed_10m", 0);
            r.currentCode = cur.optInt("weather_code", 0);
        }

        List<DayItem> days = new ArrayList<DayItem>();
        JSONObject daily = root.optJSONObject("daily");
        if (daily != null) {
            JSONArray times = daily.optJSONArray("time");
            JSONArray codes = daily.optJSONArray("weather_code");
            JSONArray maxs = daily.optJSONArray("temperature_2m_max");
            JSONArray mins = daily.optJSONArray("temperature_2m_min");
            if (times != null) {
                for (int i = 0; i < times.length(); i++) {
                    try {
                        DayItem d = new DayItem();
                        String iso = times.optString(i, "");
                        d.dateText = labelForIso(iso, i);
                        d.code = codes != null ? codes.optInt(i, 0) : 0;
                        d.max = maxs != null ? (int) Math.round(maxs.optDouble(i, 0)) : 0;
                        d.min = mins != null ? (int) Math.round(mins.optDouble(i, 0)) : 0;
                        days.add(d);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        if (days.isEmpty()) {
            throw new Exception("no daily data");
        }
        r.days = days;
        return r;
    }

    private WeatherResult buildDemoData() {
        WeatherResult r = new WeatherResult();
        try {
            r.demo = true;
            r.currentTemp = 23;
            r.humidity = 48;
            r.wind = 9.5;
            r.currentCode = 2;
            r.updateTime = timeText();
            List<DayItem> days = new ArrayList<DayItem>();
            int[] codes = new int[]{2, 3, 61, 1, 0, 2, 80};
            int[] maxs = new int[]{28, 26, 21, 25, 27, 29, 24};
            int[] mins = new int[]{17, 16, 14, 15, 16, 18, 15};
            Calendar cal = Calendar.getInstance();
            for (int i = 0; i < codes.length; i++) {
                DayItem d = new DayItem();
                d.code = codes[i];
                d.max = maxs[i];
                d.min = mins[i];
                d.dateText = dayLabel(cal, i);
                days.add(d);
                cal.add(Calendar.DAY_OF_YEAR, 1);
            }
            r.days = days;
        } catch (Throwable ignored) {
        }
        return r;
    }

    private String timeText() {
        try {
            SimpleDateFormat df = new SimpleDateFormat("HH:mm", Locale.CHINA);
            return df.format(new Date());
        } catch (Throwable t) {
            return "";
        }
    }

    private String dayLabel(Calendar cal, int index) {
        if (index == 0) {
            try {
                return getString(R.string.today);
            } catch (Throwable t) {
                return "";
            }
        }
        try {
            if (cal == null) {
                return "";
            }
            SimpleDateFormat out = new SimpleDateFormat("M月d日 EEEE", Locale.CHINA);
            return out.format(cal.getTime());
        } catch (Throwable t) {
            return "";
        }
    }

    private String labelForIso(String iso, int index) {
        if (index == 0) {
            try {
                return getString(R.string.today);
            } catch (Throwable t) {
                return "";
            }
        }
        try {
            if (iso == null || iso.length() == 0) {
                return "";
            }
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
            in.setLenient(false);
            Date d = in.parse(iso);
            if (d == null) {
                return iso;
            }
            SimpleDateFormat out = new SimpleDateFormat("M月d日 EEEE", Locale.CHINA);
            return out.format(d);
        } catch (Throwable t) {
            return iso == null ? "" : iso;
        }
    }

    private String describe(int code) {
        int res;
        if (code == 0) {
            res = R.string.w_sunny;
        } else if (code == 1) {
            res = R.string.w_mainly_clear;
        } else if (code == 2) {
            res = R.string.w_partly_cloudy;
        } else if (code == 3) {
            res = R.string.w_overcast;
        } else if (code == 45 || code == 48) {
            res = R.string.w_fog;
        } else if (code >= 51 && code <= 57) {
            res = R.string.w_drizzle;
        } else if (code >= 61 && code <= 67) {
            res = R.string.w_rain;
        } else if (code >= 71 && code <= 77) {
            res = R.string.w_snow;
        } else if (code >= 80 && code <= 82) {
            res = R.string.w_showers;
        } else if (code == 85 || code == 86) {
            res = R.string.w_snow_showers;
        } else if (code >= 95) {
            res = R.string.w_thunder;
        } else {
            res = R.string.w_unknown;
        }
        try {
            return getString(res);
        } catch (Throwable t) {
            return "";
        }
    }

    private void render(WeatherResult r) {
        if (r == null) {
            return;
        }
        try {
            if (textCity != null) {
                textCity.setText(R.string.city_name);
            }
        } catch (Throwable ignored) {
        }
        try {
            if (textTemp != null) {
                textTemp.setText(getString(R.string.temp_unit, r.currentTemp));
            }
        } catch (Throwable ignored) {
        }
        try {
            if (textCondition != null) {
                textCondition.setText(describe(r.currentCode));
            }
        } catch (Throwable ignored) {
        }
        try {
            if (textHumidity != null) {
                textHumidity.setText(getString(R.string.humidity, r.humidity));
            }
        } catch (Throwable ignored) {
        }
        try {
            if (textWind != null) {
                textWind.setText(getString(R.string.wind,
                        String.format(Locale.CHINA, "%.1f", r.wind)));
            }
        } catch (Throwable ignored) {
        }
        try {
            if (textUpdate != null) {
                if (r.demo) {
                    textUpdate.setText(R.string.demo_hint);
                } else {
                    textUpdate.setText(getString(R.string.updated_time,
                            r.updateTime == null ? "" : r.updateTime));
                }
            }
        } catch (Throwable ignored) {
        }
        fillForecast(r.days);
    }

    private void fillForecast(List<DayItem> days) {
        if (forecastContainer == null) {
            return;
        }
        try {
            forecastContainer.removeAllViews();
        } catch (Throwable ignored) {
        }
        if (days == null || days.isEmpty()) {
            try {
                TextView tv = new TextView(this);
                tv.setText(R.string.no_data);
                tv.setTextColor(getResources().getColor(R.color.textSub, getTheme()));
                tv.setTextSize(14);
                forecastContainer.addView(tv);
            } catch (Throwable ignored) {
            }
            return;
        }
        LayoutInflater inflater;
        try {
            inflater = LayoutInflater.from(this);
        } catch (Throwable t) {
            inflater = null;
        }
        if (inflater == null) {
            return;
        }
        for (int i = 0; i < days.size(); i++) {
            try {
                DayItem d = days.get(i);
                if (d == null) {
                    continue;
                }
                View row = inflater.inflate(R.layout.item_forecast, forecastContainer, false);
                if (row == null) {
                    continue;
                }
                TextView tvDate = row.findViewById(R.id.textDate);
                TextView tvDesc = row.findViewById(R.id.textDesc);
                TextView tvRange = row.findViewById(R.id.textRange);
                if (tvDate != null) {
                    tvDate.setText(d.dateText == null ? "" : d.dateText);
                }
                if (tvDesc != null) {
                    tvDesc.setText(describe(d.code));
                }
                if (tvRange != null) {
                    tvRange.setText(getString(R.string.temp_range, d.min, d.max));
                }
                forecastContainer.addView(row);
            } catch (Throwable ignored) {
            }
        }
    }
}