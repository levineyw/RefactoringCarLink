package com.bicv.carlink.record;

import android.annotation.SuppressLint;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.util.Log;

import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;

import java.util.concurrent.atomic.AtomicInteger;

public class CarlinkCustomAudioRecord extends Thread {
    private static final String TAG = "CarlinkCustomAudioRecord";
    private static final AtomicInteger sId = new AtomicInteger(0);
    private final String mTag = TAG + "-" + sId.incrementAndGet();
    private AudioRecord mAudioRecord;
    private UCarCommon.AudioFormat mAudioFormat;
    private final boolean mSupportStereoRecord = true;
    private int mAudioBufSize = 0;
    public static final int MAX_RETRY_COUNT = 15;
    private static final long INTERVAL_RETRY = 10L;
    private volatile boolean mIsRunning = false;

    private boolean initBuffer() {
        boolean result;
        if (AudioFormat.CHANNEL_IN_STEREO == mAudioFormat.getChannelConfig()) {
            mAudioBufSize = AudioRecord.getMinBufferSize(
                    mSupportStereoRecord ? mAudioFormat.getSampleRate() : mAudioFormat.getSampleRate() * 2,
                    mSupportStereoRecord ? mAudioFormat.getChannelConfig() : AudioFormat.CHANNEL_IN_MONO,
                    mAudioFormat.getEncodingFormat());
        } else {
            mAudioBufSize = AudioRecord.getMinBufferSize(
                    mAudioFormat.getSampleRate(),
                    mAudioFormat.getChannelConfig(),
                    mAudioFormat.getEncodingFormat());
        }
        result = mAudioBufSize != AudioRecord.ERROR_BAD_VALUE;
        if (!result) {
            Log.e(mTag, "initBuffer error!");
        }
        return result;
    }

    private AudioRecord.Builder createAudioRecordBuilder() {
        AudioFormat.Builder audioFormatBuilder = new AudioFormat.Builder();
        if (AudioFormat.CHANNEL_IN_STEREO == mAudioFormat.getChannelConfig()) {
            audioFormatBuilder.setSampleRate(mSupportStereoRecord ? mAudioFormat.getSampleRate() : mAudioFormat.getSampleRate() * 2)
                    .setChannelMask(mSupportStereoRecord ? mAudioFormat.getChannelConfig() : AudioFormat.CHANNEL_IN_MONO);
        } else {
            audioFormatBuilder.setSampleRate(mAudioFormat.getSampleRate())
                    .setChannelMask(mAudioFormat.getChannelConfig());
        }
        @SuppressLint("WrongConstant") AudioFormat format = audioFormatBuilder.setEncoding(mAudioFormat.getEncodingFormat())
                .build();
        return new AudioRecord.Builder()
                .setAudioFormat(format)
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setBufferSizeInBytes(mAudioBufSize);
    }

    public void startRecording(UCarCommon.AudioFormat format, boolean isCallActive, boolean isAiActive) {
        Log.d(mTag, "startRecorder: isCallActive: " + isCallActive + ", isAiActive: " + isAiActive);
        //onStartRecorder为开始录制，需车厂自己创建AudioRecord进行录制并且通过sendMicRecordData传输音频数据到手机
        mAudioFormat = format;
        // 车厂可以在此调整为自己所需的配置，且需要做回声消除，降噪
        if (initBuffer() && null == mAudioRecord) {
            AudioRecord.Builder builder = createAudioRecordBuilder();
            try {
                mAudioRecord = builder.build();
            } catch (UnsupportedOperationException e) {
                try {
                    mAudioRecord = builder.build();
                } catch (UnsupportedOperationException exception) {
                    Log.w(mTag, "initRecorder failed", exception);
                    return;
                }
            }
            mIsRunning = true;
            start();
        }
    }

    @Override
    public void run() {
        Log.i(mTag, "custom audio recorder start");
        if (mAudioRecord.getState() != AudioRecord.STATE_UNINITIALIZED) {
            Log.d(mTag, "run: ");
        }
        Log.i(mTag, "car audio recorder thread start");
        int retryCount = MAX_RETRY_COUNT;
        while (0 < retryCount-- && mIsRunning) {
            mAudioRecord.startRecording();
            if (mAudioRecord.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
                try {
                    Thread.sleep(INTERVAL_RETRY);
                } catch (IllegalArgumentException | InterruptedException e) {
                    Log.e(mTag, "sleep duration start recording error.", e);
                    break;
                }
                continue;
            }
            break;
        }

        if (mAudioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
            int size = mAudioBufSize / 2;
            short[] samples = new short[size];
            while (mIsRunning) {
                int bufferRead = mAudioRecord.read(samples, 0, size);
                if (bufferRead > 0) {
                    Log.v(mTag, "custom record sendData, bodyLen: " + bufferRead);
                    UCarAdapter.getInstance().sendMicRecordData(bufferRead, samples, 0);
                }
            }
        }

        mAudioRecord.release();
        mAudioRecord = null;
        mIsRunning = false;
        Log.d(mTag, "custom audio record released.");
    }

    public void stopRecording() {
        Log.d(mTag, "stopRecorder: ");
        mIsRunning = false;
        interrupt();
    }
}
