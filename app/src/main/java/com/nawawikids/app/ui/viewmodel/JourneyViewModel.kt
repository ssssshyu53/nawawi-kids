package com.nawawikids.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nawawikids.app.audio.AudioPlaybackState
import com.nawawikids.app.audio.HadithAudioController
import com.nawawikids.app.audio.SfxKind
import com.nawawikids.app.audio.SoundEffectsPlayer
import com.nawawikids.app.audio.VoiceRecorderController
import com.nawawikids.app.audio.VoiceRecorderState
import com.nawawikids.app.data.SunnahRepository
import com.nawawikids.app.model.AppMainTab
import com.nawawikids.app.model.AvatarChoice
import com.nawawikids.app.model.Exercise
import com.nawawikids.app.model.FontSizeOption
import com.nawawikids.app.model.Hadith
import com.nawawikids.app.model.HadithDataset
import com.nawawikids.app.model.MapFilter
import com.nawawikids.app.model.MemorizeMode
import com.nawawikids.app.model.QuizMode
import com.nawawikids.app.model.StationTab
import com.nawawikids.app.model.StorybookChapters
import com.nawawikids.app.model.SunnahBook
import com.nawawikids.app.model.SunnahBookIds
import com.nawawikids.app.model.UserProgress
import com.nawawikids.app.notifications.DailyReminderScheduler
import com.nawawikids.app.speech.LiveRecitationController
import com.nawawikids.app.speech.LiveRecitationState
import com.nawawikids.app.util.ArabicUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DatasetLoadState {
    data object Loading : DatasetLoadState
    data class Ready(
        val activeBookId: String,
        val dataset: HadithDataset,
        val mojamDataset: HadithDataset,
        val nawawiDataset: HadithDataset,
        val mojamIntroQuestions: List<Exercise>
    ) : DatasetLoadState
    data class Error(val message: String) : DatasetLoadState
}

data class StationUiState(
    val activeBookId: String = SunnahBookIds.MOJAM_SIGHAR,
    val activeHadithId: Int = 1,
    val activeTab: StationTab = StationTab.LISTEN,
    val visitedTabs: Set<StationTab> = setOf(StationTab.LISTEN),
    val memorizeMode: MemorizeMode = MemorizeMode.LIVE_VOICE,
    val quizMode: QuizMode = QuizMode.HERO_QUIZ,
    val memHidePercent: Int = 35,
    val memSeed: Int = 1,
    val memHiddenIndices: Set<Int> = emptySet(),
    val memPeekedIndices: Set<Int> = emptySet(),
    val firstLetterHint: Boolean = false,
    val quizSolvedQuestions: Set<Int> = emptySet(),
    val quizWrongOptionsByQuestion: Map<Int, Set<Int>> = emptyMap(),
    val lastEarnedHadithId: Int? = null
)

class JourneyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SunnahRepository(application)
    private val sfxPlayer = SoundEffectsPlayer(viewModelScope)
    private val audioController = HadithAudioController(application, viewModelScope)
    private val recorderController = VoiceRecorderController(application, viewModelScope)
    private lateinit var liveRecitationController: LiveRecitationController

    val books: List<SunnahBook> = repository.sunnahBooks

    private val _datasetState = MutableStateFlow<DatasetLoadState>(DatasetLoadState.Loading)
    val datasetState: StateFlow<DatasetLoadState> = _datasetState.asStateFlow()

    private val _progress = MutableStateFlow(UserProgress())
    val progress: StateFlow<UserProgress> = _progress.asStateFlow()

    private val _progressLoaded = MutableStateFlow(false)
    val progressLoaded: StateFlow<Boolean> = _progressLoaded.asStateFlow()

    private val _station = MutableStateFlow(StationUiState())
    val station: StateFlow<StationUiState> = _station.asStateFlow()

    private val _selectedWorldId = MutableStateFlow(1)
    val selectedWorldId: StateFlow<Int> = _selectedWorldId.asStateFlow()

    private val _mapFilter = MutableStateFlow(MapFilter.ALL)
    val mapFilter: StateFlow<MapFilter> = _mapFilter.asStateFlow()

    private val _activeMainTab = MutableStateFlow(AppMainTab.STUDY)
    val activeMainTab: StateFlow<AppMainTab> = _activeMainTab.asStateFlow()

    // Continuous audio theater track (used in الاستماع والحكايات tab)
    private val _theaterPlayingKey = MutableStateFlow<Pair<String, Int>?>(null)
    val theaterPlayingKey: StateFlow<Pair<String, Int>?> = _theaterPlayingKey.asStateFlow()

    val audioState: StateFlow<AudioPlaybackState> = audioController.state
    val recitationState: StateFlow<LiveRecitationState>
        get() = liveRecitationController.state
    val recorderState: StateFlow<VoiceRecorderState> = recorderController.state

    private var mojamDataset: HadithDataset? = null
    private var nawawiDataset: HadithDataset? = null
    private var mojamIntroQuestions: List<Exercise> = emptyList()
    private var hadithsById: Map<Int, Hadith> = emptyMap()
    private var initialWorldSynced = false
    private var lastSyncedReminderKey: Triple<Boolean, Int, Int>? = null

    init {
        liveRecitationController = LiveRecitationController(
            context = application,
            onWordRevealed = { sfxPlayer.play(SfxKind.CORRECT) },
            onMistakeDetected = { sfxPlayer.play(SfxKind.WRONG) },
            onRecitationCompleted = { hadithId ->
                val accuracy = liveRecitationController.state.value.accuracyPercent
                val bookId = _station.value.activeBookId
                sfxPlayer.play(SfxKind.UNLOCK)
                viewModelScope.launch { repository.markRecitationMastered(bookId, hadithId, accuracy) }
            }
        )

        viewModelScope.launch {
            repository.touchDailyActivity()
        }

        viewModelScope.launch {
            repository.progressFlow.collect { rawProg ->
                val effectiveBookId = if (rawProg.isBookUnlocked(rawProg.activeBookId)) {
                    rawProg.activeBookId
                } else {
                    SunnahBookIds.MOJAM_SIGHAR
                }
                val prog = if (effectiveBookId == rawProg.activeBookId) rawProg else rawProg.copy(activeBookId = effectiveBookId)
                val prevBookId = _progress.value.activeBookId
                _progress.value = prog
                _progressLoaded.value = true
                sfxPlayer.muted = prog.sfxMuted
                StorybookChapters.currentBookId = prog.activeBookId

                val reminderKey = Triple(prog.dailyReminderEnabled, prog.reminderHour, prog.reminderMinute)
                if (lastSyncedReminderKey != reminderKey) {
                    lastSyncedReminderKey = reminderKey
                    DailyReminderScheduler.syncSchedule(
                        context = getApplication(),
                        enabled = prog.dailyReminderEnabled,
                        hour = prog.reminderHour,
                        minute = prog.reminderMinute
                    )
                }

                if (prevBookId != prog.activeBookId && mojamDataset != null && nawawiDataset != null) {
                    publishReadyState(prog.activeBookId)
                    syncSelectedWorldToFrontier(prog)
                } else if (!initialWorldSynced && hadithsById.isNotEmpty()) {
                    syncSelectedWorldToFrontier(prog)
                }
            }
        }
        loadDataset()
    }

    private fun datasetForBook(bookId: String): HadithDataset? =
        if (bookId == SunnahBookIds.NAWAWI_40) nawawiDataset else mojamDataset

    private fun publishReadyState(bookId: String) {
        val m = mojamDataset ?: return
        val n = nawawiDataset ?: return
        val active = if (bookId == SunnahBookIds.NAWAWI_40) n else m
        StorybookChapters.currentBookId = bookId
        hadithsById = active.hadiths.associateBy { it.id }
        _datasetState.value = DatasetLoadState.Ready(
            activeBookId = bookId,
            dataset = active,
            mojamDataset = m,
            nawawiDataset = n,
            mojamIntroQuestions = mojamIntroQuestions
        )
    }

    private fun syncSelectedWorldToFrontier(prog: UserProgress) {
        val ds = datasetForBook(prog.activeBookId) ?: return
        val total = ds.hadiths.size.coerceAtLeast(1)
        val frontierHadith = ds.hadiths.firstOrNull { it.id == prog.frontierId(total) } ?: ds.hadiths.firstOrNull()
        if (frontierHadith != null) {
            _selectedWorldId.value = frontierHadith.stage
            initialWorldSynced = true
        }
    }

    fun loadDataset() {
        viewModelScope.launch {
            _datasetState.value = DatasetLoadState.Loading
            try {
                val m = repository.loadBookDataset(SunnahBookIds.MOJAM_SIGHAR)
                val n = repository.loadBookDataset(SunnahBookIds.NAWAWI_40)
                val intro = repository.loadMojamIntroQuiz()
                mojamDataset = m
                nawawiDataset = n
                mojamIntroQuestions = intro
                val activeId = _progress.value.activeBookId
                publishReadyState(activeId)
                syncSelectedWorldToFrontier(_progress.value)
            } catch (e: Exception) {
                _datasetState.value = DatasetLoadState.Error(
                    e.message ?: "تعذر تحميل بيانات مكتبة السنة النبوية"
                )
            }
        }
    }

    fun selectMainTab(tab: AppMainTab) {
        if (_activeMainTab.value != tab) {
            sfxPlayer.play(SfxKind.POP)
            if (_activeMainTab.value == AppMainTab.STORIES && tab != AppMainTab.STORIES) {
                audioController.pause()
                _theaterPlayingKey.value = null
            }
            _activeMainTab.value = tab
        }
    }

    fun selectBook(bookId: String) {
        if (!_progress.value.isBookUnlocked(bookId)) {
            sfxPlayer.play(SfxKind.WRONG)
            return
        }
        if (bookId != SunnahBookIds.MOJAM_SIGHAR && bookId != SunnahBookIds.NAWAWI_40) return
        if (_progress.value.activeBookId == bookId) return
        sfxPlayer.play(SfxKind.POP)
        stopAllMedia()
        _theaterPlayingKey.value = null
        StorybookChapters.currentBookId = bookId
        publishReadyState(bookId)
        val nextProg = _progress.value.copy(activeBookId = bookId)
        _progress.value = nextProg
        syncSelectedWorldToFrontier(nextProg)
        _mapFilter.value = MapFilter.ALL
        viewModelScope.launch {
            repository.setActiveBook(bookId)
        }
    }

    fun selectWorld(worldId: Int) {
        sfxPlayer.play(SfxKind.POP)
        _selectedWorldId.value = worldId.coerceIn(1, 4)
    }

    fun selectMapFilter(filter: MapFilter) {
        sfxPlayer.play(SfxKind.POP)
        _mapFilter.value = filter
    }

    fun getHadith(id: Int, bookId: String = _progress.value.activeBookId): Hadith? {
        return datasetForBook(bookId)?.hadiths?.firstOrNull { it.id == id } ?: hadithsById[id]
    }

    fun openStation(hadithId: Int, bookId: String = _progress.value.activeBookId) {
        if (bookId != _progress.value.activeBookId) {
            selectBook(bookId)
        }
        val h = datasetForBook(bookId)?.hadiths?.firstOrNull { it.id == hadithId } ?: hadithsById[hadithId] ?: return
        stopAllMedia()
        _theaterPlayingKey.value = null
        sfxPlayer.play(SfxKind.POP)

        audioController.loadHadith(h)
        liveRecitationController.prepareForHadith(h.id, h.words)
        recorderController.resetForNewHadith()

        val savedRecord = _progress.value.progressForBook(bookId).recordFor(h.id)
        val restoredVisited = buildSet {
            add(StationTab.LISTEN)
            if (savedRecord.learned) add(StationTab.LEARN)
            if (savedRecord.memorized) add(StationTab.MEMORIZE)
            if (savedRecord.quizCompleted) add(StationTab.QUIZ)
        }

        val initialHidePct = 35
        val hidden = ArabicUtils.computeHiddenIndices(h.words.size, h.id, 1, initialHidePct)

        _selectedWorldId.value = h.stage
        _station.value = StationUiState(
            activeBookId = bookId,
            activeHadithId = h.id,
            activeTab = StationTab.LISTEN,
            visitedTabs = restoredVisited,
            memorizeMode = MemorizeMode.LIVE_VOICE,
            quizMode = QuizMode.HERO_QUIZ,
            memHidePercent = initialHidePct,
            memSeed = 1,
            memHiddenIndices = hidden,
            memPeekedIndices = emptySet(),
            firstLetterHint = false,
            quizSolvedQuestions = emptySet(),
            quizWrongOptionsByQuestion = emptyMap(),
            lastEarnedHadithId = null
        )

        viewModelScope.launch {
            repository.setCurrentHadith(bookId, h.id)
            repository.markStepVisited(bookId, h.id, listened = true)
        }
    }

    fun onExitStation() {
        stopAllMedia()
    }

    fun switchTab(tab: StationTab) {
        if (tab != StationTab.MEMORIZE) {
            liveRecitationController.stopListening()
            recorderController.stopRecording()
            recorderController.stopPlayback()
        }
        sfxPlayer.play(SfxKind.POP)
        _station.update {
            it.copy(
                activeTab = tab,
                visitedTabs = it.visitedTabs + tab
            )
        }
        val activeId = _station.value.activeHadithId
        val activeBook = _station.value.activeBookId
        if (tab == StationTab.LEARN) {
            viewModelScope.launch { repository.markStepVisited(activeBook, activeId, learned = true) }
        }
    }

    fun setMemorizeMode(mode: MemorizeMode) {
        liveRecitationController.stopListening()
        recorderController.stopRecording()
        recorderController.stopPlayback()
        sfxPlayer.play(SfxKind.POP)
        _station.update { it.copy(memorizeMode = mode) }
    }

    fun setQuizMode(mode: QuizMode) {
        sfxPlayer.play(SfxKind.POP)
        _station.update { it.copy(quizMode = mode) }
    }

    // ---- Audio Theater (واحة الاستماع والحكايات) ----

    fun playTheaterHadith(bookId: String, hadith: Hadith) {
        val key = bookId to hadith.id
        if (_theaterPlayingKey.value == key) {
            audioController.togglePlayPause()
            return
        }
        liveRecitationController.stopListening()
        recorderController.stopPlayback()
        _theaterPlayingKey.value = key
        audioController.loadHadith(hadith)
        audioController.playFromStart()
        viewModelScope.launch {
            repository.markStepVisited(bookId, hadith.id, listened = true)
        }
    }

    fun stopTheaterAudio() {
        audioController.pause()
        _theaterPlayingKey.value = null
    }

    // ---- Million Hasanah Quiz Arena & Daily Practice Plan ----

    fun onQuizArenaCompleted(levelKey: String?, hasanatEarned: Int, markDailyQuestion: Boolean = false) {
        sfxPlayer.play(SfxKind.UNLOCK)
        viewModelScope.launch {
            repository.recordQuizArenaReward(levelKey, hasanatEarned, markDailyQuestion)
        }
    }

    fun toggleDailyPlanStep(stepIndex: Int) {
        sfxPlayer.play(SfxKind.CORRECT)
        viewModelScope.launch { repository.toggleDailyPlanStep(stepIndex) }
    }

    fun toggleDailyDeed(deedIndex: Int) {
        sfxPlayer.play(SfxKind.CORRECT)
        viewModelScope.launch { repository.toggleDailyDeed(deedIndex) }
    }

    // ---- Student Profile & Settings ----

    fun updateStudentProfile(name: String, age: Int?, avatar: AvatarChoice) {
        sfxPlayer.play(SfxKind.CORRECT)
        viewModelScope.launch { repository.saveStudentProfile(name, age, avatar) }
    }

    fun completeOnboarding(name: String, age: Int?, avatar: AvatarChoice) {
        sfxPlayer.play(SfxKind.UNLOCK)
        viewModelScope.launch { repository.completeOnboarding(name, age, avatar) }
    }

    fun skipOnboarding() {
        sfxPlayer.play(SfxKind.POP)
        viewModelScope.launch { repository.markOnboardingSeen() }
    }

    fun updateStudentName(name: String) {
        viewModelScope.launch { repository.saveStudentName(name) }
    }

    fun toggleTeacherMode(enabled: Boolean) {
        sfxPlayer.play(SfxKind.POP)
        viewModelScope.launch { repository.setTeacherMode(enabled) }
    }

    fun toggleSfxMute() {
        val next = !_progress.value.sfxMuted
        sfxPlayer.muted = next
        if (!next) sfxPlayer.play(SfxKind.POP)
        viewModelScope.launch { repository.setSfxMuted(next) }
    }

    fun setFontSize(option: FontSizeOption) {
        sfxPlayer.play(SfxKind.POP)
        viewModelScope.launch { repository.setFontSize(option) }
    }

    fun toggleDarkMode() {
        setDarkMode(!_progress.value.darkMode)
    }

    fun setDarkMode(enabled: Boolean) {
        sfxPlayer.play(SfxKind.POP)
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun updateDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        sfxPlayer.play(SfxKind.POP)
        lastSyncedReminderKey = Triple(enabled, hour, minute)
        DailyReminderScheduler.syncSchedule(getApplication(), enabled, hour, minute)
        viewModelScope.launch {
            repository.setDailyReminder(enabled, hour, minute)
        }
    }

    fun resetAllProgress() {
        stopAllMedia()
        sfxPlayer.play(SfxKind.POP)
        _selectedWorldId.value = 1
        viewModelScope.launch { repository.resetProgress() }
    }

    // ---- Audio Controls ----

    fun togglePlayPause() {
        liveRecitationController.stopListening()
        recorderController.stopPlayback()
        audioController.togglePlayPause()
        viewModelScope.launch {
            repository.markStepVisited(_station.value.activeBookId, _station.value.activeHadithId, listened = true)
        }
    }

    fun playQariFromStart() {
        liveRecitationController.stopListening()
        recorderController.stopPlayback()
        audioController.playFromStart()
    }

    fun seekAudio(seconds: Double, playImmediately: Boolean = false) {
        if (playImmediately) {
            liveRecitationController.stopListening()
            recorderController.stopPlayback()
        }
        audioController.seekToSeconds(seconds, playImmediately)
    }

    fun rewind5Seconds() = audioController.rewind5Seconds()

    fun forward5Seconds() = audioController.forward5Seconds()

    fun toggleRepeatCurrentParagraph() {
        sfxPlayer.play(SfxKind.POP)
        audioController.toggleRepeatCurrentParagraph()
    }

    fun skipToPrevParagraph() {
        sfxPlayer.play(SfxKind.POP)
        audioController.skipToPreviousParagraph()
    }

    fun skipToNextParagraph() {
        sfxPlayer.play(SfxKind.POP)
        audioController.skipToNextParagraph()
    }

    fun cycleSpeed() {
        sfxPlayer.play(SfxKind.POP)
        audioController.cycleSpeed()
    }

    fun cycleLoopMode() {
        sfxPlayer.play(SfxKind.POP)
        audioController.cycleLoopMode()
    }

    fun playWordOrPhraseHint(wordIndex: Int, wordCount: Int = 1) {
        val h = getHadith(_station.value.activeHadithId, _station.value.activeBookId) ?: return
        if (wordIndex !in h.words.indices) return
        liveRecitationController.stopListening()
        recorderController.stopPlayback()
        val endIdx = (wordIndex + wordCount - 1).coerceAtMost(h.words.lastIndex)
        audioController.playSlice(h.words[wordIndex].s, h.words[endIdx].e)
    }

    // ---- Live Voice Recitation ----

    fun startLiveRecitation() {
        audioController.pause()
        recorderController.stopRecording()
        recorderController.stopPlayback()
        liveRecitationController.startListening()
    }

    fun stopLiveRecitation() = liveRecitationController.stopListening()

    fun retryLiveRecitationAfterMistake() {
        audioController.pause()
        liveRecitationController.retryAfterMistake()
    }

    fun hintCurrentRecitationWord() {
        sfxPlayer.play(SfxKind.POP)
        liveRecitationController.hintCurrentWord()
    }

    fun skipAndRevealCurrentRecitationWord() {
        audioController.pause()
        liveRecitationController.revealCurrentWordAndContinue()
    }

    fun resetLiveRecitation() {
        audioController.pause()
        sfxPlayer.play(SfxKind.POP)
        liveRecitationController.resetRecitation()
    }

    fun setRecitationPauseOnMistake(enabled: Boolean) {
        sfxPlayer.play(SfxKind.POP)
        liveRecitationController.setPauseOnMistake(enabled)
    }

    // ---- Progressive Masking & Voice Recorder ----

    fun setMemHidePercent(pct: Int) {
        val h = getHadith(_station.value.activeHadithId, _station.value.activeBookId) ?: return
        sfxPlayer.play(SfxKind.POP)
        val hidden = ArabicUtils.computeHiddenIndices(h.words.size, h.id, _station.value.memSeed, pct)
        _station.update {
            it.copy(
                memHidePercent = pct,
                memHiddenIndices = hidden,
                memPeekedIndices = emptySet()
            )
        }
    }

    fun reshuffleHiddenWords() {
        val h = getHadith(_station.value.activeHadithId, _station.value.activeBookId) ?: return
        sfxPlayer.play(SfxKind.POP)
        val nextSeed = _station.value.memSeed + 1
        val pct = if (_station.value.memHidePercent == 0) 35 else _station.value.memHidePercent
        val hidden = ArabicUtils.computeHiddenIndices(h.words.size, h.id, nextSeed, pct)
        _station.update {
            it.copy(
                memHidePercent = pct,
                memSeed = nextSeed,
                memHiddenIndices = hidden,
                memPeekedIndices = emptySet()
            )
        }
    }

    fun toggleFirstLetterHint(enabled: Boolean) {
        _station.update { it.copy(firstLetterHint = enabled) }
    }

    fun togglePeekWord(wordIndex: Int) {
        _station.update { curr ->
            if (!curr.memHiddenIndices.contains(wordIndex)) return@update curr
            val nextPeeked = if (curr.memPeekedIndices.contains(wordIndex)) {
                curr.memPeekedIndices - wordIndex
            } else {
                sfxPlayer.play(SfxKind.POP)
                curr.memPeekedIndices + wordIndex
            }
            curr.copy(memPeekedIndices = nextPeeked)
        }
    }

    fun revealNextHiddenWord() {
        val curr = _station.value
        val nextUnpeeked = curr.memHiddenIndices.sorted().firstOrNull { !curr.memPeekedIndices.contains(it) }
            ?: return
        sfxPlayer.play(SfxKind.POP)
        _station.update { it.copy(memPeekedIndices = it.memPeekedIndices + nextUnpeeked) }
    }

    fun revealAllHiddenWords() {
        sfxPlayer.play(SfxKind.POP)
        _station.update { it.copy(memPeekedIndices = it.memHiddenIndices) }
    }

    fun startSelfRecording() {
        audioController.pause()
        liveRecitationController.stopListening()
        recorderController.startRecording(_station.value.activeHadithId)
    }

    fun stopSelfRecording() {
        recorderController.stopRecording()
        revealAllHiddenWords()
    }

    fun toggleSelfRecordingPlayback() {
        audioController.pause()
        recorderController.togglePlayback()
    }

    // ---- Step 4: Hero Quiz & Mini-Games ----

    fun submitQuizAnswer(questionIndex: Int, optionIndex: Int) {
        val bookId = _station.value.activeBookId
        val h = getHadith(_station.value.activeHadithId, bookId) ?: return
        val ex = h.exercises.getOrNull(questionIndex) ?: return
        if (_station.value.quizSolvedQuestions.contains(questionIndex)) return

        if (optionIndex == ex.correct) {
            val nextSolved = _station.value.quizSolvedQuestions + questionIndex
            _station.update { it.copy(quizSolvedQuestions = nextSolved) }
            if (nextSolved.size >= h.exercises.size) {
                sfxPlayer.play(SfxKind.UNLOCK)
                _station.update { it.copy(lastEarnedHadithId = h.id) }
                val totalForBook = datasetForBook(bookId)?.hadiths?.size ?: 28
                viewModelScope.launch {
                    repository.markHadithCompleted(bookId, h.id, totalHadiths = totalForBook)
                }
            } else {
                sfxPlayer.play(SfxKind.CORRECT)
            }
        } else {
            sfxPlayer.play(SfxKind.WRONG)
            _station.update { curr ->
                val curWrong = curr.quizWrongOptionsByQuestion[questionIndex] ?: emptySet()
                curr.copy(
                    quizWrongOptionsByQuestion = curr.quizWrongOptionsByQuestion + (questionIndex to (curWrong + optionIndex))
                )
            }
        }
    }

    fun onWordPuzzleSolved() {
        sfxPlayer.play(SfxKind.UNLOCK)
        viewModelScope.launch {
            repository.markPuzzleSolved(_station.value.activeBookId, _station.value.activeHadithId)
        }
    }

    fun onVocabMatchSolved() {
        sfxPlayer.play(SfxKind.UNLOCK)
        viewModelScope.launch {
            repository.markVocabSolved(_station.value.activeBookId, _station.value.activeHadithId)
        }
    }

    fun playGameCorrectSfx() = sfxPlayer.play(SfxKind.CORRECT)
    fun playGameWrongSfx() = sfxPlayer.play(SfxKind.WRONG)
    fun playUnlockSfx() = sfxPlayer.play(SfxKind.UNLOCK)

    private fun stopAllMedia() {
        audioController.stopAndReset()
        liveRecitationController.stopListening()
        recorderController.stopRecording()
        recorderController.stopPlayback()
    }

    override fun onCleared() {
        super.onCleared()
        audioController.release()
        liveRecitationController.release()
        recorderController.release()
    }
}
