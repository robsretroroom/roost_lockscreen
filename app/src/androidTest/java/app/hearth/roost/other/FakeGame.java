package app.hearth.roost.other;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;

/**
 * The game's app, in a process of its own: it says that its card is there after two seconds ("shows"), 600 milliseconds after
 * the card is drawn, as Cauldron and Skewer do at the latest ("later"), only when Roost no longer waits ("toolate"), says nothing ("silent"), or crashes ("crashes"). */
public class FakeGame extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); View v = new View(this); v.setBackgroundColor(0xFF204060); setContentView(v);
        String how = getIntent().getStringExtra("how");
        if ("shows".equals(how)) new Handler().postDelayed(this::shows, 2000);
        if ("later".equals(how)) v.post(() -> new Handler().postDelayed(this::shows, 600));
        if ("toolate".equals(how)) new Handler().postDelayed(this::shows, 6500);
        if ("crashes".equals(how)) new Handler().postDelayed(() -> { throw new IllegalStateException("as the test wants it"); }, 700);
    }
    /** Right before its report it notes the time, on the clock of /proc/uptime: tools/lockout-test.sh reads it. */
    private void shows() { Log.i("RoostFakeGame", "says " + SystemClock.elapsedRealtime()); sendBroadcast(new Intent("app.hearth.roost.CARD_SHOWS").setPackage("app.hearth.roost.debug")); }
}
