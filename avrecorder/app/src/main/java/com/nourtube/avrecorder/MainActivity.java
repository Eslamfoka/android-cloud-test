package com.nourtube.avrecorder;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {
    static final int REQ = 42;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        TextView tv = new TextView(this);
        tv.setText("AV recorder: waiting for consent");
        tv.setTextSize(20f);
        setContentView(tv);
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ && res == RESULT_OK && data != null) {
            Intent s = new Intent(this, RecService.class);
            s.setAction(RecService.ACTION_START);
            s.putExtra(RecService.EXTRA_CODE, res);
            s.putExtra(RecService.EXTRA_DATA, data);
            startForegroundService(s);
        }
        finish();
    }
}
