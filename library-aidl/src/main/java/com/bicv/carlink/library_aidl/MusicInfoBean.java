package com.bicv.carlink.library_aidl;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.Arrays;

/**
 * Created by Vergil on 2025/1/10.
 */
public class MusicInfoBean implements Parcelable {
    public String artistName;
    public String albumName;
    public String coverArt;
    public String lyrics;
    public long totalTimesMs;
    public String title;
    public String authorName;
    public String writerName;
    public String composerName;
    public int playingCurrentTimeMs;
    public boolean isFavorite;
    public boolean isPlaying;
    public byte[] cover;
    public boolean isDestroyed;
    public int appId;

    public MusicInfoBean(String artistName, String albumName, String coverArt, String lyrics, long totalTimesMs, String title, String authorName, String writerName, String composerName, int playingCurrentTimeMs, boolean isFavorite, boolean isPlaying) {
        this.artistName = artistName;
        this.albumName = albumName;
        this.coverArt = coverArt;
        this.lyrics = lyrics;
        this.totalTimesMs = totalTimesMs;
        this.title = title;
        this.authorName = authorName;
        this.writerName = writerName;
        this.composerName = composerName;
        this.playingCurrentTimeMs = playingCurrentTimeMs;
        this.isFavorite = isFavorite;
        this.isPlaying = isPlaying;
    }

    protected MusicInfoBean(Parcel in) {
        artistName = in.readString();
        albumName = in.readString();
        coverArt = in.readString();
        lyrics = in.readString();
        totalTimesMs = in.readLong();
        title = in.readString();
        authorName = in.readString();
        writerName = in.readString();
        composerName = in.readString();
        playingCurrentTimeMs = in.readInt();
        isFavorite = in.readByte() != 0;
        isPlaying = in.readByte() != 0;
        cover = in.createByteArray();
        isDestroyed = in.readByte() != 0;
        appId = in.readInt();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(artistName);
        dest.writeString(albumName);
        dest.writeString(coverArt);
        dest.writeString(lyrics);
        dest.writeLong(totalTimesMs);
        dest.writeString(title);
        dest.writeString(authorName);
        dest.writeString(writerName);
        dest.writeString(composerName);
        dest.writeInt(playingCurrentTimeMs);
        dest.writeByte((byte) (isFavorite ? 1 : 0));
        dest.writeByte((byte) (isPlaying ? 1 : 0));
        dest.writeByteArray(cover);
        dest.writeByte((byte) (isDestroyed ? 1 : 0));
        dest.writeInt(appId);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<MusicInfoBean> CREATOR = new Creator<MusicInfoBean>() {
        @Override
        public MusicInfoBean createFromParcel(Parcel in) {
            return new MusicInfoBean(in);
        }

        @Override
        public MusicInfoBean[] newArray(int size) {
            return new MusicInfoBean[size];
        }
    };

    @Override
    public String toString() {
        return "MusicInfoBean{" +
                "artistName='" + artistName + '\'' +
                ", albumName='" + albumName + '\'' +
                ", coverArt='" + coverArt + '\'' +
                ", lyrics='" + lyrics + '\'' +
                ", totalTimesMs=" + totalTimesMs +
                ", title='" + title + '\'' +
                ", authorName='" + authorName + '\'' +
                ", writerName='" + writerName + '\'' +
                ", composerName='" + composerName + '\'' +
                ", playingCurrentTimeMs=" + playingCurrentTimeMs +
                ", isFavorite=" + isFavorite +
                ", isPlaying=" + isPlaying +
                ", cover=" + Arrays.toString(cover) +
                ", isDestroyed=" + isDestroyed +
                ", appId=" + appId +
                '}';
    }
}
