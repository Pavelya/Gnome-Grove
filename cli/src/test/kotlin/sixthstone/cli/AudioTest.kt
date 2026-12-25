package sixthstone.cli

import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AudioTest {
    private val day = "2026-12-12"

    /** A mono 16-bit WAV of [seconds], a quiet tone at [hz], or silence when [hz] is 0. */
    private fun writeWav(file: File, seconds: Double, hz: Double = 440.0) {
        val rate = 8000f
        val frames = (seconds * rate).toInt()
        val bytes = ByteArray(frames * 2)
        for (i in 0 until frames) {
            val v = if (hz == 0.0) 0 else (sin(2 * PI * hz * i / rate) * 8000).toInt()
            bytes[2 * i] = (v and 0xff).toByte()
            bytes[2 * i + 1] = (v shr 8).toByte()
        }
        file.parentFile.mkdirs()
        val format = AudioFormat(rate, 16, 1, true, false)
        AudioSystem.write(AudioInputStream(ByteArrayInputStream(bytes), format, frames.toLong()), AudioFileFormat.Type.WAVE, file)
    }

    private fun musicEntry(name: String) = """
        $name
          made with: Suno song
          date: $day
          link: https://suno.com/song/abc
          model: v5
          prompt changes: none
          Shazam: no match
    """.trimIndent()

    private fun soundEntry(name: String) = """
        $name
          made with: Suno Sounds
          date: $day
          link: https://suno.com/song/def
          prompt changes: none
    """.trimIndent()

    /** A master folder with every launch file but the optional tense boss track. */
    private fun completeFolder(): File {
        val root = Files.createTempDirectory("sixth-stone-audio").toFile()
        val entries = mutableListOf<String>()
        for (item in LAUNCH_AUDIO.filter { !it.optional }) {
            item.wavs.forEachIndexed { i, name ->
                writeWav(File(root, "${item.folder}/$name"), if (item.isMusic) 61.0 else 0.6, hz = 300.0 + 50 * i)
                entries += if (item.isMusic) musicEntry(name) else soundEntry(name)
            }
        }
        File(root, "audio_log.txt").writeText(entries.joinToString("\n\n") + "\n")
        File(root, "licences").mkdirs()
        File(root, "licences/suno-terms-first-screen-$day.pdf").writeText("%PDF-1.7 terms")
        return root
    }

    @Test
    fun theDefaultFolderIsInTheSourcesRepository() {
        assertEquals(File(System.getProperty("user.home"), "school25-sources/sixthstone/audio"), defaultAudioFolder())
    }

    @Test
    fun aMissingFolderListsEveryFileAsMissing() {
        val check = checkAudio(File(Files.createTempDirectory("empty").toFile(), "audio"))
        assertFalse(check.complete)
        assertContains(check.report, "The folder doesn't exist yet")
        assertContains(check.report, "Result: 0 of 10 launch tracks and sounds ready.")
        for (item in LAUNCH_AUDIO.filter { !it.optional }) assertContains(check.report, item.label)
        assertContains(check.report, "Suno terms copy")
    }

    @Test
    fun aCompleteFolderPasses() {
        val check = checkAudio(completeFolder())
        assertTrue(check.complete, check.report)
        assertContains(check.report, "Result: every launch file is here")
        assertContains(check.report, "music_boss_tense.wav")
        assertContains(check.report, "optional, not made")
    }

    @Test
    fun onePenLineFileIsEnoughWhenItHoldsTheStrokes() {
        val root = completeFolder()
        File(root, "sounds/fx_pen_line_2.wav").delete()
        File(root, "sounds/fx_pen_line_3.wav").delete()
        assertTrue(checkAudio(root).complete)
        File(root, "sounds/fx_pen_line_1.wav").delete()
        assertContains(checkAudio(root).report, "Missing: fx_pen_line_1.wav, _2, _3")
    }

    @Test
    fun eachProblemIsNamed() {
        val root = completeFolder()
        writeWav(File(root, "music/music_fen.wav"), 30.0)                       // too short
        writeWav(File(root, "sounds/fx_wing_flap.wav"), 0.6, hz = 0.0)           // silent
        File(root, "sounds/fx_pen_line_2.wav").copyTo(File(root, "sounds/fx_pen_line_3.wav"), overwrite = true)
        File(root, "music/music_hollow.wav").delete()
        Files.writeString(File(root, "music/music_hollow.mp3").toPath(), "mp3")
        Files.writeString(File(root, "music/music_map (1).wav").toPath(), "renamed download")
        val log = File(root, "audio_log.txt")
        log.writeText(
            log.readText()
                .replace(musicEntry("music_boss.wav"), musicEntry("music_boss.wav").replace("Shazam: no match", "Shazam: matched a song"))
                .replace(musicEntry("music_willows.wav"), musicEntry("music_willows.wav").replace("  model: v5\n", ""))
                .replace(soundEntry("fx_scissors_snip.wav").substringBefore('\n'), "fx_scissors_snip_old.wav")
                .replace(musicEntry("music_meadow.wav"), musicEntry("music_meadow.wav").replace(day, "2026-12-01"))
        )

        val check = checkAudio(root)
        val report = check.report
        assertFalse(check.complete)
        assertContains(report, "shorter than 1:00")
        assertContains(report, "fx_wing_flap.wav")
        assertContains(report, "silent")
        assertContains(report, "two of the files are the same")
        assertContains(report, "only music_hollow.mp3 is here; download the WAV")
        assertContains(report, "music/music_map (1).wav")
        assertContains(report, "Shazam: \"matched a song\"")
        assertContains(report, "log entry has no model")
        assertContains(report, "no entry in audio_log.txt")
        assertContains(report, "\"fx_scissors_snip_old.wav\" is logged but no such file")
        assertContains(report, "no copy of the Suno terms saved on 2026-12-01, a day files were made")
    }

    @Test
    fun theWholeTermsCountAsACopyButOnlyAsAPdf() {
        val root = completeFolder()
        File(root, "licences/suno-terms-first-screen-$day.pdf").delete()
        File(root, "licences/suno-terms-$day.pdf").writeText("not a pdf")
        val check = checkAudio(root)
        assertFalse(check.complete)
        assertContains(check.report, "suno-terms-$day.pdf is not a PDF")
        File(root, "licences/suno-terms-$day.pdf").writeText("%PDF-1.7 whole terms")
        assertTrue(checkAudio(root).complete)
    }

    @Test
    fun theLogIsReadEntryByEntry() {
        val log = parseAudioLog("music_map.wav\n  made with: Suno song\n  Shazam: no match\n\nfx_wing_flap.wav\n  date: 2026-12-12\n")
        assertEquals(listOf("music_map.wav", "fx_wing_flap.wav"), log.keys.toList())
        assertEquals("no match", log.getValue("music_map.wav")["shazam"])
        assertEquals("2026-12-12", log.getValue("fx_wing_flap.wav")["date"])
    }
}
