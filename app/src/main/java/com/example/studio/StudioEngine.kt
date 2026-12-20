package com.example.studio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.audio.AudioBuffer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Generates crisp real-time electronic DJ drum samples (808 Kick, Snare, Closed Hat, Clap)
 * as standard AudioBuffers so the 16-step sequencer and looper work immediately alongside mic takes.
 */
object DrumKitSynthesizer {
    fun kick808(sampleRate: Int = 44100): AudioBuffer {
        val frames = (sampleRate * 0.35f).toInt()
        val samples = FloatArray(frames)
        var phase = 0.0
        for (i in 0 until frames) {
            val t = i.toFloat() / sampleRate
            val freq = 48f + 130f * exp(-t * 28f)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 8.5f)
            samples[i] = (sin(phase) * env * 0.92f).toFloat()
        }
        return AudioBuffer(samples, sampleRate, 1, "808 Kick")
    }

    fun snare909(sampleRate: Int = 44100): AudioBuffer {
        val frames = (sampleRate * 0.22f).toInt()
        val samples = FloatArray(frames)
        val rng = Random(42)
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / sampleRate
            val body = sin(2.0 * PI * 185.0 * t).toFloat() * exp(-t * 24f)
            val noise = (rng.nextFloat() * 2f - 1f)
            lp += 0.35f * (noise - lp)
            val hpNoise = noise - lp
            val envNoise = exp(-t * 15f)
            samples[i] = (body * 0.55f + hpNoise * envNoise * 0.65f).coerceIn(-1f, 1f)
        }
        return AudioBuffer(samples, sampleRate, 1, "909 Snare")
    }

    fun hiHatClosed(sampleRate: Int = 44100): AudioBuffer {
        val frames = (sampleRate * 0.09f).toInt()
        val samples = FloatArray(frames)
        val rng = Random(99)
        var prev = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / sampleRate
            val white = rng.nextFloat() * 2f - 1f
            val hp = white - prev * 0.85f
            prev = white
            val env = exp(-t * 48f)
            samples[i] = (hp * env * 0.6f).coerceIn(-1f, 1f)
        }
        return AudioBuffer(samples, sampleRate, 1, "Hi-Hat")
    }

    fun percZap(sampleRate: Int = 44100): AudioBuffer {
        val frames = (sampleRate * 0.16f).toInt()
        val samples = FloatArray(frames)
        var phase = 0.0
        for (i in 0 until frames) {
            val t = i.toFloat() / sampleRate
            val freq = 260f + 540f * exp(-t * 32f)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 18f)
            samples[i] = (sin(phase) * env * 0.75f).toFloat()
        }
        return AudioBuffer(samples, sampleRate, 1, "Perc Zap")
    }
}

data class LoopSlot(
    val id: Int,
    val label: String,
    val buffer: AudioBuffer? = null,
    val isActive: Boolean = false,
    val isMuted: Boolean = false,
    val bars: Int = 1,
    val volume: Float = 0.85f,
    val isSampleLocked: Boolean = false
)

data class LooperState(
    val slots: List<LoopSlot> = listOf(
        LoopSlot(0, "LOOP A"),
        LoopSlot(1, "LOOP B"),
        LoopSlot(2, "LOOP C"),
        LoopSlot(3, "LOOP D")
    ),
    val isRunning: Boolean = false,
    val bpm: Float = 124f,
    val barProgress: Float = 0f
)

enum class SequencerPreset(val label: String) {
    FOUR_ON_FLOOR("4/4"),
    TRAP("TRAP"),
    BOOM_BAP("BOOM"),
    BREAKBEAT("BREAK"),
    CLEAR("CLEAR")
}

data class SequencerLane(
    val id: Int,
    val name: String,
    val buffer: AudioBuffer,
    val steps: BooleanArray = BooleanArray(16),
    val isMuted: Boolean = false,
    val volume: Float = 0.85f,
    val isSampleLocked: Boolean = false,
    val isSolo: Boolean = false,
    val stepVelocities: FloatArray = FloatArray(16) { 0.9f }
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SequencerLane) return false
        return id == other.id &&
            name == other.name &&
            buffer == other.buffer &&
            isMuted == other.isMuted &&
            isSolo == other.isSolo &&
            volume == other.volume &&
            isSampleLocked == other.isSampleLocked &&
            steps.contentEquals(other.steps) &&
            stepVelocities.contentEquals(other.stepVelocities)
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + name.hashCode()
        result = 31 * result + buffer.hashCode()
        result = 31 * result + steps.contentHashCode()
        result = 31 * result + isMuted.hashCode()
        result = 31 * result + isSolo.hashCode()
        result = 31 * result + volume.hashCode()
        result = 31 * result + isSampleLocked.hashCode()
        result = 31 * result + stepVelocities.contentHashCode()
        return result
    }
}

data class SequencerState(
    val lanes: List<SequencerLane> = defaultLanes(),
    val isPlaying: Boolean = false,
    val currentStep: Int = 0,
    val bpm: Float = 124f,
    val swing: Float = 0.08f,
    val canUndoPattern: Boolean = false
) {
    companion object {
        fun defaultLanes(): List<SequencerLane> {
            val kickSteps = BooleanArray(16) { it % 4 == 0 }
            val snareSteps = BooleanArray(16) { it == 4 || it == 12 }
            val hatSteps = BooleanArray(16) { it % 2 == 1 }
            val sampleSteps = BooleanArray(16) { it == 0 || it == 10 }
            return listOf(
                SequencerLane(0, "SAMPLE", DrumKitSynthesizer.percZap(), sampleSteps, volume = 0.9f),
                SequencerLane(1, "KICK 808", DrumKitSynthesizer.kick808(), kickSteps, volume = 0.95f),
                SequencerLane(2, "SNARE 909", DrumKitSynthesizer.snare909(), snareSteps, volume = 0.85f),
                SequencerLane(3, "HI-HAT", DrumKitSynthesizer.hiHatClosed(), hatSteps, volume = 0.7f)
            )
        }
    }
}

data class TimelineClip(
    val id: String,
    val label: String,
    val buffer: AudioBuffer,
    val startTimeSec: Float
)

data class TimelineTrack(
    val id: Int,
    val name: String,
    val clips: List<TimelineClip> = emptyList(),
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val gain: Float = 0.9f,
    val pan: Float = 0f
)

data class TimelineState(
    val tracks: List<TimelineTrack> = listOf(
        TimelineTrack(0, "TRACK 1 · VOCAL / MIC"),
        TimelineTrack(1, "TRACK 2 · LOOPER MIX"),
        TimelineTrack(2, "TRACK 3 · SEQ BEAT"),
        TimelineTrack(3, "TRACK 4 · FX / DUB")
    ),
    val isPlaying: Boolean = false,
    val playheadSec: Float = 0f,
    val totalDurationSec: Float = 8.0f,
    val snapToBeat: Boolean = true
)

data class SyncedPlayheadState(
    val isPlaying: Boolean = false,
    val bpm: Float = 124f,
    val playheadSec: Float = 0f,
    val bar: Int = 1,
    val beat: Int = 1,
    val phaseFraction: Float = 0f
)

/**
 * Pure Kotlin mixing engine for Looper slots, 16-Step Sequencer patterns, and Multi-Track Timeline arrangements,
 * plus live AudioTrack playback for Sequencer, Looper, and Timeline with real-time playhead tracking.
 */
class StudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _looperState = MutableStateFlow(LooperState())
    val looperState: StateFlow<LooperState> = _looperState.asStateFlow()

    private val _sequencerState = MutableStateFlow(SequencerState())
    val sequencerState: StateFlow<SequencerState> = _sequencerState.asStateFlow()

    private val _timelineState = MutableStateFlow(TimelineState())
    val timelineState: StateFlow<TimelineState> = _timelineState.asStateFlow()

    private val _syncedPlayhead = MutableStateFlow(SyncedPlayheadState())
    val syncedPlayhead: StateFlow<SyncedPlayheadState> = _syncedPlayhead.asStateFlow()

    private var seqJob: Job? = null
    private var looperJob: Job? = null
    private var timelineJob: Job? = null
    private var masterSyncJob: Job? = null

    private val seqPlayingFlag = AtomicBoolean(false)
    private val looperPlayingFlag = AtomicBoolean(false)
    private val timelinePlayingFlag = AtomicBoolean(false)
    private val masterSyncFlag = AtomicBoolean(false)
    private val patternUndoStack = ArrayDeque<List<Pair<BooleanArray, FloatArray>>>()

    @Volatile
    private var masterGain = 0.85f

    @Volatile
    private var masterMuted = false

    fun setMasterVolume(volume: Float, muted: Boolean) {
        masterGain = volume.coerceIn(0f, 1f)
        masterMuted = muted
    }

    fun effectiveMasterGain(): Float = if (masterMuted) 0f else masterGain

    /**
     * Plays a single non-blocking one-shot AudioBuffer (drum kit hit, mounted add-on, pad trigger)
     * without interrupting active Deck loop playback or looper/sequencer streams.
     */
    fun playOneShot(buffer: AudioBuffer) {
        if (buffer.frameCount <= 0) return
        scope.launch {
            var track: AudioTrack? = null
            try {
                val mono = if (buffer.channels != 1) buffer.convertChannels(1) else buffer
                val sr = mono.sampleRate.coerceIn(8000, 96000)
                val gain = effectiveMasterGain()
                val shorts = ShortArray(mono.frameCount) { i ->
                    ((mono.samples[i] * gain).coerceIn(-1f, 1f) * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    sr,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)
                val bytesNeeded = max(minBuf, shorts.size * 2)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bytesNeeded)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(shorts, 0, shorts.size)
                track.play()
                val waitMs = ((mono.frameCount * 1000L) / sr + 40L).coerceIn(60L, 1800L)
                delay(waitMs)
            } catch (_: Exception) {
            } finally {
                runCatching { track?.pause(); track?.stop(); track?.release() }
            }
        }
    }

    // --- LOOPER ---

    fun assignBufferToLoopSlot(slotId: Int, buffer: AudioBuffer, label: String = buffer.name) {
        val frozen = buffer.copy(samples = buffer.samples.copyOf())
        val updated = _looperState.value.slots.map { slot ->
            if (slot.id == slotId) {
                slot.copy(
                    buffer = frozen,
                    label = label.take(16),
                    isActive = true,
                    isMuted = false,
                    isSampleLocked = true
                )
            } else {
                slot
            }
        }
        _looperState.value = _looperState.value.copy(slots = updated)
    }

    fun toggleLoopSlotLock(slotId: Int) {
        val updated = _looperState.value.slots.map { slot ->
            if (slot.id == slotId && slot.buffer != null) slot.copy(isSampleLocked = !slot.isSampleLocked) else slot
        }
        _looperState.value = _looperState.value.copy(slots = updated)
    }

    fun toggleLoopSlotActive(slotId: Int) {
        val updated = _looperState.value.slots.map { slot ->
            if (slot.id == slotId && slot.buffer != null) slot.copy(isActive = !slot.isActive) else slot
        }
        _looperState.value = _looperState.value.copy(slots = updated)
    }

    fun setLoopSlotActive(slotId: Int, active: Boolean) {
        val updated = _looperState.value.slots.map { slot ->
            if (slot.id == slotId) slot.copy(isActive = active && slot.buffer != null) else slot
        }
        _looperState.value = _looperState.value.copy(slots = updated)
    }

    fun toggleLoopSlotMute(slotId: Int) {
        val updated = _looperState.value.slots.map { slot ->
            if (slot.id == slotId) slot.copy(isMuted = !slot.isMuted) else slot
        }
        _looperState.value = _looperState.value.copy(slots = updated)
    }

    fun clearLoopSlot(slotId: Int) {
        val updated = _looperState.value.slots.map { slot ->
            if (slot.id == slotId) LoopSlot(slot.id, "LOOP ${'A' + slot.id}") else slot
        }
        _looperState.value = _looperState.value.copy(slots = updated)
    }

    fun setLoopSlotBars(slotId: Int, bars: Int) {
        val updated = _looperState.value.slots.map { slot ->
            if (slot.id == slotId) slot.copy(bars = bars.coerceIn(1, 4)) else slot
        }
        _looperState.value = _looperState.value.copy(slots = updated)
    }

    fun setBpm(bpm: Float) {
        val clamped = bpm.coerceIn(60f, 180f)
        _looperState.value = _looperState.value.copy(bpm = clamped)
        _sequencerState.value = _sequencerState.value.copy(bpm = clamped)
        _syncedPlayhead.value = _syncedPlayhead.value.copy(bpm = clamped)
    }

    fun seekSyncedPlayhead(sec: Float) {
        val maxSec = _timelineState.value.totalDurationSec.coerceAtLeast(4f)
        val clamped = sec.coerceIn(0f, maxSec)
        val bpm = _syncedPlayhead.value.bpm.coerceIn(60f, 180f)
        val beatSec = 60f / bpm
        val totalBeats = (clamped / beatSec).toInt()
        val bar = (totalBeats / 4) + 1
        val beat = (totalBeats % 4) + 1
        val phase = ((clamped % (beatSec * 4f)) / (beatSec * 4f)).coerceIn(0f, 1f)
        val step = ((clamped / (beatSec / 4f)).toInt() % 16).coerceIn(0, 15)

        _timelineState.value = _timelineState.value.copy(playheadSec = clamped)
        _looperState.value = _looperState.value.copy(barProgress = phase)
        _sequencerState.value = _sequencerState.value.copy(currentStep = step)
        _syncedPlayhead.value = _syncedPlayhead.value.copy(
            playheadSec = clamped,
            bar = bar,
            beat = beat,
            phaseFraction = phase
        )
    }

    fun toggleSyncedTransport() {
        if (masterSyncFlag.get()) {
            stopSyncedTransport()
        } else {
            startSyncedTransport()
        }
    }

    fun startSyncedTransport() {
        stopSyncedTransport()
        masterSyncFlag.set(true)
        _syncedPlayhead.value = _syncedPlayhead.value.copy(isPlaying = true)
        startLooper()
        startSequencer()
        if (_timelineState.value.tracks.any { it.clips.isNotEmpty() }) {
            startTimeline()
        }
        masterSyncJob = scope.launch {
            val startPlayhead = _syncedPlayhead.value.playheadSec
            var elapsed = 0f
            val tickMs = 40L
            while (masterSyncFlag.get() && isActive) {
                delay(tickMs)
                elapsed += tickMs / 1000f
                val tlSec = if (timelinePlayingFlag.get()) {
                    _timelineState.value.playheadSec
                } else {
                    val total = _timelineState.value.totalDurationSec.coerceAtLeast(8f)
                    (startPlayhead + elapsed) % total
                }
                val bpm = _syncedPlayhead.value.bpm.coerceIn(60f, 180f)
                val beatSec = 60f / bpm
                val barDur = beatSec * 4f
                val totalBeats = (tlSec / beatSec).toInt()
                val phase = ((tlSec % barDur) / barDur).coerceIn(0f, 1f)
                _syncedPlayhead.value = _syncedPlayhead.value.copy(
                    isPlaying = true,
                    playheadSec = tlSec,
                    bar = (totalBeats / 4) + 1,
                    beat = (totalBeats % 4) + 1,
                    phaseFraction = phase
                )
            }
        }
    }

    fun stopSyncedTransport() {
        masterSyncFlag.set(false)
        masterSyncJob?.cancel()
        masterSyncJob = null
        stopLooper()
        stopSequencer()
        stopTimeline()
        _syncedPlayhead.value = _syncedPlayhead.value.copy(isPlaying = false)
    }

    fun toggleLooperPlayback() {
        if (looperPlayingFlag.get()) {
            stopLooper()
        } else {
            startLooper()
        }
    }

    fun startLooper() {
        stopLooper()
        looperPlayingFlag.set(true)
        _looperState.value = _looperState.value.copy(isRunning = true)

        looperJob = scope.launch {
            val sr = 44100
            val bufBytes = AudioTrack.getMinBufferSize(
                sr,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            var track: AudioTrack? = null
            try {
                track = buildMonoTrack(sr, bufBytes)
                track.play()
                val chunkFrames = 512
                var globalFrame = 0L

                while (looperPlayingFlag.get() && isActive) {
                    val state = _looperState.value
                    val barFrames = max(1, ((60f / state.bpm) * 4f * sr).toInt())
                    val chunk = FloatArray(chunkFrames)

                    for (slot in state.slots) {
                        val buf = slot.buffer ?: continue
                        if (!slot.isActive || slot.isMuted || buf.frameCount == 0) continue
                        val resampled = if (buf.sampleRate != sr || buf.channels != 1) {
                            buf.convertChannels(1).resample(sr)
                        } else {
                            buf
                        }
                        val slotCycleFrames = barFrames * slot.bars
                        val srcFrames = resampled.frameCount
                        for (i in 0 until chunkFrames) {
                            val posInCycle = ((globalFrame + i) % slotCycleFrames).toInt()
                            if (posInCycle < srcFrames) {
                                chunk[i] += resampled.samples[posInCycle] * slot.volume
                            }
                        }
                    }

                    val gain = effectiveMasterGain()
                    val shorts = ShortArray(chunkFrames) { i ->
                        ((chunk[i] * gain).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    }
                    track.write(shorts, 0, shorts.size)
                    globalFrame += chunkFrames
                    val progress = ((globalFrame % barFrames).toFloat() / barFrames.toFloat()).coerceIn(0f, 1f)
                    _looperState.value = _looperState.value.copy(barProgress = progress)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { track?.pause(); track?.flush(); track?.release() }
                looperPlayingFlag.set(false)
                _looperState.value = _looperState.value.copy(isRunning = false, barProgress = 0f)
            }
        }
    }

    fun stopLooper() {
        looperPlayingFlag.set(false)
        looperJob?.cancel()
        looperJob = null
        _looperState.value = _looperState.value.copy(isRunning = false, barProgress = 0f)
    }

    fun bounceLooperMixdown(sampleRate: Int = 44100): AudioBuffer {
        val state = _looperState.value
        val maxBars = state.slots.filter { it.isActive && !it.isMuted && it.buffer != null }.maxOfOrNull { it.bars } ?: 1
        val barFrames = ((60f / state.bpm) * 4f * sampleRate).toInt()
        val totalFrames = max(1, barFrames * maxBars)
        val mix = FloatArray(totalFrames)

        for (slot in state.slots) {
            val raw = slot.buffer ?: continue
            if (!slot.isActive || slot.isMuted || raw.frameCount == 0) continue
            val mono = raw.convertChannels(1).resample(sampleRate)
            val cycleFrames = barFrames * slot.bars
            for (f in 0 until totalFrames) {
                val pos = f % cycleFrames
                if (pos < mono.frameCount) {
                    mix[f] += mono.samples[pos] * slot.volume
                }
            }
        }
        for (i in mix.indices) mix[i] = mix[i].coerceIn(-1f, 1f)
        return AudioBuffer(mix, sampleRate, 1, "Looper Mix (${state.bpm.toInt()} BPM)")
    }

    // --- 16-STEP SEQUENCER ---

    fun setSequencerSampleForLane(laneId: Int, buffer: AudioBuffer, lockSample: Boolean = true) {
        val frozen = buffer.copy(samples = buffer.samples.copyOf())
        val updated = _sequencerState.value.lanes.map { lane ->
            if (lane.id == laneId) {
                lane.copy(buffer = frozen, name = frozen.name.take(12), isSampleLocked = lockSample)
            } else lane
        }
        _sequencerState.value = _sequencerState.value.copy(lanes = updated)
    }

    fun setSequencerSampleIfUnlocked(laneId: Int, buffer: AudioBuffer) {
        val current = _sequencerState.value
        val target = current.lanes.firstOrNull { it.id == laneId } ?: return
        if (target.isSampleLocked) return
        val frozen = buffer.copy(samples = buffer.samples.copyOf())
        val updated = current.lanes.map { lane ->
            if (lane.id == laneId && !lane.isSampleLocked) {
                lane.copy(buffer = frozen, name = frozen.name.take(12))
            } else lane
        }
        _sequencerState.value = current.copy(lanes = updated)
    }

    fun toggleSequencerLaneLock(laneId: Int) {
        val updated = _sequencerState.value.lanes.map { lane ->
            if (lane.id == laneId) lane.copy(isSampleLocked = !lane.isSampleLocked) else lane
        }
        _sequencerState.value = _sequencerState.value.copy(lanes = updated)
    }

    private fun pushPatternUndo(state: SequencerState) {
        if (patternUndoStack.size >= 24) patternUndoStack.removeFirst()
        patternUndoStack.addLast(state.lanes.map { it.steps.copyOf() to it.stepVelocities.copyOf() })
    }

    fun toggleSequencerStep(laneId: Int, stepIndex: Int) {
        if (stepIndex !in 0 until 16) return
        val cur = _sequencerState.value
        pushPatternUndo(cur)
        val updated = cur.lanes.map { lane ->
            if (lane.id == laneId) {
                val copySteps = lane.steps.copyOf()
                copySteps[stepIndex] = !copySteps[stepIndex]
                lane.copy(steps = copySteps)
            } else {
                lane
            }
        }
        _sequencerState.value = cur.copy(lanes = updated, canUndoPattern = patternUndoStack.isNotEmpty())
    }

    fun cycleSequencerStepVelocity(laneId: Int, stepIndex: Int) {
        if (stepIndex !in 0 until 16) return
        val cur = _sequencerState.value
        pushPatternUndo(cur)
        val updated = cur.lanes.map { lane ->
            if (lane.id == laneId) {
                val copySteps = lane.steps.copyOf()
                val copyVel = lane.stepVelocities.copyOf()
                if (!copySteps[stepIndex]) {
                    copySteps[stepIndex] = true
                    copyVel[stepIndex] = 0.9f
                } else {
                    copyVel[stepIndex] = when {
                        copyVel[stepIndex] < 0.65f -> 0.8f
                        copyVel[stepIndex] < 0.9f -> 1.0f
                        else -> 0.48f
                    }
                }
                lane.copy(steps = copySteps, stepVelocities = copyVel)
            } else {
                lane
            }
        }
        _sequencerState.value = cur.copy(lanes = updated, canUndoPattern = patternUndoStack.isNotEmpty())
    }

    fun applySequencerPatternMask(laneId: Int, stepMask: Int) {
        val cur = _sequencerState.value
        pushPatternUndo(cur)
        val updated = cur.lanes.map { lane ->
            if (lane.id == laneId) {
                val copySteps = BooleanArray(16) { i -> ((stepMask shr i) and 1) == 1 }
                lane.copy(steps = copySteps)
            } else {
                lane
            }
        }
        _sequencerState.value = cur.copy(lanes = updated, canUndoPattern = patternUndoStack.isNotEmpty())
    }

    fun toggleSequencerLaneMute(laneId: Int) {
        val updated = _sequencerState.value.lanes.map { lane ->
            if (lane.id == laneId) lane.copy(isMuted = !lane.isMuted) else lane
        }
        _sequencerState.value = _sequencerState.value.copy(lanes = updated)
    }

    fun toggleSequencerLaneSolo(laneId: Int) {
        val updated = _sequencerState.value.lanes.map { lane ->
            if (lane.id == laneId) lane.copy(isSolo = !lane.isSolo) else lane
        }
        _sequencerState.value = _sequencerState.value.copy(lanes = updated)
    }

    fun setSequencerLaneVolume(laneId: Int, volume: Float) {
        val clamped = volume.coerceIn(0f, 1.2f)
        val updated = _sequencerState.value.lanes.map { lane ->
            if (lane.id == laneId) lane.copy(volume = clamped) else lane
        }
        _sequencerState.value = _sequencerState.value.copy(lanes = updated)
    }

    fun clearSequencerLane(laneId: Int) {
        val cur = _sequencerState.value
        pushPatternUndo(cur)
        val updated = cur.lanes.map { lane ->
            if (lane.id == laneId) lane.copy(steps = BooleanArray(16)) else lane
        }
        _sequencerState.value = cur.copy(lanes = updated, canUndoPattern = patternUndoStack.isNotEmpty())
    }

    fun clearSequencerPattern() {
        val cur = _sequencerState.value
        pushPatternUndo(cur)
        val cleared = cur.lanes.map { it.copy(steps = BooleanArray(16)) }
        _sequencerState.value = cur.copy(lanes = cleared, canUndoPattern = patternUndoStack.isNotEmpty())
    }

    fun undoSequencerPattern() {
        val prev = patternUndoStack.removeLastOrNull() ?: return
        val cur = _sequencerState.value
        val restored = cur.lanes.mapIndexed { idx, lane ->
            val saved = prev.getOrNull(idx)
            if (saved != null) lane.copy(steps = saved.first, stepVelocities = saved.second) else lane
        }
        _sequencerState.value = cur.copy(lanes = restored, canUndoPattern = patternUndoStack.isNotEmpty())
    }

    fun applyEuclideanFill(laneId: Int, hits: Int = 5) {
        val cur = _sequencerState.value
        pushPatternUndo(cur)
        val k = hits.coerceIn(1, 16)
        val steps = BooleanArray(16)
        var bucket = 0
        for (i in 0 until 16) {
            bucket += k
            if (bucket >= 16) {
                bucket -= 16
                steps[(i + 1) % 16] = true
            }
        }
        // Always anchor beat 1 when sparse
        if (k in 1..15 && !steps[0]) {
            val rotated = BooleanArray(16)
            val firstOn = steps.indexOfFirst { it }.coerceAtLeast(0)
            for (i in 0 until 16) rotated[i] = steps[(i + firstOn) % 16]
            val updated = cur.lanes.map { if (it.id == laneId) it.copy(steps = rotated) else it }
            _sequencerState.value = cur.copy(lanes = updated, canUndoPattern = patternUndoStack.isNotEmpty())
            return
        }
        val updated = cur.lanes.map { if (it.id == laneId) it.copy(steps = steps) else it }
        _sequencerState.value = cur.copy(lanes = updated, canUndoPattern = patternUndoStack.isNotEmpty())
    }

    fun applySequencerPreset(preset: SequencerPreset) {
        val cur = _sequencerState.value
        pushPatternUndo(cur)
        val updated = cur.lanes.map { lane ->
            val s = BooleanArray(16)
            val v = FloatArray(16) { 0.9f }
            when (preset) {
                SequencerPreset.FOUR_ON_FLOOR -> when (lane.id) {
                    0 -> listOf(0, 10).forEach { s[it] = true }
                    1 -> listOf(0, 4, 8, 12).forEach { s[it] = true; v[it] = 1.0f }
                    2 -> listOf(4, 12).forEach { s[it] = true; v[it] = 0.92f }
                    3 -> { listOf(2, 6, 10, 14).forEach { s[it] = true; v[it] = 0.95f }; listOf(0, 4, 8, 12).forEach { s[it] = true; v[it] = 0.45f } }
                }
                SequencerPreset.TRAP -> when (lane.id) {
                    0 -> listOf(0, 6, 14).forEach { s[it] = true; v[it] = 0.88f }
                    1 -> listOf(0, 7, 10).forEach { s[it] = true; v[it] = 1.0f }
                    2 -> listOf(4, 12).forEach { s[it] = true; v[it] = 0.95f }
                    3 -> for (i in 0 until 16) {
                        s[i] = true
                        v[i] = if (i in 12..15) 0.55f + (i - 12) * 0.12f else if (i % 2 == 0) 0.85f else 0.55f
                    }
                }
                SequencerPreset.BOOM_BAP -> when (lane.id) {
                    0 -> listOf(0, 13).forEach { s[it] = true; v[it] = 0.88f }
                    1 -> listOf(0, 3, 8, 10).forEach { s[it] = true; v[it] = 0.98f }
                    2 -> listOf(4, 12).forEach { s[it] = true; v[it] = 0.95f }
                    3 -> listOf(0, 2, 4, 6, 8, 10, 12, 14).forEach { s[it] = true; v[it] = if (it % 4 == 0) 0.85f else 0.6f }
                }
                SequencerPreset.BREAKBEAT -> when (lane.id) {
                    0 -> listOf(0, 6, 11).forEach { s[it] = true; v[it] = 0.86f }
                    1 -> listOf(0, 10).forEach { s[it] = true; v[it] = 1.0f }
                    2 -> { listOf(4, 12).forEach { s[it] = true; v[it] = 0.95f }; listOf(7, 9, 15).forEach { s[it] = true; v[it] = 0.52f } }
                    3 -> listOf(0, 2, 4, 6, 8, 10, 12, 14).forEach { s[it] = true; v[it] = if (it % 4 == 2) 0.9f else 0.58f }
                }
                SequencerPreset.CLEAR -> Unit
            }
            lane.copy(steps = s, stepVelocities = v)
        }
        _sequencerState.value = cur.copy(lanes = updated, canUndoPattern = patternUndoStack.isNotEmpty())
    }

    fun setSequencerSwing(swing: Float) {
        _sequencerState.value = _sequencerState.value.copy(swing = swing.coerceIn(0f, 0.45f))
    }

    fun toggleSequencerPlayback() {
        if (seqPlayingFlag.get()) stopSequencer() else startSequencer()
    }

    fun startSequencer() {
        stopSequencer()
        seqPlayingFlag.set(true)
        _sequencerState.value = _sequencerState.value.copy(isPlaying = true)

        seqJob = scope.launch {
            val sr = 44100
            val minBuf = AudioTrack.getMinBufferSize(
                sr,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            var track: AudioTrack? = null
            try {
                track = buildMonoTrack(sr, minBuf)
                track.play()
                var step = 0

                while (seqPlayingFlag.get() && isActive) {
                    val state = _sequencerState.value
                    _sequencerState.value = state.copy(currentStep = step)

                    val baseStepSec = 60f / state.bpm / 4f
                    val swingFactor = if (step % 2 == 1) 1f + state.swing else 1f - state.swing * 0.5f
                    val stepFrames = max(256, (baseStepSec * swingFactor * sr).toInt())
                    val stepAudio = FloatArray(stepFrames)
                    val hasSolo = state.lanes.any { it.isSolo }

                    for (lane in state.lanes) {
                        if (!lane.isMuted && (!hasSolo || lane.isSolo) && lane.steps[step]) {
                            val mono = if (lane.buffer.sampleRate != sr || lane.buffer.channels != 1) {
                                lane.buffer.convertChannels(1).resample(sr)
                            } else {
                                lane.buffer
                            }
                            val vel = lane.stepVelocities.getOrElse(step) { 0.9f }
                            val gainMul = lane.volume * vel
                            val copyFrames = min(stepFrames, mono.frameCount)
                            for (i in 0 until copyFrames) {
                                stepAudio[i] += mono.samples[i] * gainMul
                            }
                        }
                    }

                    val gain = effectiveMasterGain()
                    val shorts = ShortArray(stepFrames) { i ->
                        ((stepAudio[i] * gain).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    }
                    track.write(shorts, 0, shorts.size)
                    step = (step + 1) % 16
                }
            } catch (_: Exception) {
            } finally {
                runCatching { track?.pause(); track?.flush(); track?.release() }
                seqPlayingFlag.set(false)
                _sequencerState.value = _sequencerState.value.copy(isPlaying = false, currentStep = 0)
            }
        }
    }

    fun stopSequencer() {
        seqPlayingFlag.set(false)
        seqJob?.cancel()
        seqJob = null
        _sequencerState.value = _sequencerState.value.copy(isPlaying = false, currentStep = 0)
    }

    fun renderSequenceToBuffer(bars: Int = 1, sampleRate: Int = 44100): AudioBuffer {
        val state = _sequencerState.value
        val stepFrames = max(256, ((60f / state.bpm / 4f) * sampleRate).toInt())
        val totalSteps = 16 * bars.coerceIn(1, 4)
        val totalFrames = stepFrames * totalSteps
        val mix = FloatArray(totalFrames)
        val hasSolo = state.lanes.any { it.isSolo }

        for (stepIdx in 0 until totalSteps) {
            val patternStep = stepIdx % 16
            val startFrame = stepIdx * stepFrames
            for (lane in state.lanes) {
                if (!lane.isMuted && (!hasSolo || lane.isSolo) && lane.steps[patternStep]) {
                    val mono = lane.buffer.convertChannels(1).resample(sampleRate)
                    val vel = lane.stepVelocities.getOrElse(patternStep) { 0.9f }
                    val gainMul = lane.volume * vel
                    val endFrame = min(totalFrames, startFrame + mono.frameCount)
                    for (f in startFrame until endFrame) {
                        mix[f] += mono.samples[f - startFrame] * gainMul
                    }
                }
            }
        }
        for (i in mix.indices) mix[i] = mix[i].coerceIn(-1f, 1f)
        return AudioBuffer(mix, sampleRate, 1, "Seq Beat (${state.bpm.toInt()} BPM)")
    }

    // --- MULTI-TRACK TIMELINE WITH PLAYHEAD ---

    fun addClipToTimeline(trackId: Int, buffer: AudioBuffer, startTimeSec: Float) {
        val clip = TimelineClip(
            id = "clip_${System.nanoTime()}",
            label = buffer.name.take(18),
            buffer = buffer,
            startTimeSec = startTimeSec.coerceAtLeast(0f)
        )
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) track.copy(clips = track.clips + clip) else track
        }
        val maxEnd = updatedTracks.flatMap { it.clips }.maxOfOrNull { it.startTimeSec + it.buffer.durationSeconds } ?: 8f
        _timelineState.value = _timelineState.value.copy(
            tracks = updatedTracks,
            totalDurationSec = max(8f, maxEnd + 1f)
        )
    }

    fun moveTimelineClip(trackId: Int, clipId: String, newStartSec: Float) {
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) {
                track.copy(
                    clips = track.clips.map { clip ->
                        if (clip.id == clipId) clip.copy(startTimeSec = newStartSec.coerceAtLeast(0f)) else clip
                    }
                )
            } else {
                track
            }
        }
        val maxEnd = updatedTracks.flatMap { it.clips }.maxOfOrNull { it.startTimeSec + it.buffer.durationSeconds } ?: 8f
        _timelineState.value = _timelineState.value.copy(
            tracks = updatedTracks,
            totalDurationSec = max(8f, maxEnd + 1f)
        )
    }

    fun removeTimelineClip(trackId: Int, clipId: String) {
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) {
                track.copy(clips = track.clips.filterNot { it.id == clipId })
            } else {
                track
            }
        }
        _timelineState.value = _timelineState.value.copy(tracks = updatedTracks)
    }

    fun toggleTimelineTrackMute(trackId: Int) {
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) track.copy(isMuted = !track.isMuted) else track
        }
        _timelineState.value = _timelineState.value.copy(tracks = updatedTracks)
    }

    fun toggleTimelineTrackSolo(trackId: Int) {
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) track.copy(isSolo = !track.isSolo) else track
        }
        _timelineState.value = _timelineState.value.copy(tracks = updatedTracks)
    }

    fun toggleTimelineSnapToBeat() {
        val cur = _timelineState.value
        _timelineState.value = cur.copy(snapToBeat = !cur.snapToBeat)
    }

    fun snapSecToBeat(sec: Float): Float {
        if (!_timelineState.value.snapToBeat) return sec.coerceAtLeast(0f)
        val beatSec = 60f / _syncedPlayhead.value.bpm.coerceIn(60f, 180f)
        val snapped = kotlin.math.round(sec / beatSec) * beatSec
        return snapped.coerceAtLeast(0f)
    }

    fun setTimelineTrackGain(trackId: Int, gain: Float) {
        val clamped = gain.coerceIn(0f, 1.5f)
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) track.copy(gain = clamped) else track
        }
        _timelineState.value = _timelineState.value.copy(tracks = updatedTracks)
    }

    fun setTimelineTrackPan(trackId: Int, pan: Float) {
        val clamped = pan.coerceIn(-1f, 1f)
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) track.copy(pan = clamped) else track
        }
        _timelineState.value = _timelineState.value.copy(tracks = updatedTracks)
    }

    fun clearTimelineTrack(trackId: Int) {
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) track.copy(clips = emptyList()) else track
        }
        val maxEnd = updatedTracks.flatMap { it.clips }.maxOfOrNull { it.startTimeSec + it.buffer.durationSeconds } ?: 8f
        _timelineState.value = _timelineState.value.copy(tracks = updatedTracks, totalDurationSec = max(8f, maxEnd + 1f))
    }

    fun duplicateTimelineClip(trackId: Int, clipId: String) {
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) {
                val src = track.clips.firstOrNull { it.id == clipId } ?: return@map track
                val rawStart = src.startTimeSec + src.buffer.durationSeconds
                val dup = src.copy(
                    id = "clip_${System.nanoTime()}",
                    buffer = src.buffer.copy(samples = src.buffer.samples.copyOf()),
                    startTimeSec = if (_timelineState.value.snapToBeat) snapSecToBeat(rawStart).coerceAtLeast(src.startTimeSec + 0.1f) else rawStart
                )
                track.copy(clips = track.clips + dup)
            } else {
                track
            }
        }
        val maxEnd = updatedTracks.flatMap { it.clips }.maxOfOrNull { it.startTimeSec + it.buffer.durationSeconds } ?: 8f
        _timelineState.value = _timelineState.value.copy(tracks = updatedTracks, totalDurationSec = max(8f, maxEnd + 1f))
    }

    fun splitTimelineClipAtPlayhead(trackId: Int, clipId: String, splitSec: Float): Boolean {
        var didSplit = false
        val updatedTracks = _timelineState.value.tracks.map { track ->
            if (track.id == trackId) {
                val nextClips = mutableListOf<TimelineClip>()
                for (clip in track.clips) {
                    if (clip.id == clipId) {
                        val relSec = splitSec - clip.startTimeSec
                        val dur = clip.buffer.durationSeconds
                        if (relSec > 0.05f && relSec < dur - 0.05f) {
                            val frac = (relSec / dur).coerceIn(0.01f, 0.99f)
                            val leftBuf = clip.buffer.extractSelection(0f, frac).copy(name = "${clip.label} A".take(18))
                            val rightBuf = clip.buffer.extractSelection(frac, 1f).copy(name = "${clip.label} B".take(18))
                            nextClips.add(clip.copy(id = "clip_${System.nanoTime()}_a", label = leftBuf.name, buffer = leftBuf))
                            nextClips.add(
                                clip.copy(
                                    id = "clip_${System.nanoTime()}_b",
                                    label = rightBuf.name,
                                    buffer = rightBuf,
                                    startTimeSec = splitSec
                                )
                            )
                            didSplit = true
                        } else {
                            nextClips.add(clip)
                        }
                    } else {
                        nextClips.add(clip)
                    }
                }
                track.copy(clips = nextClips)
            } else {
                track
            }
        }
        if (didSplit) {
            _timelineState.value = _timelineState.value.copy(tracks = updatedTracks)
        }
        return didSplit
    }

    fun seekTimelinePlayhead(sec: Float) {
        val maxSec = _timelineState.value.totalDurationSec
        _timelineState.value = _timelineState.value.copy(playheadSec = sec.coerceIn(0f, maxSec))
    }

    fun toggleTimelinePlayback() {
        if (timelinePlayingFlag.get()) stopTimeline() else startTimeline()
    }

    fun startTimeline() {
        stopTimeline()
        val mixdown = mixdownTimeline(sampleRate = 44100)
        if (mixdown.frameCount == 0) return

        timelinePlayingFlag.set(true)
        _timelineState.value = _timelineState.value.copy(isPlaying = true)

        timelineJob = scope.launch {
            val sr = mixdown.sampleRate
            val ch = mixdown.channels.coerceIn(1, 2)
            val channelMask = if (ch == 2) AudioFormat.CHANNEL_OUT_STEREO else AudioFormat.CHANNEL_OUT_MONO
            val minBuf = AudioTrack.getMinBufferSize(
                sr,
                channelMask,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            var track: AudioTrack? = null
            try {
                track = buildPcmTrack(sr, ch, minBuf)
                track.play()
                val chunkFrames = 1024
                var cursorFrame = (_timelineState.value.playheadSec * sr).toInt()
                    .coerceIn(0, max(0, mixdown.frameCount - 1))

                while (timelinePlayingFlag.get() && isActive && cursorFrame < mixdown.frameCount) {
                    val count = min(chunkFrames, mixdown.frameCount - cursorFrame)
                    val sampleOffset = cursorFrame * ch
                    val sampleCount = count * ch
                    val gain = effectiveMasterGain()
                    val shorts = ShortArray(sampleCount) { i ->
                        ((mixdown.samples[sampleOffset + i] * gain).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    }
                    track.write(shorts, 0, shorts.size)
                    cursorFrame += count
                    _timelineState.value = _timelineState.value.copy(
                        playheadSec = cursorFrame.toFloat() / sr.toFloat()
                    )
                }
            } catch (_: Exception) {
            } finally {
                runCatching { track?.pause(); track?.flush(); track?.release() }
                timelinePlayingFlag.set(false)
                _timelineState.value = _timelineState.value.copy(isPlaying = false)
            }
        }
    }

    fun stopTimeline() {
        timelinePlayingFlag.set(false)
        timelineJob?.cancel()
        timelineJob = null
        _timelineState.value = _timelineState.value.copy(isPlaying = false, playheadSec = 0f)
    }

    fun mixdownTimeline(sampleRate: Int = 44100): AudioBuffer {
        val state = _timelineState.value
        val hasSolo = state.tracks.any { it.isSolo }
        val activeTracks = state.tracks.filter { track ->
            !track.isMuted && (!hasSolo || track.isSolo) && track.clips.isNotEmpty()
        }
        if (activeTracks.isEmpty()) {
            return AudioBuffer(FloatArray(0), sampleRate, 1, "Timeline Empty")
        }
        val maxEndSec = activeTracks.flatMap { it.clips }
            .maxOfOrNull { it.startTimeSec + it.buffer.durationSeconds } ?: 1f
        val totalFrames = max(1, (maxEndSec * sampleRate).toInt())
        val needsStereo = activeTracks.any { kotlin.math.abs(it.pan) >= 0.02f }

        if (!needsStereo) {
            val mix = FloatArray(totalFrames)
            for (track in activeTracks) {
                for (clip in track.clips) {
                    val mono = clip.buffer.convertChannels(1).resample(sampleRate)
                    val startFrame = (clip.startTimeSec * sampleRate).toInt().coerceAtLeast(0)
                    val endFrame = min(totalFrames, startFrame + mono.frameCount)
                    for (f in startFrame until endFrame) {
                        mix[f] += mono.samples[f - startFrame] * track.gain
                    }
                }
            }
            for (i in mix.indices) mix[i] = mix[i].coerceIn(-1f, 1f)
            return AudioBuffer(mix, sampleRate, 1, "Timeline Mixdown")
        }

        val mix = FloatArray(totalFrames * 2)
        for (track in activeTracks) {
            val pan = track.pan.coerceIn(-1f, 1f)
            val leftGain = min(1f, 1f - pan) * track.gain
            val rightGain = min(1f, 1f + pan) * track.gain
            for (clip in track.clips) {
                val mono = clip.buffer.convertChannels(1).resample(sampleRate)
                val startFrame = (clip.startTimeSec * sampleRate).toInt().coerceAtLeast(0)
                val endFrame = min(totalFrames, startFrame + mono.frameCount)
                for (f in startFrame until endFrame) {
                    val s = mono.samples[f - startFrame]
                    mix[f * 2] += s * leftGain
                    mix[f * 2 + 1] += s * rightGain
                }
            }
        }
        for (i in mix.indices) mix[i] = mix[i].coerceIn(-1f, 1f)
        return AudioBuffer(mix, sampleRate, 2, "Timeline Mixdown (Stereo)")
    }

    private fun buildMonoTrack(sampleRate: Int, bufferBytes: Int): AudioTrack =
        buildPcmTrack(sampleRate, 1, bufferBytes)

    private fun buildPcmTrack(sampleRate: Int, channels: Int, bufferBytes: Int): AudioTrack {
        val channelMask = if (channels == 2) AudioFormat.CHANNEL_OUT_STEREO else AudioFormat.CHANNEL_OUT_MONO
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelMask)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    fun release() {
        stopSyncedTransport()
        stopLooper()
        stopSequencer()
        stopTimeline()
    }
}
