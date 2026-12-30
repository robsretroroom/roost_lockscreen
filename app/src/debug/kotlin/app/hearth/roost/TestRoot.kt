package app.hearth.roost

import android.content.ContentProvider
import android.content.ContentValues
import android.net.Uri
import app.hearth.roost.guard.Su
import java.io.File

/**
 * Only in the debug build, for the restart test (tools/restart-test.sh): an emulator has no Magisk, so a root shell the test itself opened on the device
 * takes its place. It is only used when the test put the file `test-root` there. The released app doesn't contain this.
 */
class TestRoot : ContentProvider() {
    override fun onCreate(): Boolean { if (File(context!!.filesDir, "test-root").isFile) RoostApp.given = Su { ProcessBuilder("toybox", "nc", "127.0.0.1", "5577").start() }; return true }
    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null
    override fun getType(u: Uri) = null
    override fun insert(u: Uri, v: ContentValues?) = null
    override fun delete(u: Uri, s: String?, a: Array<String>?) = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}
