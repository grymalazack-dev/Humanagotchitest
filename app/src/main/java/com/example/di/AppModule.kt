package com.example.di

import android.content.Context
import com.example.HumanagotchiApplication
import com.example.data.local.ActiveSoulDao
import com.example.data.local.AppDatabase
import com.example.data.local.CharacterDao
import com.example.data.local.HumanDao
import com.example.data.local.HumanagotchiDatabase
import com.example.data.local.SoulHistoryDao
import com.example.data.repository.GameRepository
import com.example.data.repository.GameRepositoryImpl
import com.example.data.repository.SoulRepository
import com.example.sim.GameEngine
import com.example.sim.LifeDilemmaManager
import com.example.sim.LifeSimulationEngine
import com.example.sim.MilestoneTracker

/**
 * Dependency injection contract defining the singleton database, DAOs,
 * repositories, dilemma manager, milestone tracker, and simulation engine exposed to Activities and ViewModels.
 */
interface AppContainer {
    val appDatabase: AppDatabase
    val humanDao: HumanDao
    val characterDao: CharacterDao
    val activeSoulDao: ActiveSoulDao
    val soulHistoryDao: SoulHistoryDao
    val gameRepository: GameRepository
    val soulRepository: SoulRepository
    val gameEngine: GameEngine
    val lifeDilemmaManager: LifeDilemmaManager
    val milestoneTracker: MilestoneTracker
    val simulationEngine: LifeSimulationEngine
}

/**
 * Manual Dependency Injection container providing the singleton [AppDatabase]
 * and its downstream DAOs, [GameRepository], [SoulRepository], [LifeDilemmaManager],
 * [MilestoneTracker], and [LifeSimulationEngine].
 */
class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext = context.applicationContext

    override val appDatabase: AppDatabase by lazy {
        AppModule.provideDatabase(appContext)
    }

    override val humanDao: HumanDao by lazy {
        appDatabase.humanDao()
    }

    override val characterDao: CharacterDao by lazy {
        appDatabase.characterDao()
    }

    override val activeSoulDao: ActiveSoulDao by lazy {
        appDatabase.activeSoulDao()
    }

    override val soulHistoryDao: SoulHistoryDao by lazy {
        appDatabase.soulHistoryDao()
    }

    override val gameRepository: GameRepository by lazy {
        AppModule.provideGameRepository(appDatabase)
    }

    override val soulRepository: SoulRepository by lazy {
        AppModule.provideSoulRepository(appDatabase)
    }

    override val gameEngine: GameEngine by lazy {
        GameEngine()
    }

    override val lifeDilemmaManager: LifeDilemmaManager by lazy {
        LifeDilemmaManager()
    }

    override val milestoneTracker: MilestoneTracker by lazy {
        MilestoneTracker(appContext)
    }

    override val simulationEngine: LifeSimulationEngine by lazy {
        LifeSimulationEngine(
            context = appContext,
            repository = soulRepository,
            gameEngine = gameEngine,
            dilemmaManager = lifeDilemmaManager,
            milestoneTracker = milestoneTracker
        )
    }
}

/**
 * Manual DI Module responsible for providing the singleton [AppDatabase] instance
 * and constructing ViewModel-injectable dependencies.
 */
object AppModule {

    @Volatile
    private var databaseInstance: AppDatabase? = null

    @Volatile
    private var containerInstance: AppContainer? = null

    /**
     * Provides the single application-wide [AppDatabase] instance (thread-safe singleton).
     */
    fun provideDatabase(context: Context): AppDatabase {
        return databaseInstance ?: synchronized(this) {
            databaseInstance ?: HumanagotchiDatabase.getDatabase(context.applicationContext).also {
                databaseInstance = it
            }
        }
    }

    /**
     * Provides a [GameRepository] implementation wired with the singleton [AppDatabase].
     */
    fun provideGameRepository(database: AppDatabase): GameRepository {
        return GameRepositoryImpl(appDatabase = database)
    }

    /**
     * Provides a [SoulRepository] wired with DAOs from the singleton [AppDatabase].
     */
    fun provideSoulRepository(database: AppDatabase): SoulRepository {
        return SoulRepository(
            activeSoulDao = database.activeSoulDao(),
            soulHistoryDao = database.soulHistoryDao(),
            characterDao = database.characterDao(),
            humanDao = database.humanDao()
        )
    }

    /**
     * Provides the shared [AppContainer] singleton for Activities and ViewModels.
     */
    fun provideContainer(context: Context): AppContainer {
        val app = context.applicationContext as? HumanagotchiApplication
        if (app != null) {
            return app.container
        }
        return containerInstance ?: synchronized(this) {
            containerInstance ?: DefaultAppContainer(context.applicationContext).also {
                containerInstance = it
            }
        }
    }
}
