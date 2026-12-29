package app.hearth.roost

import app.hearth.roost.guard.*
import app.hearth.roost.guard.Place.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
import java.io.File

class CombinationTest {
    private val dir = Files.createTempDirectory("roost").toFile(); private val f = File(dir, "combination.json")
    @After fun away() { dir.deleteRecursively() }
    private val mine = listOf(UP, SOUTH, L2, EAST, R1)
    @Test fun rightAndWrong() { val c = Combination(f); assertFalse(c.set); assertFalse(c.right(mine)); c.save(mine); assertTrue(c.set); assertEquals(5, c.length); assertTrue(c.right(mine)); assertFalse(c.right(mine.dropLast(1))); assertFalse(c.right(mine.reversed())); assertFalse(c.right(mine + UP)); assertTrue("also after a new start", Combination(f).right(mine)) }
    @Test fun onlyASaltedHash() { Combination(f).save(mine); val a = f.readText(); assertTrue(Place.entries.filter { it.name.length > 2 }.none { it.name in a }); Combination(f).save(mine); assertNotEquals("another salt each time", a, f.readText()) }
    @Test fun removed() { val c = Combination(f); c.save(mine); c.remove(); assertFalse(c.set); assertFalse(f.exists()); assertFalse(Combination(f).set) }
    @Test fun fourToEight() { val c = Combination(f); c.save(List(4) { UP }); c.save(List(8) { R2 }); for (n in listOf(0, 3, 9)) assertThrows(IllegalArgumentException::class.java) { c.save(List(n) { UP }) }; assertEquals(8, c.length) }
    @Test fun aBrokenFileLocksNobodyOut() { f.writeText("{ half"); assertFalse(Combination(f).set) }
    @Test fun startAndSelectAreNeverPartOfIt() = assertTrue(Place.entries.none { it.name == "START" || it.name == "SELECT" })
}
