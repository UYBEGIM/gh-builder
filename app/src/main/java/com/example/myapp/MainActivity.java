package com.example.myapp;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private EditText editCity;
    private Button btnSearch;
    private TextView textStatus;
    private TextView textCity;
    private TextView textTime;
    private TextView textTemp;
    private TextView textCondition;
    private TextView textHumidity;
    private TextView textWind;
    private ImageView imgWeather;
    private LinearLayout forecastContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);

            editCity = findViewById(R.id.editCity);
            btnSearch = findViewById(R.id.btnSearch);
            textStatus = findViewById(R.id.textStatus);
            textCity = findViewById(R.id.textCity);
            textTime = findViewById(R.id.textTime);
            textTemp = findViewById(R.id.textTemp);
            textCondition = findViewById(R.id.textCondition);
            textHumidity = findViewById(R.id.textHumidity);
            textWind = findViewById(R.id.textWind);
            imgWeather = findViewById(R.id.imgWeather);
            forecastContainer = findViewById(R.id.forecastContainer);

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

            doSearch();
        } catch (Throwable t) {
            try {
                showError(messageOf(t));
            } catch (Throwable ignored) {
            }
        }
    }

    private void doSearch() {
        try {
            String city = "";
            if (editCity != null && editCity.getText() != null) {
                city = editCity.getText().toString().trim();
            }
            if (city.length() == 0) {
                city = getString(R.string.default_city);
                if (editCity != null) {
                    editCity.setText(city);
                }
            }
            showLoading();
            final String query = city;
            WeatherApi.fetch(query, new WeatherApi.Callback() {
                @Override
                public void onSuccess(final WeatherApi.WeatherData data) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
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
                                showError(message == null ? getString(R.string.unknown_error) : message);
                            } catch (Throwable ignored) {
                            }
                        }
                    });
                }
            });
        } catch (Throwable t) {
            showError(messageOf(t));
        }
    }

    private void setBusy(boolean busy) {
        try {
            if (btnSearch != null) {
                btnSearch.setEnabled(!busy);
                btnSearch.setText(busy ? getString(R.string.loading_short) : getString(R.string.search));
            }
        } catch (Throwable ignored) {
        }
    }

    private void showLoading() {
        try {
            setBusy(true);
            if (textStatus != null) {
                textStatus.setText(R.string.loading);
                textStatus.setVisibility(View.VISIBLE);
            }
        } catch (Throwable ignored) {
        }
    }

    private void showError(String message) {
        try {
            setBusy(false);
            if (textStatus != null) {
                String msg = (message == null || message.length() == 0)
                        ? getString(R.string.unknown_error) : message;
                textStatus.setText(getString(R.string.error_prefix, msg));
                textStatus.setVisibility(View.VISIBLE);
            }
        } catch (Throwable ignored) {
        }
    }

    private void render(WeatherApi.WeatherData data) {
        try {
            if (data == null) {
                showError(getString(R.string.unknown_error));
                return;
            }
            if (textStatus != null) {
                textStatus.setVisibility(View.GONE);
            }
            if (textCity != null) {
                textCity.setText(data.city == null ? "" : data.city);
            }
            if (textTime != null) {
                if (data.time == null || data.time.length() == 0) {
                    textTime.setText("");
                } else {
                    textTime.setText(getString(R.string.updated_format, formatTime(data.time)));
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
                textHumidity.setText(getString(R.string.humidity_format, data.humidity));
            }
            if (textWind != null) {
                textWind.setText(getString(R.string.wind_format, fmt1(data.wind)));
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
                return;
            }
            LayoutInflater inflater = LayoutInflater.from(this);
            int count = Math.min(days.size(), 7);
            for (int i = 0; i < count; i++) {
                WeatherApi.DayItem item = days.get(i);
                if (item == null) {
                    continue;
                }
                View row = inflater.inflate(R.layout.item_forecast, forecastContainer, false);
                if (row == null) {
                    continue;
                }
                TextView tvDate = row.findViewById(R.id.textDate);
                TextView tvDesc = row.findViewById(R.id.textForecastDesc);
                TextView tvRange = row.findViewById(R.id.textForecastTemp);
                ImageView ivIcon = row.findViewById(R.id.imgForecastIcon);

                if (tvDate != null) {
                    String prefix = (i == 0) ? (getString(R.string.today) + " ") : "";
                    tvDate.setText(prefix + formatDate(item.date));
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
            }
        } catch (Throwable ignored) {
        }
    }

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
}