package com.example.cloudtv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import java.util.ArrayList;
import java.util.List;

public class PlayerActivity extends Activity {

    public static final String EXTRA_CHANNEL_NAME = "extra_channel_name";
    public static final String EXTRA_CHANNEL_URL = "extra_channel_url";
    public static final String EXTRA_CHANNEL_INDEX = "extra_channel_index";
    public static final String EXTRA_CHANNEL_COUNT = "extra_channel_count";
    public static final String EXTRA_CHANNEL_LIST = "extra_channel_list";

    private static final String PREF_NAME = "cloudtv_prefs";
    private static final String KEY_LAST_WATCHED = "last_watched";

    private VideoView videoView;
    private TextView textChannelName;
    private TextView textLoading;
    private TextView textError;
    private Button btnRetry;
    private Button btnPrev;
    private Button btnNext;
    private Button btnFav;
    private Button btnFullscreen;

    private List<Channel> channelList = new ArrayList<Channel>();
    private int currentIndex = -1;
    private boolean fullscreen = false;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_player);
            prefs = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            initViews();
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            parseChannelsFromIntent();
            if (channelList.isEmpty()) {
                showError(getString(R.string.error_play));
                return;
            }
            int index = getIntent().getIntExtra(EXTRA_CHANNEL_INDEX, -1);
            if (index < 0 || index >= channelList.size()) {
                index = 0;
            }
            currentIndex = index;
            playCurrent();
        } catch (Throwable t) {
            try {
                showError(getString(R.string.error_play));
            } catch (Throwable ignored) {
            }
        }
    }

    private void initViews() {
        videoView = findViewById(R.id.videoView);
        textChannelName = findViewById(R.id.textChannelName);
        textLoading = findViewById(R.id.textLoading);
        textError = findViewById(R.id.textError);
        btnRetry = findViewById(R.id.btnRetry);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        btnFav = findViewById(R.id.btnFav);
        btnFullscreen = findViewById(R.id.btnFullscreen);

        // 给 VideoView 配备系统原生媒体控制器，避免部分机型/流缺少控制器导致无法开始播放
        try {
            MediaController controller = new MediaController(this);
            videoView.setMediaController(controller);
        } catch (Throwable ignored) {
        }

        btnRetry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    if (currentIndex >= 0 && currentIndex < channelList.size()) {
                        playCurrent();
                    } else {
                        finish();
                    }
                } catch (Throwable ignored) {
                }
            }
        });
        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    switchChannel(-1);
                } catch (Throwable ignored) {
                }
            }
        });
        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    switchChannel(1);
                } catch (Throwable ignored) {
                }
            }
        });
        btnFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    toggleFav();
                } catch (Throwable ignored) {
                }
            }
        });
        btnFullscreen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    toggleFullscreen();
                } catch (Throwable ignored) {
                }
            }
        });
        videoView.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override
            public boolean onError(MediaPlayer mp, int what, int extra) {
                showError(getString(R.string.error_play));
                return true;
            }
        });
        videoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override
            public void onPrepared(MediaPlayer mp) {
                try {
                    hideError();
                    textLoading.setVisibility(View.GONE);
                    videoView.start();
                } catch (Throwable ignored) {
                }
            }
        });
        videoView.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            @Override
            public void onCompletion(MediaPlayer mp) {
                try {
                    showError(getString(R.string.error_play));
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private void parseChannelsFromIntent() {
        try {
            Intent intent = getIntent();
            if (intent == null) {
                return;
            }
            String list = intent.getStringExtra(EXTRA_CHANNEL_LIST);
            if (list != null && list.trim().length() > 0) {
                String[] lines = list.split("\n");
                for (String raw : lines) {
                    try {
                        String line = raw.trim();
                        if (line.length() == 0) {
                            continue;
                        }
                        String[] parts = line.split("\t", 2);
                        if (parts.length < 2) {
                            continue;
                        }
                        channelList.add(new Channel(parts[0].trim(), parts[1].trim(), ""));
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (channelList.isEmpty()) {
                String name = intent.getStringExtra(EXTRA_CHANNEL_NAME);
                String url = intent.getStringExtra(EXTRA_CHANNEL_URL);
                if (name != null && url != null) {
                    channelList.add(new Channel(name, url, ""));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private Channel currentChannel() {
        if (currentIndex >= 0 && currentIndex < channelList.size()) {
            return channelList.get(currentIndex);
        }
        return null;
    }

    private void switchChannel(int delta) {
        try {
            if (channelList.isEmpty()) {
                return;
            }
            int next = currentIndex + delta;
            if (next < 0) {
                next = channelList.size() - 1;
            } else if (next >= channelList.size()) {
                next = 0;
            }
            currentIndex = next;
            playCurrent();
            toast(R.string.playing);
        } catch (Throwable ignored) {
        }
    }

    private void playCurrent() {
        try {
            Channel ch = currentChannel();
            if (ch == null) {
                showError(getString(R.string.channel_not_found));
                return;
            }
            if (ch.getUrl() == null || ch.getUrl().trim().length() == 0) {
                showError(getString(R.string.error_play));
                return;
            }
            hideError();
            textLoading.setVisibility(View.VISIBLE);
            textChannelName.setText(ch.getName());
            prefs.edit().putString(KEY_LAST_WATCHED, ch.getName()).apply();
            updateFavButton();
            if (!isNetworkAvailable()) {
                showError(getString(R.string.no_network));
                return;
            }
            try {
                videoView.stopPlayback();
            } catch (Throwable ignored) {
            }
            Uri uri;
            try {
                uri = Uri.parse(ch.getUrl().trim());
            } catch (Throwable t) {
                showError(getString(R.string.error_play));
                return;
            }
            if (uri == null) {
                showError(getString(R.string.error_play));
                return;
            }
            videoView.setVideoURI(uri);
            videoView.requestFocus();
            // 部分直播流需要显式触发一次 prepare，确保 OnPrepared 回调被触发
            try {
                videoView.prepare();
            } catch (Throwable ignored) {
            }
        } catch (Throwable t) {
            showError(getString(R.string.error_play));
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

    private void toggleFav() {
        try {
            Channel ch = currentChannel();
            if (ch == null) {
                return;
            }
            if (isFav(ch.getName())) {
                prefs.edit().remove("fav_" + ch.getName()).apply();
                toast(R.string.fav_removed);
            } else {
                prefs.edit().putString("fav_" + ch.getName(), "1").apply();
                toast(R.string.fav_added);
            }
            updateFavButton();
        } catch (Throwable ignored) {
        }
    }

    private boolean isFav(String name) {
        try {
            return prefs.getString("fav_" + name, null) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private void updateFavButton() {
        try {
            Channel ch = currentChannel();
            if (ch == null || btnFav == null) {
                return;
            }
            btnFav.setText(isFav(ch.getName()) ? getString(R.string.unfav) : getString(R.string.fav));
        } catch (Throwable ignored) {
        }
    }

    private void toggleFullscreen() {
        try {
            fullscreen = !fullscreen;
            if (fullscreen) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                btnFullscreen.setText(R.string.exit_fullscreen);
            } else {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                btnFullscreen.setText(R.string.fullscreen);
            }
        } catch (Throwable ignored) {
        }
    }

    private void showError(String msg) {
        try {
            textLoading.setVisibility(View.GONE);
            textError.setVisibility(View.VISIBLE);
            textError.setText(msg);
            btnRetry.setVisibility(View.VISIBLE);
            try {
                videoView.stopPlayback();
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }

    private void hideError() {
        try {
            textError.setVisibility(View.GONE);
            btnRetry.setVisibility(View.GONE);
        } catch (Throwable ignored) {
        }
    }

    private void toast(int resId) {
        try {
            Toast.makeText(this, getString(resId), Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            if (videoView != null && videoView.isPlaying()) {
                videoView.pause();
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            if (videoView != null && currentIndex >= 0 && !textError.isShown()) {
                videoView.resume();
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (videoView != null) {
                videoView.stopPlayback();
            }
        } catch (Throwable ignored) {
        }
    }
}