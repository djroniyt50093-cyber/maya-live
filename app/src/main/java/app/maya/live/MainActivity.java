package app.maya.live;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {
    private EditText apiInput;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("maya_prefs", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#07090F"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 72, 48, 72);

        TextView title = new TextView(this);
        title.setText("MAYA LIVE // ITACHI SPATIAL");
        title.setTextColor(Color.parseColor("#FF3355"));
        title.setTextSize(22f);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Setup Gemini API Key & Permissions (Female Voice: Aoede)");
        sub.setTextColor(Color.parseColor("#B0B8C8"));
        sub.setTextSize(13f);
        sub.setPadding(0, 8, 0, 28);
        root.addView(sub);

        TextView apiLabel = new TextView(this);
        apiLabel.setText("Gemini API Key:");
        apiLabel.setTextColor(Color.WHITE);
        apiLabel.setPadding(0, 8, 0, 10);
        root.addView(apiLabel);

        apiInput = new EditText(this);
        apiInput.setHint("Paste AIza... key here");
        apiInput.setText(prefs.getString("gemini_api_key", ""));
        apiInput.setTextColor(Color.WHITE);
        apiInput.setHintTextColor(Color.parseColor("#667085"));
        apiInput.setPadding(28, 24, 28, 24);
        GradientDrawable box = new GradientDrawable();
        box.setColor(Color.parseColor("#121622"));
        box.setCornerRadius(20f);
        box.setStroke(2, Color.parseColor("#33FF3355"));
        apiInput.setBackground(box);
        root.addView(apiInput);

        root.addView(makeBtn("Save API Key", v -> {
            prefs.edit().putString("gemini_api_key", apiInput.getText().toString().trim()).apply();
            Toast.makeText(this, "API Key Saved!", Toast.LENGTH_SHORT).show();
        }));

        TextView permLabel = new TextView(this);
        permLabel.setText("Permissions:");
        permLabel.setTextColor(Color.WHITE);
        permLabel.setPadding(0, 28, 0, 8);
        root.addView(permLabel);

        root.addView(makeBtn("1. Microphone Permission", v -> requestMic()));
        root.addView(makeBtn("2. Overlay Permission (Itachi Eye)", v -> openOverlaySettings()));
        root.addView(makeBtn("3. Accessibility Permission", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        root.addView(makeBtn("4. Notification Access Permission", v -> startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))));

        Button startBtn = makeBtn("LAUNCH ITACHI EYE OVERLAY", v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Enable Overlay permission first!", Toast.LENGTH_SHORT).show();
                openOverlaySettings();
                return;
            }
            Intent svc = new Intent(this, EyeOverlayService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svc);
            } else {
                startService(svc);
            }
            Toast.makeText(this, "Itachi Eye Overlay Started!", Toast.LENGTH_SHORT).show();
        });
        GradientDrawable startBg = new GradientDrawable();
        startBg.setColor(Color.parseColor("#CCFF2A4A"));
        startBg.setCornerRadius(24f);
        startBtn.setBackground(startBg);
        root.addView(startBtn);

        scroll.addView(root);
        setContentView(scroll);
    }

    private Button makeBtn(String text, android.view.View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor("#181D2B"));
        gd.setCornerRadius(20f);
        gd.setStroke(2, Color.parseColor("#44FF3355"));
        b.setBackground(gd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 12, 0, 12);
        b.setLayoutParams(lp);
        b.setOnClickListener(click);
        return b;
    }

    private void requestMic() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 101);
        } else {
            Toast.makeText(this, "Microphone already granted!", Toast.LENGTH_SHORT).show();
        }
    }

    private void openOverlaySettings() {
        Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
        startActivity(i);
    }
}
