package com.example.myapp;

import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/**
 * 实时定位工具：优先使用较新的缓存位置，否则同时监听 GPS / 网络 / 被动定位，
 * 拿到第一个可用坐标后立刻回调；超时则回退到缓存位置。全部使用系统 API。
 */
public class LocationHelper {

    public interface Callback {
        void onLocation(double lat, double lon, boolean fromCache);

        void onError(String message);
    }

    private static final long CACHE_VALID_MS = 2 * 60 * 1000L;
    private static final long TIMEOUT_MS = 15000L;

    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private LocationManager locationManager;
    private LocationListener listener;
    private Callback callback;
    private Location cached;
    private boolean finished = true;
    private Runnable timeoutTask;

    public LocationHelper(Context context) {
        Context app = null;
        try {
            app = (context == null) ? null : context.getApplicationContext();
        } catch (Throwable ignored) {
            app = null;
        }
        this.context = (app == null) ? context : app;
    }

    public void requestLocation(Callback cb) {
        try {
            stop();
            callback = cb;
            finished = false;
            cached = null;

            if (context == null) {
                finishError("定位服务不可用");
                return;
            }
            try {
                locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            } catch (Throwable t) {
                locationManager = null;
            }
            if (locationManager == null) {
                finishError("定位服务不可用");
                return;
            }

            cached = bestLastKnown();
            if (cached != null && (System.currentTimeMillis() - cached.getTime()) <= CACHE_VALID_MS) {
                finishLocation(cached, true);
                return;
            }

            listener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    try {
                        if (location != null && !finished) {
                            finishLocation(location, false);
                        }
                    } catch (Throwable ignored) {
                    }
                }

                @Override
                public void onStatusChanged(String provider, int status, Bundle extras) {
                }

                @Override
                public void onProviderEnabled(String provider) {
                }

                @Override
                public void onProviderDisabled(String provider) {
                }
            };

            boolean requested = false;
            requested |= requestFrom(LocationManager.GPS_PROVIDER);
            requested |= requestFrom(LocationManager.NETWORK_PROVIDER);
            requested |= requestFrom(LocationManager.PASSIVE_PROVIDER);

            if (!requested) {
                if (cached != null) {
                    finishLocation(cached, true);
                } else {
                    finishError("请开启系统定位服务");
                }
                return;
            }

            timeoutTask = new Runnable() {
                @Override
                public void run() {
                    try {
                        if (finished) {
                            return;
                        }
                        if (cached != null) {
                            finishLocation(cached, true);
                        } else {
                            finishError("定位超时，请重试或手动输入城市");
                        }
                    } catch (Throwable ignored) {
                    }
                }
            };
            handler.postDelayed(timeoutTask, TIMEOUT_MS);
        } catch (Throwable t) {
            finishError(messageOf(t));
        }
    }

    private boolean requestFrom(String provider) {
        try {
            if (locationManager == null || listener == null) {
                return false;
            }
            if (!locationManager.isProviderEnabled(provider)) {
                return false;
            }
            locationManager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private Location bestLastKnown() {
        Location best = null;
        try {
            if (locationManager == null) {
                return null;
            }
            String[] providers = new String[]{
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
            };
            for (int i = 0; i < providers.length; i++) {
                Location loc = null;
                try {
                    loc = locationManager.getLastKnownLocation(providers[i]);
                } catch (Throwable ignored) {
                    loc = null;
                }
                if (loc == null) {
                    continue;
                }
                if (best == null || loc.getTime() > best.getTime()) {
                    best = loc;
                }
            }
        } catch (Throwable ignored) {
        }
        return best;
    }

    private void finishLocation(Location loc, boolean fromCache) {
        if (finished) {
            return;
        }
        if (loc == null) {
            finishError("无法获取当前位置");
            return;
        }
        finished = true;
        removeUpdates();
        Callback cb = callback;
        callback = null;
        if (cb != null) {
            try {
                cb.onLocation(loc.getLatitude(), loc.getLongitude(), fromCache);
            } catch (Throwable ignored) {
            }
        }
    }

    private void finishError(String message) {
        if (finished) {
            return;
        }
        finished = true;
        removeUpdates();
        Callback cb = callback;
        callback = null;
        if (cb != null) {
            try {
                cb.onError(message);
            } catch (Throwable ignored) {
            }
        }
    }

    private void removeUpdates() {
        try {
            if (timeoutTask != null) {
                handler.removeCallbacks(timeoutTask);
                timeoutTask = null;
            }
        } catch (Throwable ignored) {
        }
        try {
            if (locationManager != null && listener != null) {
                locationManager.removeUpdates(listener);
            }
        } catch (Throwable ignored) {
        }
        listener = null;
    }

    public void stop() {
        try {
            finished = true;
            callback = null;
            removeUpdates();
        } catch (Throwable ignored) {
        }
    }

    private String messageOf(Throwable t) {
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