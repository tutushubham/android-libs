package io.github.tutushubham.scan

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class ScanTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun file(
        path: String,
        size: Int,
    ): File = File(tmp.root, path).apply { parentFile.mkdirs() }.also { it.writeBytes(ByteArray(size)) }

    @Test
    fun findsEveryFileWithItsSizeInNestedFolders() =
        runBlocking {
            file("a.tmp", 10)
            file("x/b.log", 20)
            file("x/y/c.bin", 30)

            val events = FileTreeScanner(listOf(tmp.root)).scan().toList()
            val done = events.last() as ScanEvent.Finished

            assertEquals(
                setOf("a.tmp" to 10L, "b.log" to 20L, "c.bin" to 30L),
                done.files.map { File(it.path).name to it.sizeBytes }.toSet(),
            )
            assertEquals(ScanEvent.Progress(3, 60), events[events.size - 2])
            assertTrue(done.unreadable.isEmpty())
        }

    @Test
    fun includeFiltersFilesAndMissingRootsAreReportedAsUnreadable() =
        runBlocking {
            file("a.tmp", 1)
            file("b.txt", 1)
            val missing = File(tmp.root, "missing")

            val done =
                FileTreeScanner(listOf(tmp.root, missing), include = { it.extension == "tmp" })
                    .scan()
                    .filterIsInstance<ScanEvent.Finished>()
                    .first()

            assertEquals(listOf("a.tmp"), done.files.map { File(it.path).name })
            assertEquals(listOf(missing.path), done.unreadable)
        }

    @Test
    fun symbolicLinksAreNotFollowed() =
        runBlocking {
            val outside = tmp.newFolder("outside").also { File(it, "secret.bin").writeBytes(ByteArray(5)) }
            val root = tmp.newFolder("root")
            File(root, "own.bin").writeBytes(ByteArray(1))
            val linked =
                runCatching { Files.createSymbolicLink(File(root, "link").toPath(), outside.toPath()) }.isSuccess
            assumeTrue("symbolic links not supported here", linked)

            val done = FileTreeScanner(listOf(root)).scan().filterIsInstance<ScanEvent.Finished>().first()

            assertEquals(listOf("own.bin"), done.files.map { File(it.path).name })
        }

    @Test
    fun runsOnTheGivenDispatcherNotTheCallersThread() {
        file("a.bin", 1)
        val executor = Executors.newSingleThreadExecutor { Thread(it, "scan-worker") }
        try {
            var walkThread = ""
            runBlocking {
                FileTreeScanner(listOf(tmp.root), executor.asCoroutineDispatcher(), include = {
                    walkThread = Thread.currentThread().name.substringBefore(" @")
                    true
                }).scan().toList()
            }
            assertEquals("scan-worker", walkThread)
            assertTrue(Thread.currentThread().name.substringBefore(" @") != walkThread)
        } finally {
            executor.shutdown()
        }
    }

    @Test
    fun cancellingStopsTheWalkWithinOneSecond() =
        runBlocking {
            repeat(500) { file("f/$it.bin", 1) }
            val visited = AtomicInteger()
            val scanner =
                FileTreeScanner(listOf(tmp.root), include = {
                    visited.incrementAndGet()
                    Thread.sleep(20) // 500 files would take 10 s
                    true
                })
            val job = launch { scanner.scan().collect {} }
            while (visited.get() < 5) delay(5)

            val start = System.nanoTime()
            job.cancelAndJoin()
            val elapsedMs = (System.nanoTime() - start) / 1_000_000
            val atCancel = visited.get()
            Thread.sleep(100)

            assertTrue("cancel took $elapsedMs ms", elapsedMs < 1_000)
            assertEquals("walk went on after cancel", atCancel, visited.get())
        }
}
