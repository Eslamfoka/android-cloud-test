package com.nourtube.avrecorder;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioPlaybackCaptureConfiguration;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Surface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;

public class RecService extends Service {
    public static final String ACTION_START = "com.nourtube.avrecorder.START";
    public static final String ACTION_STOP = "com.nourtube.avrecorder.STOP";
    public static final String EXTRA_CODE = "code";
    public static final String EXTRA_DATA = "data";

    MediaProjection proj;
    VirtualDisplay vd;
    MediaRecorder rec;
    AudioRecord ar;
    Thread audioThread;
    volatile boolean running = false;
    File videoFile, audioFile, statusFile;
    long audioBytes = 0;
    int audioMax = 0;
    String audioErr = "";
    long t0 = 0;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && ACTION_STOP.equals(i.getAction())) {
            stopAll();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (i != null && ACTION_START.equals(i.getAction())) {
            t0 = System.currentTimeMillis();
            videoFile = new File(getFilesDir(), "rec.mp4");
            audioFile = new File(getFilesDir(), "audio.pcm");
            statusFile = new File(getFilesDir(), "status.txt");
            writeStatus("service started");
            NotificationChannel ch = new NotificationChannel("rec", "Recording", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
            Notification n = new Notification.Builder(this, "rec")
                    .setContentTitle("AV recording")
                    .setSmallIcon(android.R.drawable.presence_video_online)
                    .build();
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            int code = i.getIntExtra(EXTRA_CODE, 0);
            Intent data = i.getParcelableExtra(EXTRA_DATA);
            MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            proj = mpm.getMediaProjection(code, data);
            proj.registerCallback(new MediaProjection.Callback() {
                @Override public void onStop() { stopAll(); }
            }, new Handler(Looper.getMainLooper()));
            try {
                startVideo();
                startAudio();
                running = true;
                writeStatus("recording started");
            } catch (Exception e) {
                writeStatus("error: " + e);
            }
        }
        return START_NOT_STICKY;
    }

    void startVideo() throws Exception {
        rec = new MediaRecorder();
        rec.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        rec.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        rec.setVideoSize(720, 1280);
        rec.setVideoFrameRate(30);
        rec.setVideoEncodingBitRate(4000000);
        rec.setOutputFile(videoFile.getAbsolutePath());
        rec.prepare();
        Surface s = rec.getSurface();
        vd = proj.createVirtualDisplay("rec", 720, 1280, 160,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, s, null, null);
        rec.start();
    }

    void startAudio() {
        int rate = 44100, ch = AudioFormat.CHANNEL_IN_STEREO, fmt = AudioFormat.ENCODING_PCM_16BIT;
        int min = AudioRecord.getMinBufferSize(rate, ch, fmt);
        AudioPlaybackCaptureConfiguration cfg = new AudioPlaybackCaptureConfiguration.Builder(proj)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .build();
        AudioFormat af = new AudioFormat.Builder().setSampleRate(rate).setChannelMask(ch).setEncoding(fmt).build();
        try {
            ar = new AudioRecord.Builder()
                    .setAudioFormat(af)
                    .setBufferSizeInBytes(min * 2)
                    .setAudioPlaybackCaptureConfig(cfg)
                    .build();
        } catch (Exception e) {
            audioErr = "build: " + e;
            writeStatus("audio build failed: " + e);
            return;
        }
        if (ar.getState() != AudioRecord.STATE_INITIALIZED) {
            audioErr = "AudioRecord STATE_UNINITIALIZED (playback capture denied)";
            writeStatus(audioErr);
            ar = null;
            return;
        }
        ar.startRecording();
        writeStatus("audio capture started, minBuf=" + min);
        audioThread = new Thread(new Runnable() {
            @Override public void run() {
                byte[] buf = new byte[8192];
                try {
                    FileOutputStream fos = new FileOutputStream(audioFile);
                    while (running) {
                        int n = ar.read(buf, 0, buf.length);
                        if (n > 0) {
                            fos.write(buf, 0, n);
                            audioBytes += n;
                            for (int k = 0; k + 1 < n; k += 2) {
                                int v = Math.abs((short) ((buf[k + 1] << 8) | (buf[k] & 0xff)));
                                if (v > audioMax) audioMax = v;
                            }
                        }
                    }
                    fos.close();
                } catch (Exception e) {
                    audioErr = "read: " + e;
                }
            }
        });
        audioThread.start();
    }

    synchronized void stopAll() {
        if (!running && proj == null) return;
        running = false;
        if (audioThread != null) { try { audioThread.join(3000); } catch (InterruptedException ignored) {} }
        if (ar != null) { try { ar.stop(); ar.release(); } catch (Exception ignored) {} ar = null; }
        if (rec != null) { try { rec.stop(); } catch (Exception ignored) {} try { rec.release(); } catch (Exception ignored) {} rec = null; }
        if (vd != null) { try { vd.release(); } catch (Exception ignored) {} vd = null; }
        if (proj != null) { try { proj.stop(); } catch (Exception ignored) {} proj = null; }
        writeStatus("stopped. audioBytes=" + audioBytes + " audioMax=" + audioMax
                + " audioErr=" + audioErr
                + " videoBytes=" + (videoFile.exists() ? videoFile.length() : -1)
                + " durationMs=" + (System.currentTimeMillis() - t0));
    }

    void writeStatus(String line) {
        try {
            FileWriter w = new FileWriter(statusFile, true);
            w.write((System.currentTimeMillis() - t0) + "ms " + line + "\n");
            w.close();
        } catch (Exception ignored) {}
    }
}
