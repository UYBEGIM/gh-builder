package com.example.myapp;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * 天气数据接口（使用 Open-Meteo 免费接口，不需要 API Key）。
 * 所有网络与解析都做了 try/catch 与判空，失败时返回 null，由界面层降级处理。
 */
public class WeatherApi {

    private static final String TAG = "WeatherApi";
    private static final String FORECAST_URL = "https://api.open-meteo.com/v1/forecast";
    private static final String GEO_URL = "https://geocoding-api.open-meteo.com/v1/search";

    private WeatherApi() {
    }

    /** 当前天气 */
    public static class Current {
        public double temperature;
        public double feelsLike;
        public int humidity;
        public double windSpeed;
        public int windDirection;
        public int weatherCode;
        public String time;
    }

    /** 某一天的预报 */
    public static class Daily {
        public String date;
        public int weatherCode;
        public double maxTemp;
        public double minTemp;
        public int precipProb;
    }

    /** 一次请求的完整结果 */
    public static class Result {
        public String cityName = "";
        public Current current;
        public List<Daily> daily = new ArrayList<Daily>();
        public boolean isDemo = false;
    }

    /** 城市搜索结果 */
    public static class Place {
        public String name;
        public String admin;
        public double latitude;
        public double longitude;

        public String fullName() {
            try {
                if (name == null || name.length() == 0) {
                    return admin == null ? "" : admin;
                }
                if (admin == null || admin.length() == 0 || admin.equals(name)) {
                    return name;
                }
                return admin + " " + name;
            } catch (Throwable t) {
                return name == null ? "" : name;
            }
        }
    }

    /** 简单的 HTTP GET，返回字符串；失败返回 null */
    private static String httpGet(String urlStr) {
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        try {
            if (urlStr == null || urlStr.length() == 0) {
                return null;
            }
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "MyWeatherApp/1.0");

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                Log.w(TAG, "http code " + code + " for " + urlStr);
                return null;
            }
            InputStream in = conn.getInputStream();
            if (in == null) {
                return null;
            }
            reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } catch (Throwable t) {
            Log.w(TAG, "httpGet failed: " + urlStr, t);
            return null;
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (Throwable ignored) {
            }
            try {
                if (conn != null) {
                    conn.disconnect();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * 获取指定经纬度的天气（当前 + 未来 7 天）。
     * 失败返回 null。
     */
    public static Result fetchWeather(double lat, double lon, String cityName) {
        try {
            String url = FORECAST_URL
                    + "?latitude=" + lat
                    + "&longitude=" + lon
                    + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,wind_direction_10m"
                    + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
                    + "&timezone=auto&forecast_days=7";
            String json = httpGet(url);
            if (json == null || json.length() == 0) {
                return null;
            }
            JSONObject root = new JSONObject(json);
            Result result = new Result();
            result.cityName = cityName == null ? "" : cityName;

            JSONObject cur = root.optJSONObject("current");
            if (cur != null) {
                Current c = new Current();
                c.temperature = cur.optDouble("temperature_2m", 0);
                c.feelsLike = cur.optDouble("apparent_temperature", c.temperature);
                c.humidity = cur.optInt("relative_humidity_2m", 0);
                c.weatherCode = cur.optInt("weather_code", -1);
                c.windSpeed = cur.optDouble("wind_speed_10m", 0);
                c.windDirection = cur.optInt("wind_direction_10m", 0);
                c.time = cur.optString("time", "");
                result.current = c;
            }

            JSONObject daily = root.optJSONObject("daily");
            if (daily != null) {
                JSONArray timeArr = daily.optJSONArray("time");
                JSONArray codeArr = daily.optJSONArray("weather_code");
                JSONArray maxArr = daily.optJSONArray("temperature_2m_max");
                JSONArray minArr = daily.optJSONArray("temperature_2m_min");
                JSONArray precArr = daily.optJSONArray("precipitation_probability_max");
                if (timeArr != null) {
                    for (int i = 0; i < timeArr.length(); i++) {
                        Daily d = new Daily();
                        d.date = timeArr.optString(i, "");
                        d.weatherCode = codeArr != null ? codeArr.optInt(i, -1) : -1;
                        d.maxTemp = maxArr != null ? maxArr.optDouble(i, 0) : 0;
                        d.minTemp = minArr != null ? minArr.optDouble(i, 0) : 0;
                        d.precipProb = precArr != null ? precArr.optInt(i, 0) : 0;
                        result.daily.add(d);
                    }
                }
            }

            if (result.current == null && result.daily.isEmpty()) {
                return null;
            }
            return result;
        } catch (Throwable t) {
            Log.w(TAG, "fetchWeather failed", t);
            return null;
        }
    }

    /**
     * 按城市名搜索经纬度，返回列表（可能为空）。
     */
    public static List<Place> searchCity(String name) {
        List<Place> list = new ArrayList<Place>();
        try {
            if (name == null) {
                return list;
            }
            String q = name.trim();
            if (q.length() == 0) {
                return list;
            }
            String encoded = URLEncoder.encode(q, "UTF-8");
            String url = GEO_URL + "?name=" + encoded + "&count=5&language=zh&format=json";
            String json = httpGet(url);
            if (json == null || json.length() == 0) {
                return list;
            }
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("results");
            if (arr == null) {
                return list;
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                Place p = new Place();
                p.name = o.optString("name", "");
                p.admin = o.optString("admin1", "");
                p.latitude = o.optDouble("latitude", 0);
                p.longitude = o.optDouble("longitude", 0);
                list.add(p);
            }
        } catch (Throwable t) {
            Log.w(TAG, "searchCity failed", t);
        }
        return list;
    }

    /**
     * 离线示例数据：网络不可用时使用，保证界面不为空。
     */
    public static Result demoResult(String cityName) {
        Result result = new Result();
        try {
            result.isDemo = true;
            result.cityName = (cityName == null || cityName.length() == 0) ? "北京" : cityName;

            Current c = new Current();
            c.temperature = 22;
            c.feelsLike = 23;
            c.humidity = 55;
            c.windSpeed = 8.5;
            c.windDirection = 135;
            c.weatherCode = 1;
            c.time = "";
            result.current = c;

            int[] codes = {1, 2, 3, 61, 0, 80, 95};
            double[] maxs = {26, 25, 22, 19, 24, 27, 23};
            double[] mins = {15, 16, 14, 12, 13, 17, 14};
            int[] precs = {10, 20, 40, 80, 5, 60, 70};

            Calendar cal = Calendar.getInstance();
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            for (int i = 0; i < codes.length; i++) {
                Daily d = new Daily();
                d.date = fmt.format(cal.getTime());
                d.weatherCode = codes[i];
                d.maxTemp = maxs[i];
                d.minTemp = mins[i];
                d.precipProb = precs[i];
                result.daily.add(d);
                cal.add(Calendar.DAY_OF_YEAR, 1);
            }
        } catch (Throwable t) {
            Log.w(TAG, "demoResult failed", t);
        }
        return result;
    }

    /** 天气代码 -> 中文描述字符串资源 */
    public static int weatherTextRes(int code) {
        try {
            if (code == 0) {
                return R.string.wx_clear;
            }
            if (code == 1) {
                return R.string.wx_mainly_clear;
            }
            if (code == 2) {
                return R.string.wx_partly_cloudy;
            }
            if (code == 3) {
                return R.string.wx_overcast;
            }
            if (code == 45 || code == 48) {
                return R.string.wx_fog;
            }
            if (code >= 51 && code <= 57) {
                return R.string.wx_drizzle;
            }
            if (code >= 61 && code <= 67) {
                return R.string.wx_rain;
            }
            if (code >= 71 && code <= 77) {
                return R.string.wx_snow;
            }
            if (code >= 80 && code <= 82) {
                return R.string.wx_shower;
            }
            if (code == 85 || code == 86) {
                return R.string.wx_snow_shower;
            }
            if (code >= 95) {
                return R.string.wx_thunder;
            }
        } catch (Throwable t) {
            Log.w(TAG, "weatherTextRes failed", t);
        }
        return R.string.wx_unknown;
    }

    /** 天气代码 -> 图标资源 */
    public static int weatherIconRes(int code) {
        try {
            if (code == 0) {
                return R.drawable.ic_weather_sun;
            }
            if (code == 1 || code == 2) {
                return R.drawable.ic_weather_partly;
            }
            if (code == 3 || code == 45 || code == 48) {
                return R.drawable.ic_weather_cloud;
            }
            if ((code >= 71 && code <= 77) || code == 85 || code == 86) {
                return R.drawable.ic_weather_snow;
            }
            if (code >= 95) {
                return R.drawable.ic_weather_thunder;
            }
            if (code >= 51) {
                return R.drawable.ic_weather_rain;
            }
        } catch (Throwable t) {
            Log.w(TAG, "weatherIconRes failed", t);
        }
        return R.drawable.ic_weather_cloud;
    }

    /** 风向角度 -> 中文风向 */
    public static String windDirText(int deg) {
        try {
            String[] dirs = {"北风", "东北风", "东风", "东南风", "南风", "西南风", "西风", "西北风"};
            int idx = (int) Math.round(deg / 45.0) % 8;
            if (idx < 0) {
                idx += 8;
            }
            return dirs[idx];
        } catch (Throwable t) {
            return "";
        }
    }
}