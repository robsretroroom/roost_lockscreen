package app.hearth.roost.other;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;

/** Hearth's small screen that starts the game. "roost_test_game" says what comes of it; with "closes" no game follows. */
public class SmallScreen extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String how = Settings.Global.getString(getContentResolver(), "roost_test_game");
        new Handler().postDelayed(() -> { if (!"closes".equals(how)) startActivity(new Intent(this, FakeGame.class).putExtra("how", how)); finish(); }, 400);
    }
}
