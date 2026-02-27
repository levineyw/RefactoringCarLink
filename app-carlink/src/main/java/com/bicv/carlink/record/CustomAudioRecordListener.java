package com.bicv.carlink.record;

import com.ucar.vehiclesdk.ICarAudioRecorderListener;
import com.ucar.vehiclesdk.UCarCommon;

public class CustomAudioRecordListener implements ICarAudioRecorderListener {
    private CarlinkCustomAudioRecord mCustomAudioRecorder;
    @Override
    public void onStartRecorder(UCarCommon.AudioFormat format, boolean isCallActive, boolean isAiActive) {
        if (mCustomAudioRecorder != null) {
            mCustomAudioRecorder.stopRecording();
        }

        mCustomAudioRecorder = new CarlinkCustomAudioRecord();
        mCustomAudioRecorder.startRecording(format, isCallActive, isAiActive);
    }

    @Override
    public void onStopRecorder() {
        if (mCustomAudioRecorder != null) {
            mCustomAudioRecorder.stopRecording();
            mCustomAudioRecorder = null;
        }
    }
}
