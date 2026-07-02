package com.appblish.filora.core.data.file

import com.appblish.filora.core.common.result.OperationError
import com.appblish.filora.core.common.result.Result
import com.appblish.filora.core.domain.model.SortOrder
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Unit tests for [FileRepositoryImpl] (T162). The repository is the single seam use cases
 * depend on; this pins its two load-bearing behaviours:
 *
 *  1. **Backend routing** — non-`content://` paths run against the java.io
 *     [FileSystemDataSource]; the tests exercise that path end-to-end against a real temp
 *     directory (deterministic, no emulator).
 *  2. **Error translation** — platform exceptions from the source are mapped onto the
 *     [OperationError] taxonomy and never cross the layer boundary as raw throwables.
 *
 * Robolectric only supplies the [android.content.Context] that [SafDataSource] requires at
 * construction; no SAF call is made, so the SAF backend stays inert here.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FileRepositoryImplTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val dispatcher = UnconfinedTestDispatcher()

    private val repository =
        FileRepositoryImpl(
            fileSystem = FileSystemDataSource(),
            saf = SafDataSource(RuntimeEnvironment.getApplication()),
            ioDispatcher = dispatcher,
        )

    @Test
    fun `listDirectory returns ordered children on the java_io backend`() =
        runTest(dispatcher) {
            val root = temp.newFolder("root")
            File(root, "b.txt").writeText("bb")
            File(root, "a.txt").writeText("a")
            File(root, "sub").mkdir()

            val result = repository.listDirectory(root.absolutePath, SortOrder.Default).first()

            assertThat(result).isInstanceOf(Result.Success::class.java)
            val names = (result as Result.Success).data.map { it.name }
            // Directories sort ahead of files, then name-ascending within each group.
            assertThat(names).containsExactly("sub", "a.txt", "b.txt").inOrder()
        }

    @Test
    fun `listDirectory maps a missing path to NotFound`() =
        runTest(dispatcher) {
            val missing = File(temp.root, "nope").absolutePath

            val result = repository.listDirectory(missing, SortOrder.Default).first()

            assertThat(result).isInstanceOf(Result.Error::class.java)
            assertThat((result as Result.Error).error).isInstanceOf(OperationError.NotFound::class.java)
        }

    @Test
    fun `getFile returns metadata for an existing file`() =
        runTest(dispatcher) {
            val file = temp.newFile("hello.txt").apply { writeText("hi") }

            val result = repository.getFile(file.absolutePath)

            assertThat(result).isInstanceOf(Result.Success::class.java)
            val item = (result as Result.Success).data
            assertThat(item.name).isEqualTo("hello.txt")
            assertThat(item.isDirectory).isFalse()
            assertThat(item.sizeBytes).isEqualTo(2)
        }

    @Test
    fun `getFile maps a missing file to NotFound`() =
        runTest(dispatcher) {
            val result = repository.getFile(File(temp.root, "ghost").absolutePath)

            assertThat((result as Result.Error).error).isInstanceOf(OperationError.NotFound::class.java)
        }

    @Test
    fun `createFolder creates the directory and reports it`() =
        runTest(dispatcher) {
            val root = temp.newFolder("root")

            val result = repository.createFolder(root.absolutePath, "created")

            assertThat(result).isInstanceOf(Result.Success::class.java)
            assertThat(File(root, "created").isDirectory).isTrue()
        }

    @Test
    fun `createFolder maps a duplicate name to Conflict`() =
        runTest(dispatcher) {
            val root = temp.newFolder("root")
            File(root, "dup").mkdir()

            val result = repository.createFolder(root.absolutePath, "dup")

            assertThat((result as Result.Error).error).isInstanceOf(OperationError.Conflict::class.java)
        }

    @Test
    fun `rename moves the entry to its new name`() =
        runTest(dispatcher) {
            val root = temp.newFolder("root")
            val original = File(root, "old.txt").apply { writeText("x") }

            val result = repository.rename(original.absolutePath, "new.txt")

            assertThat(result).isInstanceOf(Result.Success::class.java)
            assertThat(File(root, "new.txt").exists()).isTrue()
            assertThat(original.exists()).isFalse()
        }

    @Test
    fun `copy duplicates a file into the destination directory`() =
        runTest(dispatcher) {
            val root = temp.newFolder("root")
            val source = File(root, "src.txt").apply { writeText("payload") }
            val dest = temp.newFolder("dest")

            val result =
                repository.copy(
                    sourcePath = source.absolutePath,
                    destinationDir = dest.absolutePath,
                    destinationName = "copy.txt",
                    overwrite = false,
                )

            assertThat(result).isInstanceOf(Result.Success::class.java)
            assertThat(File(dest, "copy.txt").readText()).isEqualTo("payload")
            assertThat(source.exists()).isTrue()
        }

    @Test
    fun `delete removes local paths permanently and reports the count`() =
        runTest(dispatcher) {
            val root = temp.newFolder("root")
            val one = File(root, "one.txt").apply { writeText("1") }
            val two = File(root, "two.txt").apply { writeText("2") }

            val result = repository.delete(listOf(one.absolutePath, two.absolutePath), toTrash = false)

            assertThat(result).isInstanceOf(Result.Success::class.java)
            val outcome = (result as Result.Success).data
            assertThat(outcome.deletedCount).isEqualTo(2)
            assertThat(outcome.movedToTrash).isFalse()
            assertThat(one.exists()).isFalse()
            assertThat(two.exists()).isFalse()
        }

    @Test
    fun `delete of an empty selection succeeds as a no-op`() =
        runTest(dispatcher) {
            val result = repository.delete(emptyList(), toTrash = false)

            assertThat(result).isInstanceOf(Result.Success::class.java)
            assertThat((result as Result.Success).data.deletedCount).isEqualTo(0)
        }
}
