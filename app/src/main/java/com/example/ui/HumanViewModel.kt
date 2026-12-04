package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppDatabase
import com.example.data.local.Human
import com.example.data.local.HumanStats
import com.example.data.repository.GameRepository
import com.example.data.repository.GameRepositoryImpl
import com.example.data.repository.SoulRepository
import com.example.di.AppModule
import com.example.model.LifeStage
import com.example.model.ViceAction
import com.example.sim.DilemmaChoice
import com.example.sim.GameEngine
import com.example.sim.HumanagotchiMilestone
import com.example.sim.LifeDilemma
import com.example.sim.LifeDilemmaManager
import com.example.sim.MilestoneTracker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel backed by the singleton [AppDatabase], [GameRepository], [SoulRepository],
 * [GameEngine], [LifeDilemmaManager], and [MilestoneTracker] injected via [AppModule].
 * Exposes reactive [StateFlow] streams for the current [Human], [HumanStats], active [LifeDilemma],
 * and unlocked [HumanagotchiMilestone] badges.
 */
class HumanViewModel(
    private val appDatabase: AppDatabase,
    private val repository: SoulRepository,
    private val gameEngine: GameEngine = GameEngine(),
    private val gameRepository: GameRepository = GameRepositoryImpl(appDatabase),
    private val dilemmaManager: LifeDilemmaManager = LifeDilemmaManager(),
    private val milestoneTracker: MilestoneTracker = MilestoneTracker()
) : ViewModel() {

    val activeDilemma: StateFlow<LifeDilemma?> = dilemmaManager.activeDilemma
    val milestones: StateFlow<List<HumanagotchiMilestone>> = milestoneTracker.milestones
    val recentlyUnlockedMilestone: StateFlow<HumanagotchiMilestone?> = milestoneTracker.recentlyUnlocked

    val activeHuman: StateFlow<Human?> = gameRepository.activeHumanFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    val currentHumanStats: StateFlow<HumanStats?> = gameRepository.currentHumanStatsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    val allHumans: StateFlow<List<Human>> = gameRepository.allHumansFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    fun saveHuman(human: Human) {
        viewModelScope.launch {
            gameRepository.saveHuman(human)
        }
    }

    suspend fun loadSavedHuman(): Human? = gameRepository.loadActiveHuman()

    fun updateHumanStatus(id: String, health: Float, happiness: Float, lifeStage: LifeStage) {
        viewModelScope.launch {
            appDatabase.humanDao().updateHumanStatus(
                id = id,
                health = health,
                happiness = happiness,
                lifeStage = lifeStage
            )
        }
    }

    fun advanceActiveHuman(
        isSleeping: Boolean = false,
        elapsedSeconds: Float = 1f,
        survivalDays: Int = 0
    ) {
        viewModelScope.launch {
            val current = gameRepository.loadActiveHuman() ?: return@launch
            val updated = gameEngine.advanceHuman(
                human = current,
                isSleeping = isSleeping,
                elapsedSeconds = elapsedSeconds
            )
            gameRepository.updateHuman(updated)
            milestoneTracker.evaluateHuman(updated, survivalDays = survivalDays)
        }
    }

    fun indulgeVice(vice: ViceAction) {
        viewModelScope.launch {
            val current = gameRepository.loadActiveHuman() ?: return@launch
            val updated = gameEngine.applyVice(current, vice)
            gameRepository.updateHuman(updated)
        }
    }

    fun triggerRandomDilemma() {
        viewModelScope.launch {
            val activeName = gameRepository.loadActiveHuman()?.name
            dilemmaManager.triggerRandomScenario(humanName = activeName)
        }
    }

    fun resolveDilemma(choice: DilemmaChoice, survivalDays: Int = 0) {
        viewModelScope.launch {
            val current = gameRepository.loadActiveHuman()
            if (current != null) {
                val updated = dilemmaManager.applyChoice(current, choice)
                gameRepository.updateHuman(updated)
                milestoneTracker.evaluateHuman(updated, survivalDays = survivalDays, resolvedDilemma = true)
            } else {
                dilemmaManager.dismissDilemma()
            }
        }
    }

    fun dismissDilemma() {
        dilemmaManager.dismissDilemma()
    }

    fun evaluateHumanMilestones(survivalDays: Int) {
        viewModelScope.launch {
            val current = gameRepository.loadActiveHuman() ?: return@launch
            milestoneTracker.evaluateHuman(current, survivalDays = survivalDays)
        }
    }

    fun feedHuman() {
        viewModelScope.launch {
            repository.feedCharacter()
        }
    }

    fun sleepHuman() {
        viewModelScope.launch {
            repository.sleepCharacter()
        }
    }

    fun socializeHuman() {
        viewModelScope.launch {
            repository.socializeCharacter()
        }
    }

    fun relaxHuman() {
        viewModelScope.launch {
            repository.relaxCharacter()
        }
    }

    companion object {
        /**
         * ViewModelProvider.Factory retrieving the singleton [AppDatabase], [GameRepository],
         * [SoulRepository], and [GameEngine] from [AppModule] / [HumanagotchiApplication].
         */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY]
                    ?: error("Application key is required to resolve AppDatabase singleton")
                val container = AppModule.provideContainer(application)
                HumanViewModel(
                    appDatabase = container.appDatabase,
                    repository = container.soulRepository,
                    gameEngine = container.gameEngine,
                    gameRepository = container.gameRepository,
                    dilemmaManager = container.lifeDilemmaManager,
                    milestoneTracker = container.milestoneTracker
                )
            }
        }

        /**
         * Direct factory helper for tests or explicit constructor injection.
         */
        fun provideFactory(
            appDatabase: AppDatabase,
            repository: SoulRepository = AppModule.provideSoulRepository(appDatabase),
            gameEngine: GameEngine = GameEngine(),
            gameRepository: GameRepository = AppModule.provideGameRepository(appDatabase),
            dilemmaManager: LifeDilemmaManager = LifeDilemmaManager(),
            milestoneTracker: MilestoneTracker = MilestoneTracker()
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                HumanViewModel(
                    appDatabase = appDatabase,
                    repository = repository,
                    gameEngine = gameEngine,
                    gameRepository = gameRepository,
                    dilemmaManager = dilemmaManager,
                    milestoneTracker = milestoneTracker
                )
            }
        }
    }
}
