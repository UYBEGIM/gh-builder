package com.example.cloudtv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 支持下拉刷新的频道列表：列表滚动到顶部继续下拉时触发刷新回调。
 * 同时支持按关键字过滤频道（供主页搜索框使用）。
 */
public class ChannelListView extends ListView {

    public interface OnRefreshListener {
        void onRefresh();
    }

    public interface OnItemClickListener {
        void onItemClick(Channel channel, int position);
    }

    public interface OnFavToggleListener {
        void onFavToggled(String name, boolean fav);
    }

    private OnRefreshListener refreshListener;
    private OnItemClickListener itemClickListener;
    private OnFavToggleListener favToggleListener;

    private boolean refreshing;
    private float startY;
    private float pullDistance;
    private int touchSlop;
    private TextView pullHeader;
    private TextView errorHeader;

    private final List<Channel> allChannels = new ArrayList<Channel>();
    private final List<Channel> displayChannels = new ArrayList<Channel>();
    private final Map<String, String> categoryMap = new HashMap<String, String>();
    private String lastWatched;
    private String currentKeyword = "";
    private ChannelAdapter adapter;

    public ChannelListView(Context context) {
        super(context);
        init(context);
    }

    public ChannelListView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ChannelListView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        try {
            touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
            pullHeader = new TextView(context);
            pullHeader.setGravity(Gravity.CENTER);
            pullHeader.setTextColor(context.getResources().getColor(R.color.text_secondary));
            float density = context.getResources().getDisplayMetrics().density;
            int pad = (int) (16 * density);
            pullHeader.setPadding(0, pad, 0, pad);
            pullHeader.setVisibility(View.GONE);
            addHeaderView(pullHeader);

            errorHeader = new TextView(context);
            errorHeader.setGravity(Gravity.CENTER);
            errorHeader.setTextColor(context.getResources().getColor(R.color.error_text));
            errorHeader.setPadding(0, pad, 0, pad);
            errorHeader.setVisibility(View.GONE);
            addHeaderView(errorHeader);

            adapter = new ChannelAdapter(context);
            setAdapter(adapter);
        } catch (Throwable ignored) {
        }
    }

    public void setOnRefreshListener(OnRefreshListener l) {
        this.refreshListener = l;
    }

    public void setOnItemClickListener(OnItemClickListener l) {
        this.itemClickListener = l;
    }

    public void setOnFavToggleListener(OnFavToggleListener l) {
        this.favToggleListener = l;
    }

    /** 刷新结束，隐藏下拉提示 */
    public void setRefreshing(boolean state) {
        try {
            this.refreshing = state;
            if (pullHeader != null) {
                if (state) {
                    pullHeader.setText(getContext().getString(R.string.pull_refreshing));
                    pullHeader.setVisibility(View.VISIBLE);
                } else {
                    pullHeader.setVisibility(View.GONE);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public boolean isRefreshing() {
        return refreshing;
    }

    private void resetPull() {
        pullDistance = 0f;
        startY = 0f;
        if (!refreshing && pullHeader != null) {
            pullHeader.setVisibility(View.GONE);
        }
    }

    /** 填充频道列表数据并刷新界面 */
    public void setChannels(List<Channel> list, Map<String, String> categories) {
        try {
            allChannels.clear();
            categoryMap.clear();
            if (list != null) {
                allChannels.addAll(list);
            }
            if (categories != null) {
                categoryMap.putAll(categories);
            }
            applyFilter();
            hideError();
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 按关键字过滤频道；关键字为空时展示全部频道。
     */
    public void setFilter(String keyword) {
        try {
            currentKeyword = keyword == null ? "" : keyword.trim();
            applyFilter();
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
        } catch (Throwable ignored) {
        }
    }

    private void applyFilter() {
        displayChannels.clear();
        try {
            if (currentKeyword.length() == 0) {
                displayChannels.addAll(allChannels);
            } else {
                String kw = currentKeyword.toLowerCase();
                for (Channel c : allChannels) {
                    try {
                        String name = c.getName();
                        if (name != null && name.toLowerCase().contains(kw)) {
                            displayChannels.add(c);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 当前展示的频道数量 */
    public int getFilteredCount() {
        return displayChannels.size();
    }

    /** 标记最近观看的频道，用于列表高亮 */
    public void setLastWatched(String name) {
        try {
            this.lastWatched = name;
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
        } catch (Throwable ignored) {
        }
    }

    /** 在列表顶部展示错误信息 */
    public void showError(String msg) {
        try {
            if (pullHeader != null) {
                pullHeader.setVisibility(View.GONE);
            }
            if (errorHeader != null) {
                errorHeader.setText(msg == null ? "" : msg);
                errorHeader.setVisibility(View.VISIBLE);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 隐藏列表顶部的错误信息 */
    public void hideError() {
        try {
            if (errorHeader != null) {
                errorHeader.setVisibility(View.GONE);
            }
        } catch (Throwable ignored) {
        }
    }

    private boolean isFav(String name) {
        try {
            SharedPreferences prefs = getContext().getSharedPreferences("cloudtv_prefs", Context.MODE_PRIVATE);
            return prefs != null && prefs.getString("fav_" + name, null) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private void toggleFav(String name) {
        try {
            SharedPreferences prefs = getContext().getSharedPreferences("cloudtv_prefs", Context.MODE_PRIVATE);
            if (prefs == null) {
                return;
            }
            if (isFav(name)) {
                prefs.edit().remove("fav_" + name).apply();
                if (favToggleListener != null) {
                    favToggleListener.onFavToggled(name, false);
                }
            } else {
                prefs.edit().putString("fav_" + name, "1").apply();
                if (favToggleListener != null) {
                    favToggleListener.onFavToggled(name, true);
                }
            }
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        try {
            int action = event.getActionMasked();
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    if (getScrollY() <= 0) {
                        startY = event.getY();
                    }
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (startY != 0f && getScrollY() <= 0) {
                        float dy = event.getY() - startY;
                        if (dy > 0f) {
                            pullDistance = dy;
                            if (!refreshing && pullDistance > touchSlop) {
                                setRefreshing(true);
                                if (refreshListener != null) {
                                    refreshListener.onRefresh();
                                }
                            }
                        }
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    resetPull();
                    break;
                default:
                    break;
            }
        } catch (Throwable ignored) {
        }
        return super.onTouchEvent(event);
    }

    private class ChannelAdapter extends BaseAdapter {

        private final LayoutInflater inflater;

        ChannelAdapter(Context context) {
            this.inflater = LayoutInflater.from(context);
        }

        @Override
        public int getCount() {
            return displayChannels.size();
        }

        @Override
        public Object getItem(int position) {
            if (position >= 0 && position < displayChannels.size()) {
                return displayChannels.get(position);
            }
            return null;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View row = convertView;
            try {
                if (row == null) {
                    row = inflater.inflate(R.layout.item_channel, parent, false);
                }
                Channel channel = displayChannels.get(position);
                TextView nameView = row.findViewById(R.id.textChannelName);
                TextView categoryView = row.findViewById(R.id.textChannelCategory);
                if (nameView != null) {
                    String name = channel.getName();
                    String prefix = isFav(name) ? "\u2605 " : "";
                    if (name != null && name.equals(lastWatched)) {
                        nameView.setTextColor(getContext().getResources().getColor(R.color.text_primary));
                    } else {
                        nameView.setTextColor(getContext().getResources().getColor(R.color.text));
                    }
                    nameView.setText(prefix + (name == null ? "" : name));
                }
                if (categoryView != null) {
                    String category = channel.getCategory();
                    if (category == null || category.length() == 0) {
                        category = categoryMap.get(channel.getName());
                    }
                    categoryView.setText(category == null ? "" : category);
                }
            } catch (Throwable ignored) {
            }
            return row;
        }
    }
}