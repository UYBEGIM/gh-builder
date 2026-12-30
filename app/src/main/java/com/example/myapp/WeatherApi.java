package com.example.myapp;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 天气接口封装：使用 Open-Meteo 免费接口（地理编码 + 天气预报），
 * 不依赖任何第三方库，自带极简 JSON 解析，所有异常都转成中文错误提示。
 */
public class WeatherApi {

    public static class DayItem {
        public String date = "";
        public int code = 0;
        public double tMax = 0;
        public double tMin = 0;
    }

    public static class WeatherData {
        public String city = "";
        public double temp = 0;
        public int humidity = 0;
        public double wind = 0;
        public int code = 0;
        public String time = "";
        public List<DayItem> days = new ArrayList<DayItem>();
    }

    public interface Callback {
        void onSuccess(WeatherData data);

        void onError(String message);
    }

    /** 按城市名查询 */
    public static void fetch(final String city, final Callback callback) {
        try {
            if (callback == null) {
                return;
            }
            final String cityName = city == null ? "" : city.trim();
            if (cityName.length() == 0) {
                callback.onError("请输入城市名");
                return;
            }
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        WeatherData data = requestSync(cityName);
                        postSuccess(callback, data);
                    } catch (Throwable t) {
                        postError(callback, messageOf(t));
                    }
                }
            }).start();
        } catch (Throwable t) {
            try {
                callback.onError(messageOf(t));
            } catch (Throwable ignored) {
            }
        }
    }

    /** 按实时经纬度查询（定位结果），城市名用系统 Geocoder 反查，失败则显示「当前位置」 */
    public static void fetchByCoords(final Context context, final double lat, final double lon,
                                     final Callback callback) {
        try {
            if (callback == null) {
                return;
            }
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        WeatherData data = requestForecastSync(lat, lon);
                        String name = "";
                        try {
                            name = resolveCityName(context, lat, lon);
                        } catch (Throwable ignored) {
                            name = "";
                        }
                        if (name == null || name.length() == 0) {
                            name = fallbackName(context);
                        }
                        data.city = name;
                        postSuccess(callback, data);
                    } catch (Throwable t) {
                        postError(callback, messageOf(t));
                    }
                }
            }).start();
        } catch (Throwable t) {
            try {
                callback.onError(messageOf(t));
            } catch (Throwable ignored) {
            }
        }
    }

    private static String fallbackName(Context context) {
        try {
            if (context != null) {
                String s = context.getString(R.string.current_location);
                if (s != null && s.length() > 0) {
                    return s;
                }
            }
        } catch (Throwable ignored) {
        }
        return "当前位置";
    }

    private static String resolveCityName(Context context, double lat, double lon) {
        try {
            if (context == null) {
                return "";
            }
            if (!Geocoder.isPresent()) {
                return "";
            }
            Geocoder geocoder = new Geocoder(context, Locale.CHINA);
            List<Address> list = geocoder.getFromLocation(lat, lon, 1);
            if (list == null || list.isEmpty()) {
                return "";
            }
            Address a = list.get(0);
            if (a == null) {
                return "";
            }
            String city = a.getLocality();
            if (city == null || city.length() == 0) {
                city = a.getSubAdminArea();
            }
            if (city == null || city.length() == 0) {
                city = a.getAdminArea();
            }
            if (city == null || city.length() == 0) {
                city = a.getFeatureName();
            }
            return city == null ? "" : city;
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static WeatherData requestSync(String city) throws Exception {
        String encoded = URLEncoder.encode(city, "UTF-8");
        String geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=" + encoded
                + "&count=1&language=zh&format=json";
        String geoBody = httpGet(geoUrl);
        Map<String, Object> geo = asMap(parseJson(geoBody));
        if (geo == null) {
            throw new Exception("网络返回格式异常");
        }
        Object resultsObj = geo.get("results");
        if (!(resultsObj instanceof List)) {
            throw new Exception("没有找到这个城市：" + city);
        }
        List<?> results = (List<?>) resultsObj;
        if (results.isEmpty()) {
            throw new Exception("没有找到这个城市：" + city);
        }
        Map<String, Object> first = asMap(results.get(0));
        if (first == null) {
            throw new Exception("没有找到这个城市：" + city);
        }
        double lat = asDouble(first.get("latitude"), 0);
        double lon = asDouble(first.get("longitude"), 0);
        if (lat == 0 && lon == 0) {
            throw new Exception("没有找到这个城市：" + city);
        }
        String name = asString(first.get("name"), city);

        WeatherData data = requestForecastSync(lat, lon);
        data.city = name;
        return data;
    }

    private static WeatherData requestForecastSync(double lat, double lon) throws Exception {
        String latStr = String.format(Locale.US, "%.4f", lat);
        String lonStr = String.format(Locale.US, "%.4f", lon);
        String forecastUrl = "https://api.open-meteo.com/v1/forecast?latitude=" + latStr
                + "&longitude=" + lonStr
                + "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
                + "&timezone=auto&forecast_days=5";
        String body = httpGet(forecastUrl);
        Map<String, Object> root = asMap(parseJson(body));
        if (root == null) {
            throw new Exception("天气数据格式异常");
        }

        WeatherData data = new WeatherData();

        Map<String, Object> current = asMap(root.get("current"));
        if (current != null) {
            data.temp = asDouble(current.get("temperature_2m"), 0);
            data.humidity = (int) Math.round(asDouble(current.get("relative_humidity_2m"), 0));
            data.wind = asDouble(current.get("wind_speed_10m"), 0);
            data.code = (int) Math.round(asDouble(current.get("weather_code"), 0));
            data.time = asString(current.get("time"), "");
        }

        Map<String, Object> daily = asMap(root.get("daily"));
        if (daily != null) {
            List<Object> times = asList(daily.get("time"));
            List<Object> codes = asList(daily.get("weather_code"));
            List<Object> maxs = asList(daily.get("temperature_2m_max"));
            List<Object> mins = asList(daily.get("temperature_2m_min"));
            int n = times.size();
            for (int i = 0; i < n && i < 10; i++) {
                DayItem item = new DayItem();
                item.date = asString(times.get(i), "");
                if (i < codes.size()) {
                    item.code = (int) Math.round(asDouble(codes.get(i), 0));
                }
                if (i < maxs.size()) {
                    item.tMax = asDouble(maxs.get(i), 0);
                }
                if (i < mins.size()) {
                    item.tMin = asDouble(mins.get(i), 0);
                }
                data.days.add(item);
            }
        }

        return data;
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        InputStream in = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "MyApp/1.0");
            int code = conn.getResponseCode();
            if (code >= 400) {
                in = conn.getErrorStream();
            } else {
                in = conn.getInputStream();
            }
            if (in == null) {
                throw new Exception("网络连接失败");
            }
            reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            if (code >= 400) {
                throw new Exception("网络请求失败（" + code + "）");
            }
            return sb.toString();
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (Throwable ignored) {
            }
            try {
                if (in != null) {
                    in.close();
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

    // ===================== 天气代码 -> 文字 / 图标 =====================

    public static int codeToTextRes(int code) {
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
        return R.string.wx_unknown;
    }

    public static int codeToIconRes(int code) {
        if (code == 0 || code == 1) {
            return R.drawable.ic_weather_sun;
        }
        if (code == 2) {
            return R.drawable.ic_weather_partly;
        }
        if (code == 3 || code == 45 || code == 48) {
            return R.drawable.ic_weather_cloud;
        }
        if (code == 71 || code == 73 || code == 75 || code == 77) {
            return R.drawable.ic_weather_snow;
        }
        if (code == 85 || code == 86) {
            return R.drawable.ic_weather_snow;
        }
        if (code >= 95) {
            return R.drawable.ic_weather_thunder;
        }
        if (code >= 51 && code <= 67) {
            return R.drawable.ic_weather_rain;
        }
        if (code >= 80 && code <= 82) {
            return R.drawable.ic_weather_rain;
        }
        return R.drawable.ic_weather_cloud;
    }

    // ===================== 极简 JSON 解析 =====================

    private static Object parseJson(String text) throws Exception {
        if (text == null || text.length() == 0) {
            throw new Exception("空数据");
        }
        Parser p = new Parser(text);
        return p.readValue();
    }

    private static class Parser {
        private final String s;
        private int i = 0;

        Parser(String s) {
            this.s = s;
        }

        private void skipWs() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == '\n' || c == '\r' || c == '\t') {
                    i++;
                } else {
                    break;
                }
            }
        }

        Object readValue() throws Exception {
            skipWs();
            if (i >= s.length()) {
                throw new Exception("数据不完整");
            }
            char c = s.charAt(i);
            if (c == '{') {
                return readObject();
            }
            if (c == '[') {
                return readArray();
            }
            if (c == '"') {
                return readString();
            }
            if (c == 't') {
                expect("true");
                return Boolean.TRUE;
            }
            if (c == 'f') {
                expect("false");
                return Boolean.FALSE;
            }
            if (c == 'n') {
                expect("");
                return null;
            }
            return readNumber();
        }

        private void expect(String word) throws Exception {
            if (!s.startsWith(word, i)) {
                throw new Exception("数据格式错误");
            }
            i += word.length();
        }

        private Map<String, Object> readObject() throws Exception {
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            i++;
            skipWs();
            if (i < s.length() && s.charAt(i) == '}') {
                i++;
                return map;
            }
            while (i < s.length()) {
                skipWs();
                if (i >= s.length() || s.charAt(i) != '"') {
                    throw new Exception("数据格式错误");
                }
                String key = readString();
                skipWs();
                if (i >= s.length() || s.charAt(i) != ':') {
                    throw new Exception("数据格式错误");
                }
                i++;
                Object val = readValue();
                map.put(key, val);
                skipWs();
                if (i >= s.length()) {
                    throw new Exception("数据不完整");
                }
                char c = s.charAt(i);
                if (c == ',') {
                    i++;
                    continue;
                }
                if (c == '}') {
                    i++;
                    break;
                }
                throw new Exception("数据格式错误");
            }
            return map;
        }

        private List<Object> readArray() throws Exception {
            List<Object> list = new ArrayList<Object>();
            i++;
            skipWs();
            if (i < s.length() && s.charAt(i) == ']') {
                i++;
                return list;
            }
            while (i < s.length()) {
                Object v = readValue();
                list.add(v);
                skipWs();
                if (i >= s.length()) {
                    throw new Exception("数据不完整");
                }
                char c = s.charAt(i);
                if (c == ',') {
                    i++;
                    continue;
                }
                if (c == ']') {
                    i++;
                    break;
                }
                throw new Exception("数据格式错误");
            }
            return list;
        }

        private String readString() throws Exception {
            StringBuilder sb = new StringBuilder();
            i++;
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (i >= s.length()) {
                        break;
                    }
                    char e = s.charAt(i++);
                    if (e == 'n') {
                        sb.append('\n');
                    } else if (e == 't') {
                        sb.append('\t');
                    } else if (e == 'r') {
                        sb.append('\r');
                    } else if (e == 'b') {
                        sb.append('\b');
                    } else if (e == 'f') {
                        sb.append('\f');
                    } else if (e == 'u') {
                        if (i + 4 <= s.length()) {
                            try {
                                sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                            } catch (Throwable ignored) {
                            }
                            i += 4;
                        }
                    } else {
                        sb.append(e);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new Exception("字符串未结束");
        }

        private Object readNumber() throws Exception {
            int start = i;
            while (i < s.length()) {
                char c = s.charAt(i);
                if ((c >= '0' && c <= '9') || c == '-' || c == '+' || c == '.'
                        || c == 'e' || c == 'E') {
                    i++;
                } else {
                    break;
                }
            }
            if (start == i) {
                throw new Exception("数据格式错误");
            }
            try {
                return Double.valueOf(s.substring(start, i));
            } catch (Throwable t) {
                throw new Exception("数据格式错误");
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object o) {
        if (o instanceof Map) {
            return (Map<String, Object>) o;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object o) {
        if (o instanceof List) {
            return (List<Object>) o;
        }
        return new ArrayList<Object>();
    }

    private static String asString(Object o, String def) {
        if (o instanceof String) {
            return (String) o;
        }
        if (o instanceof Number) {
            return String.valueOf(o);
        }
        return def;
    }

    private static double asDouble(Object o, double def) {
        if (o instanceof Number) {
            return ((Number) o).doubleValue();
        }
        if (o instanceof String) {
            try {
                return Double.parseDouble((String) o);
            } catch (Throwable ignored) {
            }
        }
        return def;
    }

    // ===================== 线程切换与错误信息 =====================

    private static void postSuccess(final Callback callback, final WeatherData data) {
        try {
            Handler handler = new Handler(Looper.getMainLooper());
            handler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (callback != null) {
                            callback.onSuccess(data);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void postError(final Callback callback, final String message) {
        try {
            Handler handler = new Handler(Looper.getMainLooper());
            handler.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (callback != null) {
                            callback.onError(message);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static String messageOf(Throwable t) {
        if (t == null) {
            return "未知错误";
        }
        String m = t.getMessage();
        if (m == null || m.length() == 0) {
            m = t.getClass().getSimpleName();
        }
        return m;
    }
}