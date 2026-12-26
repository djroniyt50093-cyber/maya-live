package app.maya.live;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class EyeOverlayService extends Service {
    private WindowManager wm;
    private ItachiEyeView eyeView;
    private LinearLayout glassPanel;
    private TextView panelText;
    private WindowManager.LayoutParams eyeParams;
    private WindowManager.LayoutParams panelParams;
    private boolean panelVisible = false;
    private GeminiLiveClient liveClient;
    private AudioTrack audioTrack;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public void onCreate() {
        super.onCreate();
        startForegroundNotif();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        setupAudioTrack();
        setupEyeOverlay();
        setupGlassPanel();
    }

    private void startForegroundNotif() {
        String cid = "maya_live_channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(cid, "Maya Live", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ?
                new Notification.Builder(this, cid) : new Notification.Builder(this);
        b.setContentTitle("Maya Live Active")
         .setContentText("Itachi Spatial Eye Overlay is running")
         .setSmallIcon(R.drawable.ic_launcher_maya);
        startForeground(101, b.build());
    }

    private void setupAudioTrack() {
        int buf = AudioTrack.getMinBufferSize(24000, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        audioTrack = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(24000)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build())
                .setBufferSizeInBytes(Math.max(buf, 4096))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build();
        audioTrack.play();
    }

    private void setupEyeOverlay() {
        eyeView = new ItachiEyeView(this);
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ?
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                WindowManager.LayoutParams.TYPE_PHONE;
        eyeParams = new WindowManager.LayoutParams(
                170, 170, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        eyeParams.gravity = Gravity.TOP | Gravity.START;
        eyeParams.x = 60;
        eyeParams.y = 260;

        eyeView.setOnTouchListener(new View.OnTouchListener() {
            int initX, initY;
            float touchX, touchY;
            long downTime;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initX = eyeParams.x;
                        initY = eyeParams.y;
                        touchX = event.getRawX();
                        touchY = event.getRawY();
                        downTime = System.currentTimeMillis();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        eyeParams.x = initX + (int) (event.getRawX() - touchX);
                        eyeParams.y = initY + (int) (event.getRawY() - touchY);
                        wm.updateViewLayout(eyeView, eyeParams);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (System.currentTimeMillis() - downTime < 220) {
                            toggleGlassPanel();
                        }
                        return true;
                }
                return false;
            }
        });

        wm.addView(eyeView, eyeParams);
    }

    private void setupGlassPanel() {
        glassPanel = new LinearLayout(this);
        glassPanel.setOrientation(LinearLayout.VERTICAL);
        glassPanel.setPadding(36, 28, 36, 28);

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor("#CC0D111A"));
        gd.setCornerRadius(32f);
        gd.setStroke(2, Color.parseColor("#66FF2A4A"));
        glassPanel.setBackground(gd);

        TextView title = new TextView(this);
        title.setText("MAYA SPATIAL OVERVIEW");
        title.setTextColor(Color.parseColor("#FF4D6D"));
        title.setTextSize(13f);
        glassPanel.addView(title);

        ScrollView scroll = new ScrollView(this);
        panelText = new TextView(this);
        panelText.setText("Ready. Tap eye to connect Gemini Live (Female Voice: Aoede).");
        panelText.setTextColor(Color.WHITE);
        panelText.setTextSize(14f);
        panelText.setPadding(0, 14, 0, 0);
        scroll.addView(panelText);
        glassPanel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 280));

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ?
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                WindowManager.LayoutParams.TYPE_PHONE;
        panelParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        panelParams.y = 120;
    }

    private void toggleGlassPanel() {
        if (panelVisible) {
            wm.removeView(glassPanel);
            panelVisible = false;
            eyeView.setState(0);
        } else {
            wm.addView(glassPanel, panelParams);
            panelVisible = true;
            eyeView.setState(1);
            connectGeminiIfNeeded();
        }
    }

    private void connectGeminiIfNeeded() {
        if (liveClient != null) return;
        SharedPreferences sp = getSharedPreferences("maya_prefs", MODE_PRIVATE);
        String key = sp.getString("gemini_api_key", "");
        if (key.isEmpty()) {
            panelText.setText("API Key missing! Open Maya Live app and save your Gemini API Key.");
            return;
        }
        panelText.setText("Connecting to Gemini Live...");
        liveClient = new GeminiLiveClient(new GeminiLiveClient.Listener() {
            @Override
            public void onConnected() {
                handler.post(() -> {
                    eyeView.setState(2);
                    panelText.setText("Connected to Gemini Live (Aoede). Ready!");
                });
            }

            @Override
            public void onAudioChunk(byte[] pcm24k) {
                if (audioTrack != null) audioTrack.write(pcm24k, 0, pcm24k.length);
            }

            @Override
            public void onTextChunk(String text) {
                handler.post(() -> panelText.append("\n" + text));
            }

            @Override
            public void onError(String err) {
                handler.post(() -> {
                    eyeView.setState(0);
                    panelText.setText("Error: " + err);
                });
            }

            @Override
            public void onClosed() {
                handler.post(() -> eyeView.setState(0));
            }
        });
        liveClient.connect(key);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (liveClient != null) liveClient.close();
        if (audioTrack != null) {
            audioTrack.stop();
            audioTrack.release();
        }
        if (eyeView != null && eyeView.isAttachedToWindow()) wm.removeView(eyeView);
        if (glassPanel != null && glassPanel.isAttachedToWindow()) wm.removeView(glassPanel);
    }
}
