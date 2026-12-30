package app.hearth.roost.other;

import android.app.PendingIntent;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;

/** Hearth's half of "Hold to play", for tools/lockout-test.sh, under Hearth's own address: one game, and whether its app shows the card ("roost_test_card"). */
public class FakeHearth extends ContentProvider {
    @Override public boolean onCreate() { return true; }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        if (!"last".equals(method)) return null;
        Bundle b = new Bundle(); b.putInt("format", 1); b.putString("id", "1"); b.putString("title", "Lantern Valley"); b.putString("system", "snes"); b.putLong("lastPlayed", System.currentTimeMillis() - 3600000);
        java.util.ArrayList<String> l = new java.util.ArrayList<>(); l.add(getContext().getPackageName()); b.putStringArrayList("packages", l);
        if (Settings.Global.getInt(getContext().getContentResolver(), "roost_test_card", 1) == 1) b.putBoolean("card", true);
        b.putParcelable("play", PendingIntent.getActivity(getContext(), 0, new Intent(getContext(), SmallScreen.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return b;
    }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
