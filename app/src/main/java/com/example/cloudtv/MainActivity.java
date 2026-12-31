package com.example.cloudtv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public class MainActivity extends Activity {

    private static final String SOURCE_URL = "http://omkurtv.kokus.top/app/livea.txt";
    private static final String CACHE_FILE = "channel_cache.txt";
    private static final String PREF_NAME = "cloudtv_prefs";
    private static final String KEY_LAST_WATCHED = "last_watched";

    private ChannelListView listView;
    private final List<Channel> channels = new ArrayList<Channel>();

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);
            prefs = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            listView = findViewById(R.id.channelList);
            if (listView == null) {
                toast(R.string.error_generic);
                return;
            }
            listView.setOnItemClickListener(new ChannelListView.OnItemClickListener() {
                @Override
                public void onItemClick(Channel channel, int position) {
                    try {
                        playChannel(channel, position);
                    } catch (Throwable t) {
                        toast(R.string.error_generic);
                    }
                }
            });
            listView.setOnFavToggleListener(new ChannelListView.OnFavToggleListener() {
                @Override
                public void onFavToggled(String name, boolean fav) {
                    try {
                        if (fav) {
                            prefs.edit().putString("fav_" + name, "1").apply();
                            toast(R.string.fav_added);
                        } else {
                            prefs.edit().remove("fav_" + name).apply();
                            toast(R.string.fav_removed);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
            listView.setOnRefreshListener(new ChannelListView.OnRefreshListener() {
                @Override
                public void onRefresh() {
                    loadChannels(true);
                }
            });
            Button btnRefresh = findViewById(R.id.btnRefresh);
            if (btnRefresh != null) {
                btnRefresh.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            loadChannels(true);
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
            loadChannels(false);
        } catch (Throwable t) {
            try {
                toast(R.string.error_generic);
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            if (prefs == null || listView == null) {
                return;
            }
            String last = prefs.getString(KEY_LAST_WATCHED, null);
            listView.setLastWatched(last);
        } catch (Throwable ignored) {
        }
    }

    private boolean isNetworkAvailable() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) {
                return false;
            }
            NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        } catch (Throwable t) {
            return false;
        }
    }

    private void loadChannels(final boolean fromRemote) {
        try {
            if (listView == null) {
                return;
            }
            if (fromRemote && !isNetworkAvailable()) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            listView.setRefreshing(false);
                        } catch (Throwable ignored) {
                        }
                        toast(R.string.no_network);
                    }
                });
                loadFromCache();
                return;
            }
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String text = fromRemote ? fetchRemote() : readCacheText();
                        if (text == null || text.trim().length() == 0) {
                            final String cache = readCacheText();
                            if (cache != null && cache.trim().length() > 0) {
                                applyChannels(cache);
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            listView.setRefreshing(false);
                                        } catch (Throwable ignored) {
                                        }
                                        toast(R.string.load_fail_cache_used);
                                    }
                                });
                            } else {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            listView.setRefreshing(false);
                                            listView.showError(getString(R.string.load_fail));
                                        } catch (Throwable ignored) {
                                        }
                                        toast(R.string.load_fail);
                                    }
                                });
                            }
                            return;
                        }
                        if (fromRemote) {
                            writeCache(text);
                        }
                        final int count = applyChannels(text);
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    listView.setRefreshing(false);
                                    toast(getString(R.string.update_success, count));
                                } catch (Throwable ignored) {
                                }
                            }
                        });
                    } catch (Throwable t) {
                        final String cache = safeReadCache();
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    listView.setRefreshing(false);
                                } catch (Throwable ignored) {
                                }
                                if (cache != null && cache.trim().length() > 0) {
                                    applyChannels(cache);
                                    toast(R.string.load_fail_cache_used);
                                } else {
                                    listView.showError(getString(R.string.load_fail));
                                    toast(R.string.load_fail);
                                }
                            }
                        });
                    }
                }
            }).start();
        } catch (Throwable t) {
            loadFromCache();
        }
    }

    private void loadFromCache() {
        try {
            if (listView == null) {
                return;
            }
            String cache = readCacheText();
            if (cache != null && cache.trim().length() > 0) {
                applyChannels(cache);
            } else {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            listView.showError(getString(R.string.load_fail));
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 拉取远端频道列表：先尝试 http 地址，失败时回退 https 地址。
     * 全部失败时返回空字符串，由上层走缓存兜底，避免异常导致列表获取失败。
     */
    private String fetchRemote() {
        String httpsUrl = SOURCE_URL;
        try {
            httpsUrl = SOURCE_URL.replaceFirst("^http://", "https://");
        } catch (Throwable ignored) {
        }
        String[] candidates = new String[] { SOURCE_URL, httpsUrl };
        for (String candidate : candidates) {
            try {
                String text = fetchUrl(candidate);
                if (text != null && text.trim().length() > 0) {
                    return text;
                }
            } catch (Throwable ignored) {
            }
        }
        return "";
    }

    /**
     * 请求单个地址，自动跟随重定向、解压 gzip、按响应头声明的编码读取。
     * 3xx 等可跟随状态码同样读取响应体，避免未跟随的重定向被误判为失败。
     */
    private String fetchUrl(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        InputStream rawIn = null;
        InputStream in = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);
            conn.setInstanceFollowRedirects(true);
            conn.setUseCaches(false);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "CloudTV/1.0");
            conn.setRequestProperty("Accept", "*/*");
            conn.setRequestProperty("Accept-Encoding", "identity");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 400) {
                return null;
            }
            InputStream errIn = conn.getErrorStream();
            rawIn = (errIn != null) ? errIn : conn.getInputStream();
            if (rawIn == null) {
                return null;
            }
            try {
                String enc = conn.getContentEncoding();
                if (enc != null && enc.toLowerCase().contains("gzip")) {
                    in = new GZIPInputStream(rawIn);
                } else {
                    in = rawIn;
                }
            } catch (Throwable ignored) {
                in = rawIn;
            }
            String charsetName = "UTF-8";
            try {
                String ct = conn.getContentType();
                if (ct != null) {
                    int idx = ct.toLowerCase().indexOf("charset=");
                    if (idx >= 0) {
                        String cs = ct.substring(idx + "charset=".length()).trim();
                        int q1 = cs.indexOf('"');
                        if (q1 >= 0) {
                            cs = cs.substring(q1 + 1);
                            int q2 = cs.indexOf('"', q1 + 1);
                            if (q2 > 0) {
                                cs = cs.substring(0, q2);
                            }
                        }
                        int sp = cs.indexOf(' ');
                        if (sp > 0) {
                            cs = cs.substring(0, sp);
                        }
                        if (cs.length() > 0) {
                            charsetName = cs;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            BufferedReader csReader;
            try {
                csReader = new BufferedReader(new InputStreamReader(in, charsetName));
            } catch (Throwable ignored) {
                csReader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            }
            reader = csReader;
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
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
                } else if (rawIn != null) {
                    rawIn.close();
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

    private String readCacheText() throws Exception {
        File f = new File(getCacheDir(), CACHE_FILE);
        if (!f.exists() || f.length() <= 0) {
            return null;
        }
        InputStream in = null;
        BufferedReader reader = null;
        try {
            in = new FileInputStream(f);
            reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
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
        }
    }

    private String safeReadCache() {
        try {
            return readCacheText();
        } catch (Throwable t) {
            return null;
        }
    }

    private void writeCache(String text) {
        try {
            File f = new File(getCacheDir(), CACHE_FILE);
            OutputStreamWriter writer = null;
            try {
                writer = new OutputStreamWriter(new FileOutputStream(f), "UTF-8");
                writer.write(text);
                writer.flush();
            } finally {
                try {
                    if (writer != null) {
                        writer.close();
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 解析频道文本并填充列表，返回成功解析的频道数量 */
    private int applyChannels(String text) {
        try {
            List<Channel> list = parseChannels(text);
            channels.clear();
            channels.addAll(list);
            Map<String, String> categories = buildCategoryMap(list);
            final Map<String, String> categoryCopy = new HashMap<String, String>(categories);
            final List<Channel> copy = new ArrayList<Channel>(list);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (listView != null) {
                            listView.setChannels(copy, categoryCopy);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
            return list.size();
        } catch (Throwable t) {
            return 0;
        }
    }

    /** 按频道名首字符生成分类映射，用于列表页分组标签展示 */
    private Map<String, String> buildCategoryMap(List<Channel> list) {
        Map<String, String> map = new HashMap<String, String>();
        try {
            for (Channel c : list) {
                if (c == null) {
                    continue;
                }
                String name = c.getName();
                if (TextUtils.isEmpty(name)) {
                    continue;
                }
                String category = getCategoryLabel(name);
                if (!map.containsKey(name)) {
                    map.put(name, category);
                }
            }
        } catch (Throwable ignored) {
        }
        return map;
    }

    private String getCategoryLabel(String name) {
        try {
            if (name == null || name.length() == 0) {
                return getString(R.string.category_default);
            }
            char ch = name.charAt(0);
            if (ch >= '0' && ch <= '9') {
                return "0-9";
            }
            if (ch >= 'A' && ch <= 'Z') {
                return "A-Z";
            }
            if (ch >= 'a' && ch <= 'z') {
                return "a-z";
            }
            return getString(R.string.category_default);
        } catch (Throwable t) {
            return "";
        }
    }

    /**
     * 解析频道列表文本，兼容 "频道名,地址"、"频道名|地址"、"频道名 地址"、"频道名\t地址"
     * 等分隔方式；无法解析的行自动跳过，保证部分行出错也不影响整体。
     */
    private List<Channel> parseChannels(String text) {
        List<Channel> list = new ArrayList<Channel>();
        if (text == null) {
            return list;
        }
        try {
            if (text.startsWith("\uFEFF")) {
                text = text.substring(1);
            }
        } catch (Throwable ignored) {
        }
        String[] lines = text.split("\\r?\\n");
        for (String raw : lines) {
            try {
                String line = raw.trim();
                if (line.length() == 0 || line.startsWith("#")) {
                    continue;
                }
                int sep = findSeparator(line);
                if (sep <= 0) {
                    continue;
                }
                String name = line.substring(0, sep).trim();
                String url = line.substring(sep + 1).trim();
                name = stripQuotes(name);
                url = stripQuotes(url);
                if (name.length() == 0 || url.length() == 0) {
                    continue;
                }
                list.add(new Channel(name, url, ""));
            } catch (Throwable ignored) {
            }
        }
        return list;
    }

    private int findSeparator(String line) {
        int best = -1;
        char[] seps = new char[] { ',', '，', '|', '\t', ' ', ':', '：', '/' };
        for (char c : seps) {
            int idx = line.indexOf(c);
            if (idx > 0 && (best < 0 || idx < best)) {
                best = idx;
            }
        }
        return best;
    }

    private String stripQuotes(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        if (t.length() >= 2) {
            char first = t.charAt(0);
            char last = t.charAt(t.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return t.substring(1, t.length() - 1).trim();
            }
        }
        return t;
    }

    private void playChannel(Channel channel, int position) {
        try {
            if (channel == null) {
                toast(R.string.channel_not_found);
                return;
            }
            prefs.edit().putString(KEY_LAST_WATCHED, channel.getName()).apply();
            if (listView != null) {
                listView.setLastWatched(channel.getName());
            }
            Intent intent = new Intent(this, PlayerActivity.class);
            intent.putExtra(PlayerActivity.EXTRA_CHANNEL_NAME, channel.getName());
            intent.putExtra(PlayerActivity.EXTRA_CHANNEL_URL, channel.getUrl());
            intent.putExtra(PlayerActivity.EXTRA_CHANNEL_INDEX, position);
            intent.putExtra(PlayerActivity.EXTRA_CHANNEL_COUNT, channels.size());
            intent.putExtra(PlayerActivity.EXTRA_CHANNEL_LIST, buildChannelListExtra());
            startActivity(intent);
        } catch (Throwable t) {
            toast(R.string.error_generic);
        }
    }

    private String buildChannelListExtra() {
        StringBuilder sb = new StringBuilder();
        for (Channel c : channels) {
            try {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                String name = c.getName().replace("\t", " ").replace("\n", " ");
                String url = c.getUrl().replace("\t", " ").replace("\n", " ");
                sb.append(name).append('\t').append(url);
            } catch (Throwable ignored) {
            }
        }
        return sb.toString();
    }

    private void toast(int resId) {
        try {
            Toast.makeText(this, getString(resId), Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private void toast(String msg) {
        try {
            if (msg == null) {
                return;
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }
}