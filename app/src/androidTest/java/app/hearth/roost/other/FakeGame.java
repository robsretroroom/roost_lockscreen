package app.hearth.roost.other;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;

/** The game's app, in a process of its own: it says that its card is there after two seconds ("shows"), says nothing ("silent"), or crashes ("crashes"). */
public class FakeGame extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); View v = new View(this); v.setBackgroundColor(0xFF204060); setContentView(v);
        String how = getIntent().getStringExtra("how");
        if ("shows".equals(how)) new Handler().postDelayed(() -> sendBroadcast(new Intent("app.hearth.roost.CARD_SHOWS").setPackage("app.hearth.roost.debug")), 2000);
        if ("crashes".equals(how)) new Handler().postDelayed(() -> { throw new IllegalStateException("as the test wants it"); }, 700);
    }
}
