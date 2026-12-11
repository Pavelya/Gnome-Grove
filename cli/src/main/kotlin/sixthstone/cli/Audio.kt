package sixthstone.cli

import java.io.File
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import kotlin.math.abs

/** The owner's master audio folder, as docs/design/sound.md ("Naming and storing") names it. */
fun defaultAudioFolder(): File = File(System.getProperty("user.home"), "Sixth Stone audio")

/**
 * One row of the launch checklist in docs/design/sound.md. [wavs] are the files to save, in
 * [folder]; [phone] is the one recording that stands in for all of them when Suno's version
 * isn't clean. [minSeconds] is the shortest a master can be: a music track needs a steady middle
 * to cut a loop from, a source sound must be at least as long as the shortest sound made from it.
 */
class AudioItem(
    val number: String,
    val folder: String,
    val wavs: List<String>,
    val minSeconds: Double,
    val optional: Boolean = false,
    val phone: String? = null,
) {
    val isMusic get() = folder == "music"
    val label get() = if (wavs.size == 1) wavs[0] else wavs[0] + wavs.drop(1).joinToString("") { ", _" + it.substringAfterLast('_').removeSuffix(".wav") }
}

/** Music tracks must leave room for a loop cut from their middle, away from intro and ending. */
const val MUSIC_MIN_SECONDS = 60.0

/** Quieter than this everywhere (-60 dBFS) and a file counts as silent. */
private const val SILENT_PEAK = 0.001

val LAUNCH_AUDIO = listOf(
    AudioItem("1", "music", listOf("music_map.wav"), MUSIC_MIN_SECONDS),
    AudioItem("2", "music", listOf("music_meadow.wav"), MUSIC_MIN_SECONDS),
    AudioItem("3", "music", listOf("music_fen.wav"), MUSIC_MIN_SECONDS),
    AudioItem("4", "music", listOf("music_hollow.wav"), MUSIC_MIN_SECONDS),
    AudioItem("5", "music", listOf("music_willows.wav"), MUSIC_MIN_SECONDS),
    AudioItem("6", "music", listOf("music_boss.wav"), MUSIC_MIN_SECONDS),
    AudioItem("7", "music", listOf("music_boss_tense.wav"), MUSIC_MIN_SECONDS, optional = true),
    AudioItem("8-10", "sounds", listOf("fx_pen_line_1.wav", "fx_pen_line_2.wav", "fx_pen_line_3.wav"), 0.2, phone = "fx_pen_line.m4a"),
    AudioItem("11", "sounds", listOf("fx_pen_scribble.wav"), 0.5, phone = "fx_pen_scribble.m4a"),
    AudioItem("12", "sounds", listOf("fx_scissors_snip.wav"), 0.15, phone = "fx_scissors_snip.m4a"),
    AudioItem("13", "sounds", listOf("fx_wing_flap.wav"), 0.3, phone = "fx_wing_flap.m4a"),
)

private val LICENCE_NAME = Regex("""suno-(terms|ownership)-(\d{4}-\d{2}-\d{2})\.pdf""")

/** What the check found: the report to print, and whether every launch file is ready. */
class AudioCheck(val report: String, val complete: Boolean)

/** Entries of audio_log.txt: a file name at the start of a line, then indented "field: value" lines. */
fun parseAudioLog(text: String): Map<String, Map<String, String>> {
    val entries = linkedMapOf<String, MutableMap<String, String>>()
    var current: MutableMap<String, String>? = null
    for (raw in text.lines()) {
        val line = raw.trimEnd()
        when {
            line.isBlank() -> {}
            !line[0].isWhitespace() -> current = entries.getOrPut(line.trim()) { linkedMapOf() }
            current != null && ':' in line ->
                current[line.substringBefore(':').trim().lowercase()] = line.substringAfter(':').trim()
        }
    }
    return entries
}

private class WavInfo(val seconds: Double, val peak: Double)

/** Length and loudest sample of a WAV file, or null when Java can't read it as audio. */
private fun readWav(file: File): WavInfo? = try {
    AudioSystem.getAudioInputStream(file).use { stream ->
        val format = stream.format
        val frameSize = format.frameSize
        val bytes = format.sampleSizeInBits / 8
        val supported = format.encoding in listOf(AudioFormat.Encoding.PCM_SIGNED, AudioFormat.Encoding.PCM_UNSIGNED, AudioFormat.Encoding.PCM_FLOAT) &&
            bytes in 1..8 && frameSize > 0
        if (!supported) return null
        val buffer = ByteArray(frameSize * 4096)
        var frames = 0L
        var peak = 0.0
        while (true) {
            val read = stream.readNBytes(buffer, 0, buffer.size)
            if (read <= 0) break
            frames += read / frameSize
            var i = 0
            while (i + bytes <= read) {
                peak = maxOf(peak, abs(sampleAt(buffer, i, bytes, format)))
                i += bytes
            }
        }
        WavInfo(frames / format.frameRate.toDouble(), peak)
    }
} catch (e: Exception) {
    null
}

/** One sample as a value from -1 to 1. */
private fun sampleAt(buffer: ByteArray, at: Int, bytes: Int, format: AudioFormat): Double {
    var bits = 0L
    for (k in 0 until bytes) {
        val b = buffer[at + if (format.isBigEndian) k else bytes - 1 - k].toLong() and 0xff
        bits = (bits shl 8) or b
    }
    return when (format.encoding) {
        AudioFormat.Encoding.PCM_FLOAT -> if (bytes == 4) java.lang.Float.intBitsToFloat(bits.toInt()).toDouble() else java.lang.Double.longBitsToDouble(bits)
        AudioFormat.Encoding.PCM_UNSIGNED -> (bits - (1L shl (bytes * 8 - 1))).toDouble() / (1L shl (bytes * 8 - 1))
        else -> {
            val shift = 64 - bytes * 8
            ((bits shl shift) shr shift).toDouble() / (1L shl (bytes * 8 - 1))
        }
    }
}

private fun minutes(seconds: Double): String =
    if (seconds >= 60) "%d:%02d".format(seconds.toInt() / 60, seconds.toInt() % 60) else "%.2f s".format(seconds)

private fun sha256(file: File): String =
    MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }

/** Problems with one file's log entry. */
private fun logProblems(name: String, entry: Map<String, String>?, music: Boolean, firstLicence: LocalDate?): List<String> {
    if (entry == null) return listOf("no entry in audio_log.txt")
    val problems = mutableListOf<String>()
    val madeWith = entry["made with"].orEmpty()
    val fields = buildList {
        add("made with"); add("date")
        if (madeWith.contains("suno", ignoreCase = true)) add("link")
        if (music) add("model")
        add("prompt changes")
        if (music) add("shazam")
    }
    val empty = fields.filter { entry[it].isNullOrBlank() }
    if (empty.isNotEmpty()) problems += "log entry has no " + empty.joinToString(", ") { if (it == "shazam") "Shazam" else it }
    entry["date"]?.takeIf { it.isNotBlank() }?.let { date ->
        try {
            val day = LocalDate.parse(date)
            if (firstLicence != null && day < firstLicence) problems += "logged $day, before the Suno terms were saved ($firstLicence)"
        } catch (e: DateTimeParseException) {
            problems += "log date \"$date\" is not YYYY-MM-DD"
        }
    }
    entry["link"]?.takeIf { it.isNotBlank() && madeWith.contains("suno", ignoreCase = true) }?.let { link ->
        if (!link.startsWith("https://suno.com/")) problems += "log link is not a suno.com link"
    }
    entry["shazam"]?.takeIf { it.isNotBlank() }?.let { shazam ->
        if (!shazam.equals("no match", ignoreCase = true)) problems += "Shazam: \"$shazam\" (keep only versions with no match)"
    }
    return problems
}

/**
 * Checks the master audio folder against docs/design/sound.md: every launch track and source
 * sound in its place under its name, long enough, not silent and logged, and the Suno terms
 * saved as PDF before anything was made. It can't hear a voice or a familiar melody: those stay
 * with the owner's ears and the log's Shazam field.
 */
fun checkAudio(root: File): AudioCheck {
    val out = StringBuilder()
    fun line(text: String = "") = out.appendLine(text)
    line("Sixth Stone audio: ${root.path}")
    if (!root.isDirectory) line("The folder doesn't exist yet: every file below is missing.")
    line()

    val logFile = File(root, "audio_log.txt")
    val log = if (logFile.isFile) parseAudioLog(logFile.readText()) else emptyMap()

    // Licences first: their date is the earliest any file may be made.
    val licences = File(root, "licences").listFiles().orEmpty().mapNotNull { f ->
        LICENCE_NAME.matchEntire(f.name)?.let { m -> Triple(m.groupValues[1], LocalDate.parse(m.groupValues[2]), f) }
    }
    val terms = licences.filter { it.first == "terms" }
    val ownership = licences.filter { it.first == "ownership" }
    val firstLicence = terms.minOfOrNull { it.second }

    val missing = mutableListOf<String>()
    val faulty = mutableListOf<String>()
    var ready = 0
    val required = LAUNCH_AUDIO.filter { !it.optional }.sumOf { it.wavs.size }
    val expected = mutableSetOf<String>()

    line("Launch checklist (docs/design/sound.md)")
    for (item in LAUNCH_AUDIO) {
        val folder = File(root, item.folder)
        expected += item.wavs.map { "${item.folder}/$it" }
        item.phone?.let { expected += "${item.folder}/$it" }
        val phone = item.phone?.let { File(folder, it) }?.takeIf { it.isFile }
        val problems = mutableListOf<String>()
        val notes = mutableListOf<String>()
        var present = 0
        if (phone != null) {
            present = item.wavs.size
            notes += "phone recording ${phone.name}: Claude cuts the takes from it"
            problems += logProblems(phone.name, log[phone.name], false, firstLicence)
        } else {
            val found = item.wavs.map { File(folder, it) }.filter { it.isFile }
            present = found.size
            for (name in item.wavs.filter { !File(folder, it).isFile }) {
                val mp3 = File(folder, name.removeSuffix(".wav") + ".mp3")
                problems += if (mp3.isFile) "$name: only ${mp3.name} is here; download the WAV" else "$name missing"
            }
            for (file in found) {
                val tag = if (item.wavs.size > 1) "${file.name}: " else ""
                val wav = readWav(file)
                when {
                    wav == null -> problems += "${tag}can't be read as a WAV file"
                    else -> {
                        notes += tag + minutes(wav.seconds)
                        if (wav.seconds < item.minSeconds) problems += "${tag}${minutes(wav.seconds)} long, shorter than ${minutes(item.minSeconds)}"
                        if (wav.peak < SILENT_PEAK) problems += "${tag}silent"
                    }
                }
                problems += logProblems(file.name, log[file.name], item.isMusic, firstLicence).map { tag + it }
            }
            if (found.size > 1 && found.map(::sha256).toSet().size < found.size) problems += "two of the takes are the same file; keep three different versions"
        }
        val status = when {
            present == 0 && item.optional -> "optional, not made"
            present == 0 -> "MISSING"
            problems.isEmpty() -> "ok"
            else -> "PROBLEM"
        }
        line("  %-5s %-48s %s%s".format(item.number, item.label, status, if (status == "ok" && notes.isNotEmpty()) "  (${notes.joinToString(", ")})" else ""))
        val shown = if (status == "MISSING") problems.filter { !it.endsWith(" missing") } else if (status == "PROBLEM") problems else emptyList()
        shown.forEach { line("          - $it") }
        when {
            present == 0 && !item.optional -> missing += item.label
            problems.isNotEmpty() && present > 0 -> faulty += item.label
            !item.optional -> ready += item.wavs.size
        }
    }

    line()
    line("Licences (licences/)")
    if (terms.isEmpty()) { line("  MISSING  suno-terms-YYYY-MM-DD.pdf"); missing += "suno-terms PDF" }
    if (ownership.isEmpty()) { line("  MISSING  suno-ownership-YYYY-MM-DD.pdf"); missing += "suno-ownership PDF" }
    for ((_, _, file) in licences.sortedBy { it.third.name }) {
        val isPdf = file.inputStream().use { it.readNBytes(4) }.contentEquals("%PDF".toByteArray())
        if (isPdf) line("  ok       ${file.name}") else { line("  PROBLEM  ${file.name} is not a PDF"); faulty += file.name }
    }
    if (terms.isNotEmpty() && ownership.isNotEmpty() && terms.none { t -> ownership.any { it.second == t.second } }) {
        line("  PROBLEM  the terms and the ownership page are not saved on the same day")
        faulty += "licence dates"
    }

    line()
    line("Log (audio_log.txt)")
    if (!logFile.isFile) line("  MISSING  audio_log.txt") else line("  ${log.size} entries")
    val files = listOf("music", "sounds").flatMap { dir -> File(root, dir).listFiles().orEmpty().filter { it.isFile }.map { "$dir/${it.name}" } }.toSet()
    for (name in log.keys) {
        if (files.none { it.substringAfter('/') == name }) line("  note     \"$name\" is logged but no such file is in music/ or sounds/")
    }
    val others = files.filter { it !in expected && !it.substringAfterLast('/').startsWith(".") }
        .filter { !(it.endsWith(".mp3") && "${it.removeSuffix(".mp3")}.wav" in expected) }
    if (others.isNotEmpty()) {
        line()
        line("Files not on the list (named as in docs/design/sound.md? never rename a kept file)")
        others.sorted().forEach { line("  $it") }
    }

    line()
    line("Left for the owner's ears: no voice anywhere in a track, not even a hum near the end; no melody")
    line("that sounds familiar; Shazam run on each kept track; each sound alone, with no hiss, echo or music.")
    line()
    val complete = missing.isEmpty() && faulty.isEmpty() && logFile.isFile
    line(
        if (complete) "Result: every launch file is here, named and logged, with the Suno terms PDFs."
        else "Result: $ready of $required launch files ready." +
            (if (missing.isNotEmpty()) " Missing: ${missing.joinToString("; ")}." else "") +
            (if (faulty.isNotEmpty()) " To fix: ${faulty.joinToString("; ")}." else "")
    )
    return AudioCheck(out.toString().trimEnd(), complete)
}
