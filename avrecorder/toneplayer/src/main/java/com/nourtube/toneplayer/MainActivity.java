package com.nourtube.toneplayer;

import android.app.Activity;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        TextView tv = new TextView(this);
        tv.setText("TONE PLAYER PLAYING");
        tv.setTextSize(32);
        tv.setPadding(60, 400, 60, 60);
        setContentView(tv);
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
        new Thread(new Runnable() { public void run() { play(); } }).start();
    }

    void play() {
        try {
            int sr = 44100;
            int buf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            AudioTrack at = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(new AudioFormat.Builder()
                    .setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(Math.max(buf, sr * 2))
                .setTransferMode(AudioTrack.MODE_STREAM).build();
            at.setVolume(1.0f);
            at.play();
            short[] chunk = new short[sr / 2];
            double phase = 0, step = 2 * Math.PI * 440.0 / sr;
            long frames = 45L * sr, written = 0;
            while (written < frames) {
                for (int k = 0; k < chunk.length; k++) {
                    chunk[k] = (short) (Math.sin(phase) * 28000);
                    phase += step;
                }
                int n = at.write(chunk, 0, chunk.length);
                if (n <= 0) break;
                written += n;
            }
            at.stop(); at.release();
        } catch (Exception ignored) {}
    }
}
