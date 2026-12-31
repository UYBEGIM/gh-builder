package com.example.cloudtv;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * 频道数据模型：一行 "频道名,播放地址" 解析后的结果。
 */
public class Channel implements Parcelable {

    private final String name;
    private final String url;
    private final String category;

    public Channel(String name, String url, String category) {
        this.name = name;
        this.url = url;
        this.category = category;
    }

    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public String getCategory() {
        return category;
    }

    @Override
    public String toString() {
        return name + "," + url;
    }

    @Override
    public boolean equals(Object o) {
        try {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Channel)) {
                return false;
            }
            Channel other = (Channel) o;
            return url != null && url.equals(other.url);
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public int hashCode() {
        try {
            return url != null ? url.hashCode() : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static final Creator<Channel> CREATOR = new Creator<Channel>() {
        @Override
        public Channel createFromParcel(Parcel source) {
            try {
                String name = source.readString();
                String url = source.readString();
                String category = source.readString();
                return new Channel(name, url, category);
            } catch (Throwable t) {
                return new Channel("", "", "");
            }
        }

        @Override
        public Channel[] newArray(int size) {
            return new Channel[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        try {
            dest.writeString(name);
            dest.writeString(url);
            dest.writeString(category);
        } catch (Throwable ignored) {
        }
    }
}