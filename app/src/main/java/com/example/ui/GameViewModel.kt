package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ScoreRepository
import com.example.utils.SoundSynth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class GameState {
    START, PLAYING, PAUSED, OVER
}

data class Pipe(
    var x: Float,
    val topHeight: Float,
    val bottomHeight: Float,
    var passed: Boolean = false
)

data class JetParticle(
    val x: Float,
    val y: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float,
    val colorType: Int, // 0 for pink/magenta, 1 for cyan, 2 for neon-green/yellow
    var size: Float
)

data class BackgroundDrone(
    var x: Float,
    var y: Float,
    val speed: Float,
    val size: Float,
    val colorType: Int
)

data class RainDrop(
    var x: Float,
    var y: Float,
    val length: Float,
    val speed: Float
)

class GameViewModel(private val repository: ScoreRepository) : ViewModel() {
    val virtualWidth = 1000f
    val virtualHeight = 1600f

    var birdY = MutableStateFlow(800f)
    var birdVelocity = 0f
    val birdX = 250f
    val birdRadius = 35f

    private val gravity = 0.58f
    private val maxFallVelocity = 17f
    private val flapStrength = -12.2f

    private val _gameState = MutableStateFlow(GameState.START)
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _score = MutableStateFlow(0)
    val score: StateFlow<Int> = _score.asStateFlow()

    private val _level = MutableStateFlow(1)
    val level: StateFlow<Int> = _level.asStateFlow()

    private val _highScore = MutableStateFlow(0)
    val highScore: StateFlow<Int> = _highScore.asStateFlow()

    private val _pipes = MutableStateFlow<List<Pipe>>(emptyList())
    val pipes: StateFlow<List<Pipe>> = _pipes.asStateFlow()

    private val _particles = MutableStateFlow<List<JetParticle>>(emptyList())
    val particles: StateFlow<List<JetParticle>> = _particles.asStateFlow()

    private val _drones = MutableStateFlow<List<BackgroundDrone>>(emptyList())
    val drones: StateFlow<List<BackgroundDrone>> = _drones.asStateFlow()

    private val _rain = MutableStateFlow<List<RainDrop>>(emptyList())
    val rain: StateFlow<List<RainDrop>> = _rain.asStateFlow()

    private val _sparkles = MutableStateFlow<List<JetParticle>>(emptyList())
    val sparkles: StateFlow<List<JetParticle>> = _sparkles.asStateFlow()

    init {
        viewModelScope.launch {
            repository.topScore.collectLatest { topScoreEntity ->
                _highScore.value = topScoreEntity?.score ?: 912
            }
        }

        val list = mutableListOf<RainDrop>()
        for (i in 0 until 40) {
            list.add(
                RainDrop(
                    x = Random.nextFloat() * virtualWidth,
                    y = Random.nextFloat() * virtualHeight,
                    length = 15f + Random.nextFloat() * 25f,
                    speed = 12f + Random.nextFloat() * 15f
                )
            )
        }
        _rain.value = list

        val droneList = mutableListOf<BackgroundDrone>()
        for (i in 0 until 5) {
            droneList.add(
                BackgroundDrone(
                    x = Random.nextFloat() * virtualWidth,
                    y = 1000f + Random.nextFloat() * 400f,
                    speed = 1.5f + Random.nextFloat() * 3f,
                    size = 10f + Random.nextFloat() * 12f,
                    colorType = Random.nextInt(3)
                )
            )
        }
        _drones.value = droneList
    }

    fun startGame() {
        birdY.value = 800f
        birdVelocity = 0f
        _score.value = 0
        _level.value = 1
        _pipes.value = emptyList()
        _particles.value = emptyList()
        _sparkles.value = emptyList()

        spawnPipe(1200f)
        spawnPipe(1800f)
        spawnPipe(2400f)

        _gameState.value = GameState.PLAYING
    }

    fun flap() {
        if (_gameState.value == GameState.PLAYING) {
            birdVelocity = flapStrength
            SoundSynth.playFlap()

            val currentList = _particles.value.toMutableList()
            for (i in 0 until 8) {
                currentList.add(
                    JetParticle(
                        x = birdX - birdRadius,
                        y = birdY.value,
                        vx = -4f - Random.nextFloat() * 6f,
                        vy = -3f + Random.nextFloat() * 6f,
                        alpha = 1.0f,
                        colorType = Random.nextInt(3),
                        size = 8f + Random.nextFloat() * 12f
                    )
                )
            }
            _particles.value = currentList
        } else if (_gameState.value == GameState.START || _gameState.value == GameState.OVER) {
            startGame()
        }
    }

    fun togglePause() {
        if (_gameState.value == GameState.PLAYING) {
            _gameState.value = GameState.PAUSED
        } else if (_gameState.value == GameState.PAUSED) {
            _gameState.value = GameState.PLAYING
        }
    }

    fun resetToMenu() {
        _gameState.value = GameState.START
    }

    fun onGameTick() {
        updateBackground()

        if (_gameState.value != GameState.PLAYING) return

        birdVelocity = (birdVelocity + gravity).coerceAtMost(maxFallVelocity)
        birdY.value += birdVelocity

        if (birdY.value < birdRadius) {
            birdY.value = birdRadius
            birdVelocity = 0f
        }
        if (birdY.value > virtualHeight - birdRadius) {
            triggerGameOver()
            return
        }

        val currentLvl = _level.value
        val speed = 5.5f + (currentLvl - 1) * 0.7f

        val jetList = _particles.value.toMutableList()
        val jetIterator = jetList.listIterator()
        while (jetIterator.hasNext()) {
            val p = jetIterator.next()
            p.vx *= 0.94f
            p.vy *= 0.96f
            p.alpha -= 0.045f
            if (p.alpha <= 0f) {
                jetIterator.remove()
            }
        }
        _particles.value = jetList

        val sparkList = _sparkles.value.toMutableList()
        val sparkIterator = sparkList.listIterator()
        while (sparkIterator.hasNext()) {
            val p = sparkIterator.next()
            p.vx *= 0.93f
            p.vy += 0.15f
            p.alpha -= 0.035f
            if (p.alpha <= 0f) {
                sparkIterator.remove()
            }
        }
        _sparkles.value = sparkList

        val pipeList = _pipes.value.map { it.copy() }
        var needsSpawn = false
        var scoreIncremented = false

        for (pipe in pipeList) {
            pipe.x -= speed

            if (!pipe.passed && pipe.x + 75f < birdX) {
                pipe.passed = true
                _score.value += 1
                SoundSynth.playPoint()
                scoreIncremented = true

                val sparklesList = _sparkles.value.toMutableList()
                for (i in 0 until 12) {
                    sparklesList.add(
                        JetParticle(
                            x = birdX + birdRadius,
                            y = birdY.value,
                            vx = -2f + Random.nextFloat() * 6f,
                            vy = -5f + Random.nextFloat() * 10f,
                            alpha = 1.0f,
                            colorType = 1,
                            size = 6f + Random.nextFloat() * 8f
                        )
                    )
                }
                _sparkles.value = sparklesList
            }

            val topBoxLeft = pipe.x
            val topBoxRight = pipe.x + 150f

            if (birdX + birdRadius > topBoxLeft && birdX - birdRadius < topBoxRight) {
                if (birdY.value - birdRadius < pipe.topHeight || birdY.value + birdRadius > pipe.bottomHeight) {
                    triggerGameOver()
                    return
                }
            }
        }

        val filteredPipes = pipeList.filter { it.x > -200f }
        if (filteredPipes.size < pipeList.size) {
            needsSpawn = true
        }

        _pipes.value = filteredPipes

        if (needsSpawn) {
            val rightMostX = filteredPipes.maxOfOrNull { it.x } ?: 1000f
            spawnPipe(rightMostX + 600f)
        }

        if (scoreIncremented) {
            val targetLevel = (_score.value / 10) + 1
            if (targetLevel > _level.value) {
                _level.value = targetLevel
                SoundSynth.playLevelUp()
            }
        }
    }

    private fun updateBackground() {
        val rainList = _rain.value.map { it.copy() }
        for (drop in rainList) {
            drop.y += drop.speed
            drop.x -= 1.5f
            if (drop.y > virtualHeight) {
                drop.y = -drop.length
                drop.x = Random.nextFloat() * virtualWidth
            }
        }
        _rain.value = rainList

        val droneList = _drones.value.map { it.copy() }
        for (drone in droneList) {
            drone.x -= drone.speed
            if (drone.x < -100f) {
                drone.x = virtualWidth + 100f
                drone.y = 1000f + Random.nextFloat() * 400f
            }
        }
        _drones.value = droneList
    }

    private fun spawnPipe(startX: Float) {
        val currentLvl = _level.value
        val gap = (420f - (currentLvl - 1) * 15f).coerceAtLeast(290f)
        val minHeight = 160f
        val maxHeight = virtualHeight - gap - 360f
        val topHeight = minHeight + Random.nextFloat() * (maxHeight - minHeight)
        val bottomHeight = topHeight + gap

        val newList = _pipes.value.toMutableList()
        newList.add(Pipe(x = startX, topHeight = topHeight, bottomHeight = bottomHeight))
        _pipes.value = newList
    }

    private fun triggerGameOver() {
        _gameState.value = GameState.OVER
        SoundSynth.playCrash()

        viewModelScope.launch {
            repository.insertScore(_score.value, _level.value)
        }
    }
}

class GameViewModelFactory(private val repository: ScoreRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GameViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return GameViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
