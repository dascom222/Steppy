package com.game.steppy

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.BounceInterpolator
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.game.steppy.databinding.ActivityMainBinding
import kotlin.math.abs
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var sensorManager: SensorManager
    private lateinit var stepSensor: Sensor
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var vibrator: Vibrator
    private lateinit var stepSound: MediaPlayer
    private lateinit var highScoreSound: MediaPlayer
    
    private var stepCount = 0
    private var highScore = 0
    private var isSensorAvailable = false
    private var lastStepTime = 0L
    private val stepDelay = 300L
    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private val threshold = 15.0
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        initViews()
        initSensors()
        initSounds()
        loadHighScore()
        setupClickListeners()
        startCharacterAnimation()
    }
    
    private fun initViews() {
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        sharedPreferences = getSharedPreferences("SteppyPrefs", Context.MODE_PRIVATE)
        
        binding.apply {
            stepCounterCard.alpha = 0f
            stepCounterCard.animate()
                .alpha(1f)
                .setDuration(800)
                .start()
            
            characterView.alpha = 0f
            characterView.animate()
                .alpha(1f)
                .setDuration(1000)
                .setStartDelay(300)
                .start()
        }
    }
    
    private fun initSensors() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        
        if (stepSensor != null) {
            isSensorAvailable = true
            sensorManager.registerListener(
                this,
                stepSensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        } else {
            binding.sensorStatusText.text = "Датчик шагов недоступен"
            binding.sensorStatusText.setTextColor(
                ContextCompat.getColor(this, android.R.color.holo_red_dark)
            )
        }
    }
    
    private fun initSounds() {
        stepSound = MediaPlayer.create(this, R.raw.step_sound)
        highScoreSound = MediaPlayer.create(this, R.raw.high_score_sound)
    }
    
    private fun loadHighScore() {
        highScore = sharedPreferences.getInt("high_score", 0)
        binding.highScoreText.text = "Рекорд: $highScore"
    }
    
    private fun saveHighScore() {
        if (stepCount > highScore) {
            highScore = stepCount
            sharedPreferences.edit().putInt("high_score", highScore).apply()
            binding.highScoreText.text = "Рекорд: $highScore"
            playHighScoreAnimation()
            highScoreSound.start()
        }
    }
    
    private fun setupClickListeners() {
        binding.resetButton.setOnClickListener {
            animateButtonClick(it) {
                stepCount = 0
                updateStepCount()
                Toast.makeText(this, "Счет сброшен", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.shareButton.setOnClickListener {
            animateButtonClick(it) {
                Toast.makeText(this, "Поделиться результатом", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun animateButtonClick(view: View, action: () -> Unit) {
        view.animate()
            .scaleX(0.9f)
            .scaleY(0.9f)
            .setDuration(100)
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .withEndAction {
                        action()
                    }
                    .start()
            }
            .start()
    }
    
    private fun startCharacterAnimation() {
        val animator = ValueAnimator.ofFloat(0f, 1f)
        animator.duration = 2000
        animator.repeatCount = ValueAnimator.INFINITE
        animator.repeatMode = ValueAnimator.REVERSE
        animator.interpolator = AccelerateDecelerateInterpolator()
        
        animator.addUpdateListener { animation ->
            val value = animation.animatedValue as Float
            binding.characterView.translationY = -value * 40f
        }
        
        animator.start()
    }
    
    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
            
            val deltaX = abs(lastX - x)
            val deltaY = abs(lastY - y)
            val deltaZ = abs(lastZ - z)
            
            val acceleration = sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ)
            
            if (acceleration > threshold && System.currentTimeMillis() - lastStepTime > stepDelay) {
                lastStepTime = System.currentTimeMillis()
                stepCount++
                updateStepCount()
                playStepAnimation()
                vibrate()
                stepSound.start()
                
                if (stepCount % 10 == 0) {
                    playMilestoneAnimation()
                }
            }
            
            lastX = x
            lastY = y
            lastZ = z
        }
    }
    
    private fun updateStepCount() {
        binding.stepCountText.text = stepCount.toString()
        
        val scaleAnimator = ValueAnimator.ofFloat(1f, 1.2f, 1f)
        scaleAnimator.duration = 300
        scaleAnimator.addUpdateListener { animation ->
            val scale = animation.animatedValue as Float
            binding.stepCountText.scaleX = scale
            binding.stepCountText.scaleY = scale
        }
        scaleAnimator.start()
        
        saveHighScore()
    }
    
    private fun playStepAnimation() {
        binding.characterView.animate()
            .scaleX(1.3f)
            .scaleY(1.3f)
            .setDuration(150)
            .withEndAction {
                binding.characterView.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .start()
            }
            .start()
        
        binding.stepCounterCard.animate()
            .translationY(-20f)
            .setDuration(100)
            .withEndAction {
                binding.stepCounterCard.animate()
                    .translationY(0f)
                    .setDuration(100)
                    .start()
            }
            .start()
    }
    
    private fun playMilestoneAnimation() {
        binding.milestoneText.alpha = 0f
        binding.milestoneText.text = "🎉 $stepCount шагов! 🎉"
        binding.milestoneText.translationY = 100f
        
        binding.milestoneText.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(500)
            .setInterpolator(BounceInterpolator())
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    binding.milestoneText.animate()
                        .alpha(0f)
                        .translationY(-100f)
                        .setDuration(500)
                        .setStartDelay(1000)
                        .start()
                }
            })
            .start()
    }
    
    private fun playHighScoreAnimation() {
        binding.highScoreText.setTextColor(
            ContextCompat.getColor(this, android.R.color.holo_green_dark)
        )
        
        val animator = ValueAnimator.ofFloat(1f, 1.5f, 1f)
        animator.duration = 1000
        animator.repeatCount = 3
        animator.addUpdateListener { animation ->
            val scale = animation.animatedValue as Float
            binding.highScoreText.scaleX = scale
            binding.highScoreText.scaleY = scale
        }
        
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                binding.highScoreText.setTextColor(
                    ContextCompat.getColor(this@MainActivity, android.R.color.white)
                )
            }
        })
        
        animator.start()
    }
    
    private fun vibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(
                    50,
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(50)
        }
    }
    
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Не используется
    }
    
    override fun onResume() {
        super.onResume()
        if (isSensorAvailable) {
            sensorManager.registerListener(
                this,
                stepSensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }
    }
    
    override fun onPause() {
        super.onPause()
        if (isSensorAvailable) {
            sensorManager.unregisterListener(this)
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        stepSound.release()
        highScoreSound.release()
        if (isSensorAvailable) {
            sensorManager.unregisterListener(this)
        }
    }
}