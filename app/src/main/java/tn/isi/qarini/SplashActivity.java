package tn.isi.qarini;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

public class SplashActivity extends Activity {

    private static final int SPLASH_DELAY_MS = 1800;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ImageView splashLogo = findViewById(R.id.splash_logo);

        final TextView splashSubtitle = findViewById(R.id.splash_subtitle);

        // Animate Logo with upward scale bounce
        Animation bounceAnim = AnimationUtils.loadAnimation(this, R.anim.bounce_scale_up);
        if (splashLogo != null) splashLogo.startAnimation(bounceAnim);


        // Animate Subtitle with smooth fade-in after a slight delay
        if (splashSubtitle != null) {
            splashSubtitle.postDelayed(new Runnable() {
                @Override
                public void run() {
                    splashSubtitle.animate()
                            .alpha(1.0f)
                            .setDuration(500)
                            .start();
                }
            }, 300);
        }

        // Automatic transition to MainActivity after 1.8 seconds
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                Intent intent = new Intent(SplashActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            }
        }, SPLASH_DELAY_MS);
    }
}
