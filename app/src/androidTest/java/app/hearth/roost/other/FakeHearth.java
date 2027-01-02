package app.hearth.roost.other;

import android.app.PendingIntent;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.Settings;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/** Hearth's half of "Hold to play", for tools/lockout-test.sh, under Hearth's own address: one game, and whether its app shows the card ("roost_test_card"), and its background ("roost_test_art"): missing, broken or very large. */
public class FakeHearth extends ContentProvider {
    @Override public boolean onCreate() { return true; }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        if (!"last".equals(method)) return null;
        Bundle b = new Bundle(); b.putInt("format", 1); b.putString("id", "1"); b.putString("title", "Lantern Valley"); b.putString("system", "snes"); b.putLong("lastPlayed", System.currentTimeMillis() - 3600000);
        java.util.ArrayList<String> l = new java.util.ArrayList<>(); l.add(getContext().getPackageName()); b.putStringArrayList("packages", l);
        if (Settings.Global.getInt(getContext().getContentResolver(), "roost_test_card", 1) == 1) b.putBoolean("card", true);
        String art = Settings.Global.getString(getContext().getContentResolver(), "roost_test_art");
        if (art != null && !art.isEmpty()) b.putString("art", "content://app.hearth.home.roost/art/1?t=" + art);
        b.putParcelable("play", PendingIntent.getActivity(getContext(), 0, new Intent(getContext(), SmallScreen.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return b;
    }
    /** missing: Hearth names it and it isn't there. broken: the beginning of a picture, then nonsense. large: 108 million points, a PNG of 324 MB when it is opened whole. */
    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        String how = u.getQueryParameter("t"); if (how == null || "missing".equals(how)) throw new FileNotFoundException("Nothing here");
        File f = new File(getContext().getCacheDir(), how + ".png");
        try { if (!f.isFile()) { File n = File.createTempFile("art", null, getContext().getCacheDir()); if ("large".equals(how)) picture(n, 12000, 9000, false); else picture(n, 1600, 900, true); if (!n.renameTo(f)) throw new IOException(); } } catch (IOException e) { throw new FileNotFoundException(String.valueOf(e)); }
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }
    /** Written line by line, because such a picture doesn't fit into the memory of an app. */
    private static void picture(File f, int w, int h, boolean broken) throws IOException {
        try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(f)))) {
            o.writeLong(0x89504E470D0A1A0AL); chunk(o, "IHDR", ByteBuffer.allocate(13).putInt(w).putInt(h).put((byte) 8).put((byte) 2).put((byte) 0).put((byte) 0).put((byte) 0).array(), 13);
            if (broken) { byte[] no = new byte[5000]; new java.util.Random(1).nextBytes(no); chunk(o, "IDAT", no, no.length); return; }
            Deflater d = new Deflater(1); byte[] line = new byte[1 + w * 3]; byte[] out = new byte[65536];
            for (int y = 0; y < h; y++) { if (y == 0 || y * 120 / h != (y - 1) * 120 / h) for (int x = 0; x < w; x++) { line[1 + x * 3] = (byte) (x * 200 / w); line[2 + x * 3] = (byte) (y * 120 / h); line[3 + x * 3] = (byte) 90; }
                d.setInput(line); if (y == h - 1) d.finish(); int n; while ((n = d.deflate(out)) > 0) chunk(o, "IDAT", out, n); }
            d.end(); chunk(o, "IEND", new byte[0], 0);
        }
    }
    private static void chunk(DataOutputStream o, String name, byte[] b, int n) throws IOException { byte[] k = name.getBytes("US-ASCII"); CRC32 c = new CRC32(); c.update(k); c.update(b, 0, n); o.writeInt(n); o.write(k); o.write(b, 0, n); o.writeInt((int) c.getValue()); }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
