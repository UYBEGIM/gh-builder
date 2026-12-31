package com.example.cloudtv;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.ListView;
import android.widget.TextView;

/**
 * 支持下拉刷新的 ListView：列表滚动到顶部继续下拉时触发刷新回调。
 */
public class ChannelListView extends ListView {

    public interface OnRefreshListener {
        void onRefresh();
    }

    private OnRefreshListener listener;
    private boolean refreshing;
    private float startY;
    private float pullDistance;
    private int touchSlop;
    private TextView pullHeader;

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
            int density = context.getResources().getDisplayMetrics().densityPixels;
            int pad = (int) (16 * density);
            pullHeader.setPadding(0, pad, 0, pad);
            pullHeader.setVisibility(View.GONE);
            addHeaderView(pullHeader);
        } catch (Throwable ignored) {
        }
    }

    public void setOnRefreshListener(OnRefreshListener l) {
        this.listener = l;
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
                                if (listener != null) {
                                    listener.onRefresh();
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
}