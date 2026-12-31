package com.example.cloudtv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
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
                    } catch (Throwable ignored) {}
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
                        } catch (Throwable ignored) {}
                    }
                });
            }
            loadChannels(false);
        } catch (Throwable t) {
            try {
                toast(R.string.error_generic);
            } catch (Throwable ignored) {}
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
        } catch (Throwable ignored) {}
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
                        } catch (Throwable ignored) {}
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
                                        } catch (Throwable ignored) {}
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
                                        } catch (Throwable ignored) {}
                                        toast(R.string.load_fail);
                                    }
                                });
                            }
                            return;
                        }
                        if (fromRemote) {
                            writeCache(text);
                        }
                        applyChannels(text);
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    listView.setRefreshing(false);
                                    toast(R.string.load_success);
                                } catch (Throwable ignored) {}
                            }
                        });
                    } catch (Throwable t) {
                        final String cache = safeReadCache();
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    listView.setRefreshing(false);
                                } catch (Throwable ignored) {}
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
                        } catch (Throwable ignored) {}
                    }
                });
            }
        } catch (Throwable ignored) {}
    }

    /**
     * 拉取远端频道列表：先尝试 http 地址，失败时回退 https 地址。
     */
    private String fetchRemote() throws Exception {
        String httpsUrl = SOURCE_URL;
        try {
            httpsUrl = SOURCE_URL.replaceFirst("^http://", "https://");
        } catch (Throwable ignored) {}
        String[] candidates = new String[] { SOURCE_URL, httpsUrl };
        Throwable last = null;
        for (String candidate : candidates) {
            try {
                String text = fetchUrl(candidate);
                if (text != null && text.trim().length() > 0) {
                    return text;
                }
            } catch (Throwable t) {
                last = t;
            }
        }
        if (last != null) {
            throw new RuntimeException(last);
        }
        throw new Exception("empty response");
    }

    /**
     * 请求单个地址，自动跟随重定向、解压 gzip、按响应头声明的编码读取。
     */
    private String fetchUrl(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        InputStream rawIn = null;
        InputStream in = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setInstanceFollowRedirects(true);
            conn.setUseCaches(false);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "CloudTV/1.0");
            conn.setRequestProperty("Accept", "*/*");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                return null;
            }
            rawIn = conn.getInputStream();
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
            } catch (Throwable ignored) {}
            try {
                reader = new BufferedReader(new InputStreamReader(in, charsetName));
            } catch (Throwable ignored) {
                reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            }
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } finally {
            try { if (reader != null) { reader.close(); } } catch (Throwable ignored) {}
            try {
                if (in != null) {
                    in.close();
                } else if (rawIn != null) {
                    rawIn.close();
                }
            } catch (Throwable ignored) {}
            try { if (conn != null) { conn.disconnect(); } } catch (Throwable ignored) {}
        }
    }

    private String readCacheText() throws Exception {
        File f = new File(getCacheDir(), CACHE_FILE);
        if (!f.exists()) {
            return null;
        }
        InputStream in = null;
        BufferedReader reader = null;
        try {
            in = new java.io.FileInputStream(f);
            reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } finally {
            try { if (reader != null) { reader.close(); } } catch (Throwable ignored) {}
            try { if (in != null) { in.close(); } } catch (Throwable ignored) {}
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
                try { if (writer != null) { writer.close(); } } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
    }

    private void applyChannels(String text) {
        try {
            List<Channel> list = parseChannels(text);
            channels.clear();
            channels.addAll(list);
            final Map<String, String> categories = new HashMap<String, String>();
            final List<Channel> copy = new ArrayList<Channel>(list);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (listView != null) {
                            listView.setChannels(copy, categories);
                        }
                    } catch (Throwable ignored) {}
                }
            });
        } catch (Throwable ignored) {}
    }

    private List<Channel> parseChannels(String text) {
        List<Channel> list = new ArrayList<Channel>();
        if (text == null) {
            return list;
        }
        try {
            if (text.startsWith("﻿")) {
                text = text.substring(1);
            }
        } catch (Throwable ignored) {}
        String[] lines = text.split("\\r?\\n");
        for (String raw : lines) {
            try {
                String line = raw.trim();
                if (line.length() == 0 || line.startsWith("#")) {
                    continue;
                }
                String[] parts;
                if (line.indexOf(',') >= 0) {
                    parts = line.split(",", 2);
                } else if (line.indexOf('\t') >= 0) {
                    parts = line.split("\t", 2);
                } else {
                    continue;
                }
                if (parts.length < 2) {
                    continue;
                }
                String name = parts[0].trim();
                String url = parts[1].trim();
                if (name.length() == 0 || url.length() == 0) {
                    continue;
                }
                list.add(new Channel(name, url, ""));
            } catch (Throwable ignored) {}
        }
        return list;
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
            } catch (Throwable ignored) {}
        }
        return sb.toString();
    }

    private void toast(int resId) {
        try {
            Toast.makeText(this, getString(resId), Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {}
    }
}