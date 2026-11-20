package com.nulldnx.calistenia

import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.nulldnx.calistenia.databinding.ActivityMainBinding
import com.nulldnx.calistenia.databinding.DialogAddExerciseBinding
import com.nulldnx.calistenia.databinding.DialogAddTimerBinding
import com.nulldnx.calistenia.databinding.DialogEditRestBinding
import com.nulldnx.calistenia.databinding.DialogSelectExercisesBinding
import java.io.Serializable

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var dbHelper: CalisteniaDbHelper
    private lateinit var soundHaptic: SoundHapticManager
    private lateinit var prefs: SharedPreferences

    // --- Tab state ---
    private enum class AppTab { TRAIN, EXERCISES, TIMER }
    private var currentTab = AppTab.TRAIN

    // --- Exercises Catalog State ---
    private lateinit var exercisesAdapter: ExercisesAdapter
    private var allExercises = mutableListOf<Exercise>()
    private var selectedCategoryFilter: Category? = null
    private var exerciseSearchQuery = ""

    // --- Workout Routine Builder State ---
    private val routineItems = mutableListOf<WorkoutItem>()
    private lateinit var workoutConfigAdapter: WorkoutConfigAdapter

    // --- Active Workout State ---
    private enum class WorkoutPhase : Serializable {
        SERIES_ACTIVE,
        SET_REST,
        TRANSITION_REST,
        EMOM_ACTIVE
    }
    private var isWorkoutActive = false
    private var currentWorkoutIndex = 0
    private var currentSetOrRound = 1
    private var currentRepInput = 10
    private var currentPhase = WorkoutPhase.SERIES_ACTIVE
    private var activeCountDownTimer: CountDownTimer? = null
    private var remainingRestSeconds: Long = 0
    private var activeCountDownTargetEndTime: Long = 0

    // EMOM timer state
    private var emomSecondsLeft = 60
    private var isEmomPaused = false

    // --- Stopwatch State ---
    private var isStopwatchRunning = false
    private var stopwatchStartTime: Long = 0
    private var stopwatchElapsedTime: Long = 0
    private val stopwatchHandler = Handler(Looper.getMainLooper())
    private val stopwatchRunnable = object : Runnable {
        override fun run() {
            if (isStopwatchRunning) {
                val currentElapsed = stopwatchElapsedTime + (SystemClock.elapsedRealtime() - stopwatchStartTime)
                updateStopwatchDisplay(currentElapsed)
                stopwatchHandler.postDelayed(this, 40)
            }
        }
    }

    // --- Standalone Timer State ---
    private lateinit var quickTimersAdapter: QuickTimersAdapter
    private var selectedQuickTimerId: Long? = null
    private var selectedTimerName: String = "Standard rest"
    private var selectedTimerBaseSeconds: Int = 60
    private var standaloneTimerTotalSeconds = 60
    private var standaloneTimerRemainingSeconds = 60
    private var isStandaloneTimerRunning = false
    private var standaloneCountDownTimer: CountDownTimer? = null
    private var standaloneTargetEndTime: Long = 0

    // Delay / Preparation State
    private var standaloneDelaySeconds: Int = 0
    private var isDelayActive: Boolean = false
    private var delayRemainingSeconds: Int = 0
    private var delayTargetEndTime: Long = 0
    private var delayCountDownTimer: CountDownTimer? = null

    // Multi-SubSet Reps State (for Biseries, Triseries, Cuatriseries in active workout)
    private var activeSubSetReps: ArrayList<Int> = arrayListOf(10)

    companion object {
        private const val PREFS_NAME = "calistenia_prefs"
        private const val KEY_THEME = "pref_theme"
        private const val KEY_ACTIVE_TAB = "pref_active_tab"
        private const val KEY_SELECTED_TIMER_ID = "pref_selected_timer_id"

        private const val KEY_SELECTED_TIMER_NAME = "key_selected_timer_name"
        private const val KEY_SELECTED_TIMER_BASE_SECS = "key_selected_timer_base_secs"
        private const val KEY_TIMER_TOTAL_SECS = "key_timer_total_secs"
        private const val KEY_TIMER_REMAINING_SECS = "key_timer_remaining_secs"
        private const val KEY_TIMER_IS_RUNNING = "key_timer_is_running"
        private const val KEY_TIMER_TARGET_END_TIME = "key_timer_target_end_time"

        private const val KEY_DELAY_SECONDS = "key_delay_seconds"
        private const val KEY_IS_DELAY_ACTIVE = "key_is_delay_active"
        private const val KEY_DELAY_REMAINING_SECS = "key_delay_remaining_secs"
        private const val KEY_DELAY_TARGET_END_TIME = "key_delay_target_end_time"
        private const val KEY_ACTIVE_SUBSET_REPS = "key_active_subset_reps"

        private const val KEY_STOPWATCH_RUNNING = "key_stopwatch_running"
        private const val KEY_STOPWATCH_ELAPSED = "key_stopwatch_elapsed"

        private const val KEY_ROUTINE_ITEMS = "key_routine_items"
        private const val KEY_WORKOUT_ACTIVE = "key_workout_active"
        private const val KEY_WORKOUT_INDEX = "key_workout_index"
        private const val KEY_SET_OR_ROUND = "key_set_or_round"
        private const val KEY_REP_INPUT = "key_rep_input"
        private const val KEY_PHASE = "key_phase"
        private const val KEY_REMAINING_REST = "key_remaining_rest"
        private const val KEY_ACTIVE_COUNTDOWN_TARGET_END_TIME = "key_active_countdown_target_end_time"
        private const val KEY_EMOM_SECONDS_LEFT = "key_emom_seconds_left"
        private const val KEY_EMOM_PAUSED = "key_emom_paused"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        applySavedTheme()

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = CalisteniaDbHelper(this)
        soundHaptic = SoundHapticManager(this)

        setupUI()
        setupListeners()
        loadData(isRestoring = savedInstanceState != null)

        if (savedInstanceState != null) {
            restoreSavedState(savedInstanceState)
        } else {
            // Restore active tab from preferences
            val savedTabName = prefs.getString(KEY_ACTIVE_TAB, AppTab.TRAIN.name)
            val restoredTab = try {
                AppTab.valueOf(savedTabName ?: AppTab.TRAIN.name)
            } catch (_: Exception) {
                AppTab.TRAIN
            }
            switchTab(restoredTab)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_ACTIVE_TAB, currentTab.name)
        selectedQuickTimerId?.let { outState.putLong(KEY_SELECTED_TIMER_ID, it) }

        // --- Standalone Timer State ---
        outState.putString(KEY_SELECTED_TIMER_NAME, selectedTimerName)
        outState.putInt(KEY_SELECTED_TIMER_BASE_SECS, selectedTimerBaseSeconds)
        outState.putInt(KEY_TIMER_TOTAL_SECS, standaloneTimerTotalSeconds)
        outState.putInt(KEY_TIMER_REMAINING_SECS, standaloneTimerRemainingSeconds)
        outState.putBoolean(KEY_TIMER_IS_RUNNING, isStandaloneTimerRunning)
        if (isStandaloneTimerRunning) {
            outState.putLong(KEY_TIMER_TARGET_END_TIME, standaloneTargetEndTime)
        }

        // --- Delay State ---
        outState.putInt(KEY_DELAY_SECONDS, standaloneDelaySeconds)
        outState.putBoolean(KEY_IS_DELAY_ACTIVE, isDelayActive)
        outState.putInt(KEY_DELAY_REMAINING_SECS, delayRemainingSeconds)
        if (isDelayActive) {
            outState.putLong(KEY_DELAY_TARGET_END_TIME, delayTargetEndTime)
        }

        // --- Stopwatch State ---
        outState.putBoolean(KEY_STOPWATCH_RUNNING, isStopwatchRunning)
        val totalElapsed = if (isStopwatchRunning) {
            stopwatchElapsedTime + (SystemClock.elapsedRealtime() - stopwatchStartTime)
        } else {
            stopwatchElapsedTime
        }
        outState.putLong(KEY_STOPWATCH_ELAPSED, totalElapsed)

        // --- Workout Routine & Active Session State ---
        outState.putSerializable(KEY_ROUTINE_ITEMS, ArrayList(routineItems))
        outState.putBoolean(KEY_WORKOUT_ACTIVE, isWorkoutActive)
        outState.putInt(KEY_WORKOUT_INDEX, currentWorkoutIndex)
        outState.putInt(KEY_SET_OR_ROUND, currentSetOrRound)
        outState.putInt(KEY_REP_INPUT, currentRepInput)
        outState.putString(KEY_PHASE, currentPhase.name)
        outState.putLong(KEY_REMAINING_REST, remainingRestSeconds)
        outState.putLong(KEY_ACTIVE_COUNTDOWN_TARGET_END_TIME, activeCountDownTargetEndTime)
        outState.putInt(KEY_EMOM_SECONDS_LEFT, emomSecondsLeft)
        outState.putBoolean(KEY_EMOM_PAUSED, isEmomPaused)
        outState.putIntegerArrayList(KEY_ACTIVE_SUBSET_REPS, activeSubSetReps)
    }

    @Suppress("UNCHECKED_CAST")
    private fun restoreSavedState(savedInstanceState: Bundle) {
        // 1. Restore Tab
        val savedTabName = savedInstanceState.getString(KEY_ACTIVE_TAB, AppTab.TRAIN.name)
        val restoredTab = try {
            AppTab.valueOf(savedTabName ?: AppTab.TRAIN.name)
        } catch (_: Exception) {
            AppTab.TRAIN
        }
        switchTab(restoredTab)

        // 2. Restore Routine Builder
        val savedRoutine = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            savedInstanceState.getSerializable(KEY_ROUTINE_ITEMS, ArrayList::class.java) as? ArrayList<WorkoutItem>
        } else {
            @Suppress("DEPRECATION")
            savedInstanceState.getSerializable(KEY_ROUTINE_ITEMS) as? ArrayList<WorkoutItem>
        }
        if (savedRoutine != null) {
            routineItems.clear()
            routineItems.addAll(savedRoutine)
            updateRoutineUI()
        }

        // 3. Restore Standalone Timer (survives theme changes and recreations)
        if (savedInstanceState.containsKey(KEY_TIMER_TOTAL_SECS)) {
            standaloneTimerTotalSeconds = savedInstanceState.getInt(KEY_TIMER_TOTAL_SECS, 60)
            standaloneTimerRemainingSeconds = savedInstanceState.getInt(KEY_TIMER_REMAINING_SECS, 60)
            selectedTimerName = savedInstanceState.getString(KEY_SELECTED_TIMER_NAME, selectedTimerName)
            selectedTimerBaseSeconds = savedInstanceState.getInt(KEY_SELECTED_TIMER_BASE_SECS, selectedTimerBaseSeconds)
            val wasTimerRunning = savedInstanceState.getBoolean(KEY_TIMER_IS_RUNNING, false)

            standaloneDelaySeconds = savedInstanceState.getInt(KEY_DELAY_SECONDS, 0)
            updateDelayChipsUI()

            binding.tvTimerLabel.text = selectedTimerName.uppercase()

            val wasDelayActive = savedInstanceState.getBoolean(KEY_IS_DELAY_ACTIVE, false)
            if (wasDelayActive) {
                val delayTarget = savedInstanceState.getLong(KEY_DELAY_TARGET_END_TIME, 0L)
                val remainingMillis = delayTarget - SystemClock.elapsedRealtime()
                if (remainingMillis > 500L) {
                    startDelayCountdown(((remainingMillis + 999) / 1000).toInt(), fromRestore = true)
                } else {
                    isDelayActive = false
                    binding.layoutPrepNotice.visibility = View.GONE
                    soundHaptic.playGo()
                    startStandaloneCountDown(standaloneTimerTotalSeconds * 1000L, fromRestore = false)
                }
            } else if (wasTimerRunning) {
                val targetEndTime = savedInstanceState.getLong(KEY_TIMER_TARGET_END_TIME, 0L)
                val remainingMillis = targetEndTime - SystemClock.elapsedRealtime()
                if (remainingMillis > 500L) {
                    standaloneTimerRemainingSeconds = ((remainingMillis + 999) / 1000).toInt()
                    updateStandaloneTimerDisplay(standaloneTimerRemainingSeconds)
                    startStandaloneCountDown(remainingMillis, fromRestore = true)
                } else {
                    // Finished while activity was recreating
                    isStandaloneTimerRunning = false
                    standaloneTimerRemainingSeconds = selectedTimerBaseSeconds
                    standaloneTimerTotalSeconds = selectedTimerBaseSeconds
                    updateStandaloneTimerDisplay(selectedTimerBaseSeconds)
                    binding.btnTimerToggle.text = "Start"
                    soundHaptic.playTimerAlarm()
                    Toast.makeText(this, "Time completed: $selectedTimerName!", Toast.LENGTH_LONG).show()
                }
            } else {
                isStandaloneTimerRunning = false
                updateStandaloneTimerDisplay(standaloneTimerRemainingSeconds)
                binding.btnTimerToggle.text = if (standaloneTimerRemainingSeconds < standaloneTimerTotalSeconds) "Resume" else "Start"
            }
        }

        // 4. Restore Stopwatch (survives theme changes and recreations)
        val wasStopwatchRunning = savedInstanceState.getBoolean(KEY_STOPWATCH_RUNNING, false)
        val savedElapsed = savedInstanceState.getLong(KEY_STOPWATCH_ELAPSED, 0L)
        if (wasStopwatchRunning) {
            isStopwatchRunning = true
            stopwatchElapsedTime = savedElapsed
            stopwatchStartTime = SystemClock.elapsedRealtime()
            binding.btnStopwatchToggle.text = "Pause"
            updateStopwatchDisplay(savedElapsed)
            stopwatchHandler.removeCallbacks(stopwatchRunnable)
            stopwatchHandler.post(stopwatchRunnable)
        } else {
            isStopwatchRunning = false
            stopwatchElapsedTime = savedElapsed
            stopwatchStartTime = 0
            binding.btnStopwatchToggle.text = if (savedElapsed > 0) "Resume" else "Start"
            updateStopwatchDisplay(savedElapsed)
        }

        // 5. Restore Active Workout Session (survives theme changes and recreations)
        isWorkoutActive = savedInstanceState.getBoolean(KEY_WORKOUT_ACTIVE, false)
        if (isWorkoutActive && routineItems.isNotEmpty()) {
            currentWorkoutIndex = savedInstanceState.getInt(KEY_WORKOUT_INDEX, 0).coerceIn(0, routineItems.size - 1)
            currentSetOrRound = savedInstanceState.getInt(KEY_SET_OR_ROUND, 1)
            currentRepInput = savedInstanceState.getInt(KEY_REP_INPUT, 10)

            val savedSubReps = savedInstanceState.getIntegerArrayList(KEY_ACTIVE_SUBSET_REPS)
            if (savedSubReps != null) {
                activeSubSetReps = ArrayList(savedSubReps)
            } else {
                val item = routineItems[currentWorkoutIndex]
                activeSubSetReps = ArrayList(item.targetRepsPerSubSet)
            }

            val phaseName = savedInstanceState.getString(KEY_PHASE, WorkoutPhase.SERIES_ACTIVE.name)
            currentPhase = try {
                WorkoutPhase.valueOf(phaseName ?: WorkoutPhase.SERIES_ACTIVE.name)
            } catch (_: Exception) {
                WorkoutPhase.SERIES_ACTIVE
            }
            remainingRestSeconds = savedInstanceState.getLong(KEY_REMAINING_REST, 0L)
            emomSecondsLeft = savedInstanceState.getInt(KEY_EMOM_SECONDS_LEFT, 60)
            isEmomPaused = savedInstanceState.getBoolean(KEY_EMOM_PAUSED, false)
            val restTargetEndTime = savedInstanceState.getLong(KEY_ACTIVE_COUNTDOWN_TARGET_END_TIME, 0L)

            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            binding.layoutRoutineBuilder.visibility = View.GONE
            binding.layoutActiveWorkout.visibility = View.VISIBLE

            val item = routineItems[currentWorkoutIndex]
            binding.tvActiveExerciseProgress.text = "Exercise ${currentWorkoutIndex + 1} of ${routineItems.size}"
            binding.tvActiveExerciseName.text = item.exercise.name
            binding.tvActiveCategoryBadge.text = item.exercise.category.displayName.uppercase()
            binding.tvRepCount.text = "$currentRepInput"
            binding.tvEmomRepCount.text = "$currentRepInput"

            when (currentPhase) {
                WorkoutPhase.SERIES_ACTIVE -> {
                    setupSeriesState(fromRestore = true)
                }
                WorkoutPhase.SET_REST -> {
                    binding.tvActiveSetInfo.text = "Set $currentSetOrRound of ${item.targetSets} · Rest"
                    val remainingMillis = restTargetEndTime - SystemClock.elapsedRealtime()
                    if (remainingMillis > 500L) {
                        startSetRestCountdown(((remainingMillis + 999) / 1000).toInt())
                    } else {
                        soundHaptic.playGo()
                        currentSetOrRound++
                        setupSeriesState()
                    }
                }
                WorkoutPhase.TRANSITION_REST -> {
                    val remainingMillis = restTargetEndTime - SystemClock.elapsedRealtime()
                    if (remainingMillis > 500L) {
                        startTransitionRestCountdown(((remainingMillis + 999) / 1000).toInt())
                    } else {
                        soundHaptic.playGo()
                        currentWorkoutIndex++
                        loadActiveExercise()
                    }
                }
                WorkoutPhase.EMOM_ACTIVE -> {
                    binding.tvActiveSetInfo.text = "Round $currentSetOrRound of ${item.emomTotalRounds} · Interval ${item.emomIntervalSeconds}s"
                    binding.tvEmomRoundHeader.text = "EMOM: ROUND $currentSetOrRound OF ${item.emomTotalRounds}"
                    binding.stateSeriesActive.visibility = View.GONE
                    binding.stateSetRest.visibility = View.GONE
                    binding.stateTransitionRest.visibility = View.GONE
                    binding.stateEmomActive.visibility = View.VISIBLE

                    if (isEmomPaused) {
                        binding.btnPauseEmom.text = "▶ Resume EMOM"
                        val mins = emomSecondsLeft / 60
                        val secs = emomSecondsLeft % 60
                        binding.tvEmomCountdown.text = String.format("%02d:%02d", mins, secs)
                    } else {
                        val remainingMillis = restTargetEndTime - SystemClock.elapsedRealtime()
                        if (remainingMillis > 500L) {
                            startEmomRoundCountdown(((remainingMillis + 999) / 1000).toInt())
                        } else {
                            onEmomRoundFinished()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        activeCountDownTimer?.cancel()
        standaloneCountDownTimer?.cancel()
        delayCountDownTimer?.cancel()
        stopwatchHandler.removeCallbacks(stopwatchRunnable)
        soundHaptic.release()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // Volume Key Interception for hands-free rep counting during series
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isWorkoutActive && currentPhase == WorkoutPhase.SERIES_ACTIVE) {
            val item = routineItems.getOrNull(currentWorkoutIndex)
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                if (item == null || item.setType == SetType.NORMAL) {
                    currentRepInput++
                    binding.tvRepCount.text = "$currentRepInput"
                } else {
                    adjustActiveSubRep(0, 1)
                }
                soundHaptic.vibrateShort()
                return true
            } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                if (item == null || item.setType == SetType.NORMAL) {
                    if (currentRepInput > 0) {
                        currentRepInput--
                        binding.tvRepCount.text = "$currentRepInput"
                    }
                } else {
                    adjustActiveSubRep(0, -1)
                }
                soundHaptic.vibrateShort()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    // --- Theme Management ---
    private fun applySavedTheme() {
        val themePref = prefs.getString(KEY_THEME, "dark")
        when (themePref) {
            "light" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
    }

    private fun isDarkMode(): Boolean {
        val mode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun toggleTheme() {
        val newTheme = if (isDarkMode()) "light" else "dark"
        prefs.edit().putString(KEY_THEME, newTheme).apply()
        AppCompatDelegate.setDefaultNightMode(
            if (newTheme == "dark") AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    // --- UI Setup ---
    private fun setupUI() {
        binding.btnThemeToggle.text = if (isDarkMode()) "Light" else "Dark"

        // Exercises Catalog RecyclerView
        binding.rvExercises.layoutManager = LinearLayoutManager(this)
        exercisesAdapter = ExercisesAdapter(
            items = emptyList(),
            onToggleFavorite = { exercise ->
                dbHelper.toggleFavorite(exercise.id, exercise.isFavorite)
                loadExercises()
            },
            onEditRest = { exercise -> showEditRestDialog(exercise) },
            onDelete = { exercise ->
                AlertDialog.Builder(this)
                    .setTitle("Delete exercise")
                    .setMessage("Do you want to delete '${exercise.name}'?")
                    .setPositiveButton("Delete") { _, _ ->
                        dbHelper.deleteExercise(exercise.id)
                        loadExercises()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        binding.rvExercises.adapter = exercisesAdapter

        // Workout Routine Config RecyclerView
        binding.rvWorkoutConfig.layoutManager = LinearLayoutManager(this)
        workoutConfigAdapter = WorkoutConfigAdapter(
            items = routineItems,
            onRemoveItem = { pos ->
                routineItems.removeAt(pos)
                workoutConfigAdapter.notifyItemRemoved(pos)
                updateRoutineUI()
            }
        )
        binding.rvWorkoutConfig.adapter = workoutConfigAdapter

        // Quick Timers RecyclerView
        binding.rvQuickTimers.layoutManager = LinearLayoutManager(this)
        quickTimersAdapter = QuickTimersAdapter(
            items = emptyList(),
            selectedTimerId = selectedQuickTimerId,
            onSelectTimer = { timer ->
                selectQuickTimer(timer)
            },
            onDelete = { timer ->
                AlertDialog.Builder(this)
                    .setTitle("Delete timer")
                    .setMessage("Do you want to delete '${timer.name}'?")
                    .setPositiveButton("Delete") { _, _ ->
                        dbHelper.deleteQuickTimer(timer.id)
                        if (selectedQuickTimerId == timer.id) {
                            selectedQuickTimerId = null
                        }
                        loadQuickTimers()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        binding.rvQuickTimers.adapter = quickTimersAdapter
        updateDelayChipsUI()
    }

    // --- Listeners Setup ---
    private fun setupListeners() {
        binding.btnThemeToggle.setOnClickListener { toggleTheme() }

        // Navigation Tabs
        binding.tabTrain.setOnClickListener { switchTab(AppTab.TRAIN) }
        binding.tabExercises.setOnClickListener { switchTab(AppTab.EXERCISES) }
        binding.tabTimer.setOnClickListener { switchTab(AppTab.TIMER) }

        // --- Exercises Tab Listeners ---
        binding.catFilterAll.setOnClickListener { setCategoryFilter(null) }
        binding.catFilterJalon.setOnClickListener { setCategoryFilter(Category.JALON) }
        binding.catFilterEmpuje.setOnClickListener { setCategoryFilter(Category.EMPUJE) }
        binding.catFilterPierna.setOnClickListener { setCategoryFilter(Category.PIERNA) }
        binding.catFilterCore.setOnClickListener { setCategoryFilter(Category.CORE) }

        binding.etSearchExercise.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                exerciseSearchQuery = s?.toString()?.trim() ?: ""
                filterExercisesList()
            }
        })

        binding.btnAddNewExercise.setOnClickListener { showAddExerciseDialog() }

        // --- Routine Builder Listeners ---
        binding.btnPickExercises.setOnClickListener { showSelectExercisesDialog() }
        binding.btnStartWorkout.setOnClickListener { startWorkoutSession() }

        // --- Active Workout Listeners ---
        binding.btnRepMinus.setOnClickListener {
            if (currentRepInput > 0) {
                currentRepInput--
                binding.tvRepCount.text = "$currentRepInput"
                soundHaptic.vibrateShort()
            }
        }
        binding.btnRepPlus.setOnClickListener {
            currentRepInput++
            binding.tvRepCount.text = "$currentRepInput"
            soundHaptic.vibrateShort()
        }
        binding.btnCompleteSet.setOnClickListener { onCompleteSetClicked() }

        // Multi-subset adjusters
        binding.btnActiveMinusSub1.setOnClickListener { adjustActiveSubRep(0, -1) }
        binding.btnActivePlusSub1.setOnClickListener { adjustActiveSubRep(0, 1) }

        binding.btnActiveMinusSub2.setOnClickListener { adjustActiveSubRep(1, -1) }
        binding.btnActivePlusSub2.setOnClickListener { adjustActiveSubRep(1, 1) }

        binding.btnActiveMinusSub3.setOnClickListener { adjustActiveSubRep(2, -1) }
        binding.btnActivePlusSub3.setOnClickListener { adjustActiveSubRep(2, 1) }

        binding.btnActiveMinusSub4.setOnClickListener { adjustActiveSubRep(3, -1) }
        binding.btnActivePlusSub4.setOnClickListener { adjustActiveSubRep(3, 1) }

        binding.btnRestMinus15.setOnClickListener { adjustRestTimer(-15) }
        binding.btnRestPlus15.setOnClickListener { adjustRestTimer(15) }
        binding.btnSkipRest.setOnClickListener { skipRestTimer() }

        binding.btnTransitionMinus30.setOnClickListener { adjustTransitionTimer(-30) }
        binding.btnTransitionPlus30.setOnClickListener { adjustTransitionTimer(30) }
        binding.btnStartNextExercise.setOnClickListener { startNextExerciseImmediately() }

        // EMOM active listeners
        binding.btnEmomRepMinus.setOnClickListener {
            if (currentRepInput > 0) {
                currentRepInput--
                binding.tvEmomRepCount.text = "$currentRepInput"
                soundHaptic.vibrateShort()
            }
        }
        binding.btnEmomRepPlus.setOnClickListener {
            currentRepInput++
            binding.tvEmomRepCount.text = "$currentRepInput"
            soundHaptic.vibrateShort()
        }
        binding.btnPauseEmom.setOnClickListener { toggleEmomPause() }

        binding.btnAbortWorkout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("End Session")
                .setMessage("Do you want to end and save recorded data so far?")
                .setPositiveButton("Finish") { _, _ -> finishWorkout(aborted = true) }
                .setNegativeButton("Keep Training", null)
                .show()
        }

        // --- Reloj Tab Listeners ---
        binding.btnStopwatchToggle.setOnClickListener { toggleStopwatch() }
        binding.btnStopwatchReset.setOnClickListener { resetStopwatch() }

        binding.btnTimerToggle.setOnClickListener { toggleStandaloneTimer() }
        binding.btnTimerReset.setOnClickListener { resetStandaloneTimer() }

        // Delay Chips and Skip Delay
        binding.btnDelayChip0.setOnClickListener { setStandaloneDelay(0) }
        binding.btnDelayChip3.setOnClickListener { setStandaloneDelay(3) }
        binding.btnDelayChip5.setOnClickListener { setStandaloneDelay(5) }
        binding.btnDelayChip10.setOnClickListener { setStandaloneDelay(10) }
        binding.btnDelayChip15.setOnClickListener { setStandaloneDelay(15) }
        binding.btnSkipDelay.setOnClickListener { skipDelay() }

        binding.btnQuickAdd30s.setOnClickListener { addSecondsToStandaloneTimer(30) }
        binding.btnQuickAdd1m.setOnClickListener { addSecondsToStandaloneTimer(60) }
        binding.btnQuickAdd2m.setOnClickListener { addSecondsToStandaloneTimer(120) }
        binding.btnQuickAdd5m.setOnClickListener { addSecondsToStandaloneTimer(300) }

        binding.btnAddCustomTimer.setOnClickListener { showAddTimerDialog() }
    }

    private fun loadData(isRestoring: Boolean = false) {
        loadExercises()
        loadQuickTimers(isRestoring)
        if (!isRestoring) {
            updateRoutineUI()
        }
    }

    private fun loadExercises() {
        allExercises.clear()
        allExercises.addAll(dbHelper.getAllExercises())
        filterExercisesList()
    }

    private fun loadQuickTimers(isRestoring: Boolean = false) {
        val timers = dbHelper.getAllQuickTimers()
        quickTimersAdapter.updateData(timers)

        val savedId = prefs.getLong(KEY_SELECTED_TIMER_ID, -1L)
        val timerToSelect = timers.find { it.id == selectedQuickTimerId }
            ?: timers.find { it.id == savedId }
            ?: timers.firstOrNull()

        if (timerToSelect != null) {
            selectedQuickTimerId = timerToSelect.id
            selectedTimerName = timerToSelect.name
            selectedTimerBaseSeconds = timerToSelect.durationSeconds
            quickTimersAdapter.setSelectedId(timerToSelect.id)

            if (!isRestoring && !isStandaloneTimerRunning) {
                standaloneTimerTotalSeconds = timerToSelect.durationSeconds
                standaloneTimerRemainingSeconds = timerToSelect.durationSeconds
                binding.tvTimerLabel.text = timerToSelect.name.uppercase()
                updateStandaloneTimerDisplay(timerToSelect.durationSeconds)
            }
        }
    }

    // --- Tab Switching ---
    private fun switchTab(tab: AppTab) {
        currentTab = tab
        prefs.edit().putString(KEY_ACTIVE_TAB, tab.name).apply()

        val selBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
        val unselBg = ContextCompat.getDrawable(this, R.drawable.bg_chip)
        val selColor = getColorFromAttr(R.attr.appBackgroundColor)
        val unselColor = getColorFromAttr(R.attr.appTextPrimaryColor)

        binding.tabTrain.background = if (tab == AppTab.TRAIN) selBg else unselBg
        binding.tabTrain.setTextColor(if (tab == AppTab.TRAIN) selColor else unselColor)

        binding.tabExercises.background = if (tab == AppTab.EXERCISES) selBg else unselBg
        binding.tabExercises.setTextColor(if (tab == AppTab.EXERCISES) selColor else unselColor)

        binding.tabTimer.background = if (tab == AppTab.TIMER) selBg else unselBg
        binding.tabTimer.setTextColor(if (tab == AppTab.TIMER) selColor else unselColor)

        binding.viewTrain.visibility = if (tab == AppTab.TRAIN) View.VISIBLE else View.GONE
        binding.viewExercises.visibility = if (tab == AppTab.EXERCISES) View.VISIBLE else View.GONE
        binding.viewTimer.visibility = if (tab == AppTab.TIMER) View.VISIBLE else View.GONE
    }

    // --- Category Filter Logic ---
    private fun setCategoryFilter(category: Category?) {
        selectedCategoryFilter = category

        val selBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
        val unselBg = ContextCompat.getDrawable(this, R.drawable.bg_chip)
        val selColor = getColorFromAttr(R.attr.appBackgroundColor)
        val unselColor = getColorFromAttr(R.attr.appTextPrimaryColor)

        binding.catFilterAll.background = if (category == null) selBg else unselBg
        binding.catFilterAll.setTextColor(if (category == null) selColor else unselColor)

        binding.catFilterJalon.background = if (category == Category.JALON) selBg else unselBg
        binding.catFilterJalon.setTextColor(if (category == Category.JALON) selColor else unselColor)

        binding.catFilterEmpuje.background = if (category == Category.EMPUJE) selBg else unselBg
        binding.catFilterEmpuje.setTextColor(if (category == Category.EMPUJE) selColor else unselColor)

        binding.catFilterPierna.background = if (category == Category.PIERNA) selBg else unselBg
        binding.catFilterPierna.setTextColor(if (category == Category.PIERNA) selColor else unselColor)

        binding.catFilterCore.background = if (category == Category.CORE) selBg else unselBg
        binding.catFilterCore.setTextColor(if (category == Category.CORE) selColor else unselColor)

        filterExercisesList()
    }

    private fun filterExercisesList() {
        val filtered = allExercises.filter { exercise ->
            val matchCat = selectedCategoryFilter == null || exercise.category == selectedCategoryFilter
            val matchQuery = exerciseSearchQuery.isEmpty() || exercise.name.contains(exerciseSearchQuery, ignoreCase = true)
            matchCat && matchQuery
        }
        exercisesAdapter.updateData(filtered)
    }

    // --- Routine Builder ---
    private fun updateRoutineUI() {
        if (routineItems.isEmpty()) {
            binding.tvEmptyRoutine.visibility = View.VISIBLE
            binding.rvWorkoutConfig.visibility = View.GONE
            binding.btnStartWorkout.visibility = View.GONE
        } else {
            binding.tvEmptyRoutine.visibility = View.GONE
            binding.rvWorkoutConfig.visibility = View.VISIBLE
            binding.btnStartWorkout.visibility = View.VISIBLE
            workoutConfigAdapter.notifyDataSetChanged()
        }
    }

    // --- Active Workout Engine ---
    private fun startWorkoutSession() {
        if (routineItems.isEmpty()) {
            Toast.makeText(this, "Select at least 1 exercise", Toast.LENGTH_SHORT).show()
            return
        }

        isWorkoutActive = true
        currentWorkoutIndex = 0
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        binding.layoutRoutineBuilder.visibility = View.GONE
        binding.layoutActiveWorkout.visibility = View.VISIBLE

        loadActiveExercise()
    }

    private fun loadActiveExercise() {
        if (currentWorkoutIndex >= routineItems.size) {
            finishWorkout(aborted = false)
            return
        }

        val item = routineItems[currentWorkoutIndex]
        binding.tvActiveExerciseProgress.text = "Exercise ${currentWorkoutIndex + 1} of ${routineItems.size}"
        binding.tvActiveExerciseName.text = item.exercise.name
        binding.tvActiveCategoryBadge.text = item.exercise.category.displayName.uppercase()

        currentSetOrRound = 1
        currentRepInput = item.targetRepsPerSubSet.firstOrNull() ?: 10
        activeSubSetReps = ArrayList(item.targetRepsPerSubSet)

        if (item.mode == TrainingMode.SERIES) {
            setupSeriesState()
        } else {
            setupEmomState()
        }
    }

    private fun setupSeriesState(fromRestore: Boolean = false) {
        currentPhase = WorkoutPhase.SERIES_ACTIVE
        val item = routineItems[currentWorkoutIndex]

        val setTypeText = if (item.setType == SetType.NORMAL) "Sets Mode" else item.setType.displayName
        binding.tvActiveSetInfo.text = "Set $currentSetOrRound of ${item.targetSets} · $setTypeText"

        if (item.setType == SetType.NORMAL) {
            binding.layoutSingleRepCounter.visibility = View.VISIBLE
            binding.layoutMultiSubSetCounter.visibility = View.GONE
            binding.tvRepCount.text = "$currentRepInput"
            binding.btnCompleteSet.text = "✓ COMPLETE SET (Rest)"
        } else {
            binding.layoutSingleRepCounter.visibility = View.GONE
            binding.layoutMultiSubSetCounter.visibility = View.VISIBLE

            binding.tvMultiSubSetHeader.text = "${item.setType.displayName.uppercase()} (SET $currentSetOrRound OF ${item.targetSets})"
            binding.btnCompleteSet.text = "✓ COMPLETE ${item.setType.displayName.uppercase()} (Rest)"

            val count = item.setType.subSetsCount
            while (activeSubSetReps.size < count) {
                val lastRep = activeSubSetReps.lastOrNull() ?: 10
                activeSubSetReps.add((lastRep - 2).coerceAtLeast(1))
            }

            // Sub 1
            binding.tvActiveLabelSub1.text = "1ª Sub-serie:"
            binding.tvActiveRepsSub1.text = "${activeSubSetReps.getOrElse(0) { 10 }}"

            // Sub 2
            binding.cardActiveSub2.visibility = if (count >= 2) View.VISIBLE else View.GONE
            if (count >= 2) {
                binding.tvActiveLabelSub2.text = "2ª Sub-serie:"
                binding.tvActiveRepsSub2.text = "${activeSubSetReps.getOrElse(1) { 8 }}"
            }

            // Sub 3
            binding.cardActiveSub3.visibility = if (count >= 3) View.VISIBLE else View.GONE
            if (count >= 3) {
                binding.tvActiveLabelSub3.text = "3ª Sub-serie:"
                binding.tvActiveRepsSub3.text = "${activeSubSetReps.getOrElse(2) { 6 }}"
            }

            // Sub 4
            binding.cardActiveSub4.visibility = if (count >= 4) View.VISIBLE else View.GONE
            if (count >= 4) {
                binding.tvActiveLabelSub4.text = "4ª Sub-serie:"
                binding.tvActiveRepsSub4.text = "${activeSubSetReps.getOrElse(3) { 4 }}"
            }

            updateTotalSubSetRepsDisplay()
        }

        binding.stateSeriesActive.visibility = View.VISIBLE
        binding.stateSetRest.visibility = View.GONE
        binding.stateTransitionRest.visibility = View.GONE
        binding.stateEmomActive.visibility = View.GONE

        if (!fromRestore) {
            soundHaptic.playGo()
        }
    }

    private fun updateTotalSubSetRepsDisplay() {
        val item = routineItems.getOrNull(currentWorkoutIndex) ?: return
        val total = activeSubSetReps.take(item.setType.subSetsCount).sum()
        binding.tvTotalSubSetReps.text = "Total set: $total reps"
    }

    private fun adjustActiveSubRep(index: Int, delta: Int) {
        val item = routineItems.getOrNull(currentWorkoutIndex) ?: return
        if (index >= item.setType.subSetsCount) return
        while (activeSubSetReps.size <= index) {
            activeSubSetReps.add(10)
        }
        val current = activeSubSetReps[index]
        val nextVal = (current + delta).coerceIn(1, 99)
        activeSubSetReps[index] = nextVal
        when (index) {
            0 -> binding.tvActiveRepsSub1.text = "$nextVal"
            1 -> binding.tvActiveRepsSub2.text = "$nextVal"
            2 -> binding.tvActiveRepsSub3.text = "$nextVal"
            3 -> binding.tvActiveRepsSub4.text = "$nextVal"
        }
        updateTotalSubSetRepsDisplay()
        soundHaptic.vibrateShort()
    }

    private fun onCompleteSetClicked() {
        val item = routineItems[currentWorkoutIndex]
        if (item.setType == SetType.NORMAL) {
            item.completedReps.add(currentRepInput)
            item.completedSubSets.add(arrayListOf(currentRepInput))
        } else {
            val subReps = ArrayList(activeSubSetReps.take(item.setType.subSetsCount))
            item.completedReps.add(subReps.sum())
            item.completedSubSets.add(subReps)
        }
        soundHaptic.playTick()

        if (currentSetOrRound < item.targetSets) {
            // Next set -> Start Set Rest Countdown
            startSetRestCountdown(item.restSeconds)
        } else {
            // Completed all sets of this exercise
            if (currentWorkoutIndex < routineItems.size - 1) {
                // More exercises remain -> Inter-exercise Transition Rest
                startTransitionRestCountdown(item.transitionRestSeconds)
            } else {
                // Completed the entire workout
                finishWorkout(aborted = false)
            }
        }
    }

    private fun startSetRestCountdown(durationSeconds: Int) {
        currentPhase = WorkoutPhase.SET_REST
        remainingRestSeconds = durationSeconds.toLong()
        activeCountDownTargetEndTime = SystemClock.elapsedRealtime() + (durationSeconds * 1000L)

        binding.stateSeriesActive.visibility = View.GONE
        binding.stateSetRest.visibility = View.VISIBLE
        binding.stateTransitionRest.visibility = View.GONE
        binding.stateEmomActive.visibility = View.GONE

        updateRestTimerDisplay(remainingRestSeconds)

        activeCountDownTimer?.cancel()
        activeCountDownTimer = object : CountDownTimer(remainingRestSeconds * 1000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                remainingRestSeconds = (millisUntilFinished + 999) / 1000
                updateRestTimerDisplay(remainingRestSeconds)
                if (remainingRestSeconds in 1..3) {
                    soundHaptic.playTick()
                }
            }

            override fun onFinish() {
                soundHaptic.playGo()
                currentSetOrRound++
                setupSeriesState()
            }
        }.start()
    }

    private fun updateRestTimerDisplay(seconds: Long) {
        val mins = seconds / 60
        val secs = seconds % 60
        binding.tvSetRestTimer.text = String.format("%02d:%02d", mins, secs)
    }

    private fun adjustRestTimer(deltaSeconds: Int) {
        val newDuration = (remainingRestSeconds + deltaSeconds).coerceAtLeast(5)
        startSetRestCountdown(newDuration.toInt())
    }

    private fun skipRestTimer() {
        activeCountDownTimer?.cancel()
        soundHaptic.playGo()
        currentSetOrRound++
        setupSeriesState()
    }

    // Transition rest between different exercises
    private fun startTransitionRestCountdown(durationSeconds: Int) {
        currentPhase = WorkoutPhase.TRANSITION_REST
        remainingRestSeconds = durationSeconds.toLong()
        activeCountDownTargetEndTime = SystemClock.elapsedRealtime() + (durationSeconds * 1000L)

        val currentEx = routineItems[currentWorkoutIndex].exercise.name
        val nextEx = routineItems[currentWorkoutIndex + 1].exercise.name

        binding.tvCompletedExerciseMsg.text = "${currentEx.uppercase()} COMPLETED!"
        binding.tvNextExerciseMsg.text = "Next: $nextEx"

        binding.stateSeriesActive.visibility = View.GONE
        binding.stateSetRest.visibility = View.GONE
        binding.stateTransitionRest.visibility = View.VISIBLE
        binding.stateEmomActive.visibility = View.GONE

        val mins = remainingRestSeconds / 60
        val secs = remainingRestSeconds % 60
        binding.tvTransitionTimer.text = String.format("%02d:%02d", mins, secs)

        activeCountDownTimer?.cancel()
        activeCountDownTimer = object : CountDownTimer(remainingRestSeconds * 1000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                remainingRestSeconds = (millisUntilFinished + 999) / 1000
                val m = remainingRestSeconds / 60
                val s = remainingRestSeconds % 60
                binding.tvTransitionTimer.text = String.format("%02d:%02d", m, s)
                if (remainingRestSeconds in 1..3) {
                    soundHaptic.playTick()
                }
            }

            override fun onFinish() {
                soundHaptic.playGo()
                currentWorkoutIndex++
                loadActiveExercise()
            }
        }.start()
    }

    private fun adjustTransitionTimer(deltaSeconds: Int) {
        val newDuration = (remainingRestSeconds + deltaSeconds).coerceAtLeast(10)
        startTransitionRestCountdown(newDuration.toInt())
    }

    private fun startNextExerciseImmediately() {
        activeCountDownTimer?.cancel()
        soundHaptic.playGo()
        currentWorkoutIndex++
        loadActiveExercise()
    }

    // --- EMOM Engine ---
    private fun setupEmomState(fromRestore: Boolean = false) {
        currentPhase = WorkoutPhase.EMOM_ACTIVE
        val item = routineItems[currentWorkoutIndex]

        binding.tvActiveSetInfo.text = "Round $currentSetOrRound de ${item.emomTotalRounds} · Interval ${item.emomIntervalSeconds}s"
        binding.tvEmomRoundHeader.text = "EMOM: ROUND $currentSetOrRound OF ${item.emomTotalRounds}"
        binding.tvEmomRepCount.text = "$currentRepInput"

        binding.stateSeriesActive.visibility = View.GONE
        binding.stateSetRest.visibility = View.GONE
        binding.stateTransitionRest.visibility = View.GONE
        binding.stateEmomActive.visibility = View.VISIBLE

        if (!fromRestore) {
            soundHaptic.playGo()
        }
        startEmomRoundCountdown(item.emomIntervalSeconds)
    }

    private fun startEmomRoundCountdown(durationSeconds: Int) {
        emomSecondsLeft = durationSeconds
        isEmomPaused = false
        binding.btnPauseEmom.text = "⏸ Pause EMOM"
        activeCountDownTargetEndTime = SystemClock.elapsedRealtime() + (durationSeconds * 1000L)

        val mins = emomSecondsLeft / 60
        val secs = emomSecondsLeft % 60
        binding.tvEmomCountdown.text = String.format("%02d:%02d", mins, secs)

        activeCountDownTimer?.cancel()
        activeCountDownTimer = object : CountDownTimer(emomSecondsLeft * 1000L, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                emomSecondsLeft = ((millisUntilFinished + 999) / 1000).toInt()
                val m = emomSecondsLeft / 60
                val s = emomSecondsLeft % 60
                binding.tvEmomCountdown.text = String.format("%02d:%02d", m, s)
                if (emomSecondsLeft in 1..3) {
                    soundHaptic.playTick()
                }
            }

            override fun onFinish() {
                onEmomRoundFinished()
            }
        }.start()
    }

    private fun toggleEmomPause() {
        if (isEmomPaused) {
            isEmomPaused = false
            binding.btnPauseEmom.text = "⏸ Pause EMOM"
            startEmomRoundCountdown(emomSecondsLeft)
        } else {
            isEmomPaused = true
            binding.btnPauseEmom.text = "▶ Resume EMOM"
            activeCountDownTimer?.cancel()
        }
    }

    private fun onEmomRoundFinished() {
        val item = routineItems[currentWorkoutIndex]
        item.completedReps.add(currentRepInput)
        soundHaptic.playTick()

        if (currentSetOrRound < item.emomTotalRounds) {
            currentSetOrRound++
            setupEmomState()
        } else {
            // EMOM completed
            if (currentWorkoutIndex < routineItems.size - 1) {
                startTransitionRestCountdown(item.transitionRestSeconds)
            } else {
                finishWorkout(aborted = false)
            }
        }
    }

    // --- Finish Workout & Summary ---
    private fun finishWorkout(aborted: Boolean) {
        activeCountDownTimer?.cancel()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        isWorkoutActive = false

        soundHaptic.playDone()

        var totalReps = 0
        var totalSets = 0
        for (item in routineItems) {
            val reps = item.totalReps
            val sets = item.completedReps.size
            totalReps += reps
            totalSets += sets

            if (sets > 0) {
                dbHelper.logExerciseSession(
                    exerciseName = item.exercise.name,
                    category = item.exercise.category.displayName,
                    mode = item.mode.displayName,
                    setsOrRounds = sets,
                    totalReps = reps
                )
            }
        }

        AlertDialog.Builder(this)
            .setTitle(if (aborted) "Workout Ended" else "Workout Completed! 💪")
            .setMessage("You completed $totalSets sets/rounds and a total of $totalReps repetitions.")
            .setPositiveButton("OK") { _, _ ->
                binding.layoutActiveWorkout.visibility = View.GONE
                binding.layoutRoutineBuilder.visibility = View.VISIBLE
            }
            .setCancelable(false)
            .show()
    }

    // --- Reloj Tab: Stopwatch Engine ---
    private fun toggleStopwatch() {
        if (isStopwatchRunning) {
            // Pause
            isStopwatchRunning = false
            stopwatchElapsedTime += SystemClock.elapsedRealtime() - stopwatchStartTime
            stopwatchHandler.removeCallbacks(stopwatchRunnable)
            binding.btnStopwatchToggle.text = "Resume"
            soundHaptic.vibrateShort()
        } else {
            // Start or Resume
            isStopwatchRunning = true
            stopwatchStartTime = SystemClock.elapsedRealtime()
            stopwatchHandler.removeCallbacks(stopwatchRunnable)
            stopwatchHandler.post(stopwatchRunnable)
            binding.btnStopwatchToggle.text = "Pause"
            soundHaptic.vibrateShort()
        }
    }

    private fun resetStopwatch() {
        isStopwatchRunning = false
        stopwatchElapsedTime = 0
        stopwatchStartTime = 0
        stopwatchHandler.removeCallbacks(stopwatchRunnable)
        binding.tvStopwatchDisplay.text = "00:00.0"
        binding.btnStopwatchToggle.text = "Start"
        soundHaptic.vibrateShort()
    }

    private fun updateStopwatchDisplay(millis: Long) {
        val totalSecs = millis / 1000
        val mins = totalSecs / 60
        val secs = totalSecs % 60
        val tenths = (millis % 1000) / 100
        binding.tvStopwatchDisplay.text = String.format("%02d:%02d.%d", mins, secs, tenths)
    }

    // --- Reloj Tab: Standalone Timer Engine ---
    private fun updateDelayChipsUI() {
        val selectedBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
        val unselectedBg = ContextCompat.getDrawable(this, R.drawable.bg_chip)
        val selectedColor = getColorFromAttr(R.attr.appBackgroundColor)
        val unselectedColor = getColorFromAttr(R.attr.appTextPrimaryColor)

        binding.btnDelayChip0.background = if (standaloneDelaySeconds == 0) selectedBg else unselectedBg
        binding.btnDelayChip0.setTextColor(if (standaloneDelaySeconds == 0) selectedColor else unselectedColor)

        binding.btnDelayChip3.background = if (standaloneDelaySeconds == 3) selectedBg else unselectedBg
        binding.btnDelayChip3.setTextColor(if (standaloneDelaySeconds == 3) selectedColor else unselectedColor)

        binding.btnDelayChip5.background = if (standaloneDelaySeconds == 5) selectedBg else unselectedBg
        binding.btnDelayChip5.setTextColor(if (standaloneDelaySeconds == 5) selectedColor else unselectedColor)

        binding.btnDelayChip10.background = if (standaloneDelaySeconds == 10) selectedBg else unselectedBg
        binding.btnDelayChip10.setTextColor(if (standaloneDelaySeconds == 10) selectedColor else unselectedColor)

        binding.btnDelayChip15.background = if (standaloneDelaySeconds == 15) selectedBg else unselectedBg
        binding.btnDelayChip15.setTextColor(if (standaloneDelaySeconds == 15) selectedColor else unselectedColor)
    }

    private fun setStandaloneDelay(delaySecs: Int) {
        if (isDelayActive) {
            cancelDelay()
        }
        standaloneDelaySeconds = delaySecs
        updateDelayChipsUI()
        soundHaptic.vibrateShort()
    }

    private fun selectQuickTimer(timer: QuickTimer) {
        selectedQuickTimerId = timer.id
        selectedTimerName = timer.name
        selectedTimerBaseSeconds = timer.durationSeconds
        standaloneTimerTotalSeconds = timer.durationSeconds
        standaloneTimerRemainingSeconds = timer.durationSeconds

        if (isDelayActive) {
            cancelDelay()
        }
        standaloneCountDownTimer?.cancel()
        isStandaloneTimerRunning = false
        binding.btnTimerToggle.text = "Start"

        binding.tvTimerLabel.text = timer.name.uppercase()
        updateStandaloneTimerDisplay(timer.durationSeconds)

        standaloneDelaySeconds = timer.delaySeconds
        updateDelayChipsUI()

        quickTimersAdapter.setSelectedId(timer.id)
        prefs.edit().putLong(KEY_SELECTED_TIMER_ID, timer.id).apply()
        soundHaptic.vibrateShort()
    }

    private fun addSecondsToStandaloneTimer(secsToAdd: Int) {
        if (isDelayActive) {
            cancelDelay()
        }
        standaloneTimerTotalSeconds += secsToAdd
        standaloneTimerRemainingSeconds += secsToAdd
        if (isStandaloneTimerRunning) {
            startStandaloneCountDown(standaloneTimerRemainingSeconds * 1000L, fromRestore = false)
        } else {
            updateStandaloneTimerDisplay(standaloneTimerRemainingSeconds)
            binding.btnTimerToggle.text = if (standaloneTimerRemainingSeconds < standaloneTimerTotalSeconds) "Resume" else "Start"
        }
        soundHaptic.vibrateShort()
    }

    private fun startDelayCountdown(seconds: Int, fromRestore: Boolean = false) {
        isDelayActive = true
        delayRemainingSeconds = seconds
        delayTargetEndTime = SystemClock.elapsedRealtime() + (seconds * 1000L)

        binding.layoutPrepNotice.visibility = View.VISIBLE
        binding.tvPrepNoticeText.text = "⏳ PREPARATION · GET READY! (${seconds}s)"
        binding.tvTimerLabel.text = "⏳ GET READY..."
        binding.btnTimerToggle.text = "Cancel"
        updateStandaloneTimerDisplay(delayRemainingSeconds)

        if (!fromRestore) {
            soundHaptic.playTick()
        }

        delayCountDownTimer?.cancel()
        delayCountDownTimer = object : CountDownTimer(seconds * 1000L, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                delayRemainingSeconds = ((millisUntilFinished + 999) / 1000).toInt()
                updateStandaloneTimerDisplay(delayRemainingSeconds)
                binding.tvPrepNoticeText.text = "⏳ PREPARATION · GET READY! (${delayRemainingSeconds}s)"
                if (delayRemainingSeconds in 1..3) {
                    soundHaptic.playTick()
                }
            }

            override fun onFinish() {
                isDelayActive = false
                binding.layoutPrepNotice.visibility = View.GONE
                soundHaptic.playGo()
                startStandaloneCountDown(standaloneTimerTotalSeconds * 1000L, fromRestore = false)
            }
        }.start()
    }

    private fun cancelDelay() {
        isDelayActive = false
        delayCountDownTimer?.cancel()
        binding.layoutPrepNotice.visibility = View.GONE
        binding.tvTimerLabel.text = selectedTimerName.uppercase()
        updateStandaloneTimerDisplay(standaloneTimerRemainingSeconds)
        binding.btnTimerToggle.text = "Start"
        soundHaptic.vibrateShort()
    }

    private fun skipDelay() {
        isDelayActive = false
        delayCountDownTimer?.cancel()
        binding.layoutPrepNotice.visibility = View.GONE
        soundHaptic.playGo()
        startStandaloneCountDown(standaloneTimerTotalSeconds * 1000L, fromRestore = false)
    }

    private fun startStandaloneCountDown(durationMillis: Long, fromRestore: Boolean = false) {
        delayCountDownTimer?.cancel()
        isDelayActive = false
        binding.layoutPrepNotice.visibility = View.GONE
        binding.tvTimerLabel.text = selectedTimerName.uppercase()

        standaloneCountDownTimer?.cancel()
        standaloneTargetEndTime = SystemClock.elapsedRealtime() + durationMillis
        isStandaloneTimerRunning = true
        binding.btnTimerToggle.text = "Pause"
        if (!fromRestore) {
            soundHaptic.playGo()
        }

        standaloneCountDownTimer = object : CountDownTimer(durationMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                standaloneTimerRemainingSeconds = ((millisUntilFinished + 999) / 1000).toInt()
                updateStandaloneTimerDisplay(standaloneTimerRemainingSeconds)
                if (standaloneTimerRemainingSeconds in 1..3) {
                    soundHaptic.playTick()
                }
            }

            override fun onFinish() {
                isStandaloneTimerRunning = false
                binding.btnTimerToggle.text = "Start"
                soundHaptic.playTimerAlarm()

                // Reset countdown and display to the SELECTED timer's configured time
                standaloneTimerRemainingSeconds = selectedTimerBaseSeconds
                standaloneTimerTotalSeconds = selectedTimerBaseSeconds
                updateStandaloneTimerDisplay(selectedTimerBaseSeconds)
                binding.tvTimerLabel.text = selectedTimerName.uppercase()

                Toast.makeText(this@MainActivity, "Time completed: $selectedTimerName!", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun toggleStandaloneTimer(forceStart: Boolean = false) {
        if (isDelayActive) {
            cancelDelay()
            return
        }

        if (isStandaloneTimerRunning && !forceStart) {
            // Pause
            isStandaloneTimerRunning = false
            standaloneCountDownTimer?.cancel()
            binding.btnTimerToggle.text = "Resume"
            soundHaptic.vibrateShort()
        } else {
            // Start or Resume
            if (standaloneTimerRemainingSeconds <= 0) {
                standaloneTimerRemainingSeconds = selectedTimerBaseSeconds
                standaloneTimerTotalSeconds = selectedTimerBaseSeconds
            }

            val isResuming = standaloneTimerRemainingSeconds < standaloneTimerTotalSeconds
            if (!isResuming && standaloneDelaySeconds > 0) {
                startDelayCountdown(standaloneDelaySeconds, fromRestore = false)
            } else {
                startStandaloneCountDown(standaloneTimerRemainingSeconds * 1000L, fromRestore = false)
            }
        }
    }

    private fun resetStandaloneTimer() {
        if (isDelayActive) {
            cancelDelay()
        }
        isStandaloneTimerRunning = false
        standaloneCountDownTimer?.cancel()
        standaloneTimerTotalSeconds = selectedTimerBaseSeconds
        standaloneTimerRemainingSeconds = selectedTimerBaseSeconds
        updateStandaloneTimerDisplay(standaloneTimerRemainingSeconds)
        binding.btnTimerToggle.text = "Start"
        binding.tvTimerLabel.text = selectedTimerName.uppercase()
        soundHaptic.vibrateShort()
    }

    private fun updateStandaloneTimerDisplay(seconds: Int) {
        val mins = seconds / 60
        val secs = seconds % 60
        binding.tvTimerDisplay.text = String.format("%02d:%02d", mins, secs)
    }

    // --- Dialogs ---

    private fun showSelectExercisesDialog() {
        val dialog = Dialog(this)
        val dBinding = DialogSelectExercisesBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        val selectedIds = mutableSetOf<Long>()
        routineItems.forEach { selectedIds.add(it.exercise.id) }

        var dialogCategoryFilter: Category? = null

        fun getFilteredDialogList(): List<Exercise> {
            return allExercises.filter { dialogCategoryFilter == null || it.category == dialogCategoryFilter }
        }

        val adapter = SelectableExercisesAdapter(
            items = getFilteredDialogList(),
            selectedIds = selectedIds,
            onSelectionChanged = { count ->
                dBinding.btnAddSelected.text = "Add ($count)"
            }
        )
        dBinding.rvSelectableExercises.layoutManager = LinearLayoutManager(this)
        dBinding.rvSelectableExercises.adapter = adapter
        dBinding.btnAddSelected.text = "Add (${selectedIds.size})"

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val selBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
        val unselBg = ContextCompat.getDrawable(this, R.drawable.bg_chip)
        val selColor = getColorFromAttr(R.attr.appBackgroundColor)
        val unselColor = getColorFromAttr(R.attr.appTextPrimaryColor)

        fun updateChips() {
            dBinding.filterAll.background = if (dialogCategoryFilter == null) selBg else unselBg
            dBinding.filterAll.setTextColor(if (dialogCategoryFilter == null) selColor else unselColor)

            dBinding.filterJalon.background = if (dialogCategoryFilter == Category.JALON) selBg else unselBg
            dBinding.filterJalon.setTextColor(if (dialogCategoryFilter == Category.JALON) selColor else unselColor)

            dBinding.filterEmpuje.background = if (dialogCategoryFilter == Category.EMPUJE) selBg else unselBg
            dBinding.filterEmpuje.setTextColor(if (dialogCategoryFilter == Category.EMPUJE) selColor else unselColor)

            dBinding.filterPierna.background = if (dialogCategoryFilter == Category.PIERNA) selBg else unselBg
            dBinding.filterPierna.setTextColor(if (dialogCategoryFilter == Category.PIERNA) selColor else unselColor)

            dBinding.filterCore.background = if (dialogCategoryFilter == Category.CORE) selBg else unselBg
            dBinding.filterCore.setTextColor(if (dialogCategoryFilter == Category.CORE) selColor else unselColor)

            adapter.updateData(getFilteredDialogList())
        }

        updateChips()

        dBinding.filterAll.setOnClickListener { dialogCategoryFilter = null; updateChips() }
        dBinding.filterJalon.setOnClickListener { dialogCategoryFilter = Category.JALON; updateChips() }
        dBinding.filterEmpuje.setOnClickListener { dialogCategoryFilter = Category.EMPUJE; updateChips() }
        dBinding.filterPierna.setOnClickListener { dialogCategoryFilter = Category.PIERNA; updateChips() }
        dBinding.filterCore.setOnClickListener { dialogCategoryFilter = Category.CORE; updateChips() }

        dBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dBinding.btnAddSelected.setOnClickListener {
            val existingIds = routineItems.map { it.exercise.id }.toSet()
            for (id in selectedIds) {
                if (!existingIds.contains(id)) {
                    val ex = allExercises.find { it.id == id }
                    if (ex != null) {
                        routineItems.add(WorkoutItem(exercise = ex))
                    }
                }
            }
            routineItems.removeAll { !selectedIds.contains(it.exercise.id) }

            updateRoutineUI()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showAddExerciseDialog() {
        val dialog = Dialog(this)
        val dBinding = DialogAddExerciseBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        var chosenCat = Category.JALON

        val selBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
        val unselBg = ContextCompat.getDrawable(this, R.drawable.bg_chip)
        val selColor = getColorFromAttr(R.attr.appBackgroundColor)
        val unselColor = getColorFromAttr(R.attr.appTextPrimaryColor)

        fun updateCatSelection() {
            dBinding.chipJalon.background = if (chosenCat == Category.JALON) selBg else unselBg
            dBinding.chipJalon.setTextColor(if (chosenCat == Category.JALON) selColor else unselColor)

            dBinding.chipEmpuje.background = if (chosenCat == Category.EMPUJE) selBg else unselBg
            dBinding.chipEmpuje.setTextColor(if (chosenCat == Category.EMPUJE) selColor else unselColor)

            dBinding.chipPierna.background = if (chosenCat == Category.PIERNA) selBg else unselBg
            dBinding.chipPierna.setTextColor(if (chosenCat == Category.PIERNA) selColor else unselColor)

            dBinding.chipCore.background = if (chosenCat == Category.CORE) selBg else unselBg
            dBinding.chipCore.setTextColor(if (chosenCat == Category.CORE) selColor else unselColor)
        }

        updateCatSelection()

        dBinding.chipJalon.setOnClickListener { chosenCat = Category.JALON; updateCatSelection() }
        dBinding.chipEmpuje.setOnClickListener { chosenCat = Category.EMPUJE; updateCatSelection() }
        dBinding.chipPierna.setOnClickListener { chosenCat = Category.PIERNA; updateCatSelection() }
        dBinding.chipCore.setOnClickListener { chosenCat = Category.CORE; updateCatSelection() }

        dBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dBinding.btnSaveExercise.setOnClickListener {
            val name = dBinding.etExerciseName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Enter exercise name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val rest = dBinding.etDefaultRest.text.toString().toIntOrNull() ?: 90

            dbHelper.addExercise(name, chosenCat, rest)
            loadExercises()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showEditRestDialog(exercise: Exercise) {
        val dialog = Dialog(this)
        val dBinding = DialogEditRestBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        dBinding.tvExerciseName.text = exercise.name
        dBinding.etRestInput.setText("${exercise.defaultRestSeconds}")

        dBinding.btnPreset45.setOnClickListener { dBinding.etRestInput.setText("45") }
        dBinding.btnPreset60.setOnClickListener { dBinding.etRestInput.setText("60") }
        dBinding.btnPreset90.setOnClickListener { dBinding.etRestInput.setText("90") }
        dBinding.btnPreset120.setOnClickListener { dBinding.etRestInput.setText("120") }

        dBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dBinding.btnSaveRest.setOnClickListener {
            val rest = dBinding.etRestInput.text.toString().toIntOrNull() ?: exercise.defaultRestSeconds
            dbHelper.updateDefaultRest(exercise.id, rest)
            loadExercises()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showAddTimerDialog() {
        val dialog = Dialog(this)
        val dBinding = DialogAddTimerBinding.inflate(layoutInflater)
        dialog.setContentView(dBinding.root)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        val selBg = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
        val unselBg = ContextCompat.getDrawable(this, R.drawable.bg_chip)
        val selColor = getColorFromAttr(R.attr.appBackgroundColor)
        val unselColor = getColorFromAttr(R.attr.appTextPrimaryColor)

        fun updateDialogDelayChips(selectedDelay: Int) {
            dBinding.btnDelay0.background = if (selectedDelay == 0) selBg else unselBg
            dBinding.btnDelay0.setTextColor(if (selectedDelay == 0) selColor else unselColor)

            dBinding.btnDelay3.background = if (selectedDelay == 3) selBg else unselBg
            dBinding.btnDelay3.setTextColor(if (selectedDelay == 3) selColor else unselColor)

            dBinding.btnDelay5.background = if (selectedDelay == 5) selBg else unselBg
            dBinding.btnDelay5.setTextColor(if (selectedDelay == 5) selColor else unselColor)

            dBinding.btnDelay10.background = if (selectedDelay == 10) selBg else unselBg
            dBinding.btnDelay10.setTextColor(if (selectedDelay == 10) selColor else unselColor)
        }

        dBinding.btnDelay0.setOnClickListener {
            dBinding.etTimerDelay.setText("0")
            updateDialogDelayChips(0)
        }
        dBinding.btnDelay3.setOnClickListener {
            dBinding.etTimerDelay.setText("3")
            updateDialogDelayChips(3)
        }
        dBinding.btnDelay5.setOnClickListener {
            dBinding.etTimerDelay.setText("5")
            updateDialogDelayChips(5)
        }
        dBinding.btnDelay10.setOnClickListener {
            dBinding.etTimerDelay.setText("10")
            updateDialogDelayChips(10)
        }

        dBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dBinding.btnSaveTimer.setOnClickListener {
            val name = dBinding.etTimerName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Enter a name for the timer", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val mins = dBinding.etTimerMinutes.text.toString().toIntOrNull() ?: 0
            val secs = dBinding.etTimerSeconds.text.toString().toIntOrNull() ?: 0
            val totalSeconds = (mins * 60) + secs
            if (totalSeconds <= 0) {
                Toast.makeText(this, "Duration must be greater than 0", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val delaySeconds = dBinding.etTimerDelay.text.toString().toIntOrNull() ?: 0

            val newId = dbHelper.addQuickTimer(name, totalSeconds, delaySeconds)
            loadQuickTimers()
            val newTimer = QuickTimer(newId, name, totalSeconds, delaySeconds)
            selectQuickTimer(newTimer)
            Toast.makeText(this, "Timer '$name' created and selected", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }
}
