package com.example.ganofuska

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.ganofuska.databinding.ActivityMainBinding
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var faceStore: FaceStore
    private lateinit var faceNetHelper: FaceNetHelper
    private lateinit var textToSpeech: TextToSpeech

    private var imageCapture: ImageCapture? = null

    // Idan kamancin fuska ya wuce wannan adadi (0.0 zuwa 1.0), an gane fuskar.
    private val RECOGNITION_THRESHOLD = 0.6f

    private val cameraPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCamera()
        } else {
            Toast.makeText(this, "Ana bukatar izinin camera domin app din ya yi aiki.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        faceStore = FaceStore(this)
        faceNetHelper = FaceNetHelper(this)
        textToSpeech = TextToSpeech(this, this)

        binding.btnScan.setOnClickListener { captureAndRecognize() }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech.language = Locale.getDefault()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )
            } catch (e: Exception) {
                Toast.makeText(this, "An kasa bude camera: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun captureAndRecognize() {
        val capture = imageCapture ?: return
        binding.tvResult.text = "Ana duba fuska..."

        capture.takePicture(
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = imageProxyToBitmap(image)
                    image.close()
                    if (bitmap != null) {
                        detectFace(bitmap)
                    } else {
                        binding.tvResult.text = "An kasa daukar hoto. Sake gwadawa."
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    binding.tvResult.text = "Kuskure: ${exception.message}"
                }
            }
        )
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        val bitmap = image.toBitmap()
        val rotation = image.imageInfo.rotationDegrees
        if (rotation == 0) return bitmap

        val matrix = Matrix()
        matrix.postRotate(rotation.toFloat())
        // Front camera hoto galibi ana bukatar juyawa (mirror) domin ya zama daidai
        matrix.postScale(-1f, 1f)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun detectFace(bitmap: Bitmap) {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .build()
        val detector = FaceDetection.getClient(options)
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        detector.process(inputImage)
            .addOnSuccessListener { faces ->
                if (faces.isEmpty()) {
                    binding.tvResult.text = "Ban ga wata fuska ba. Sake gwadawa."
                    return@addOnSuccessListener
                }
                // Dauki fuska mafi girma a hoto (mafi kusa da camera)
                val largest = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }!!
                val box = largest.boundingBox

                val left = box.left.coerceIn(0, bitmap.width - 1)
                val top = box.top.coerceIn(0, bitmap.height - 1)
                val right = box.right.coerceIn(left + 1, bitmap.width)
                val bottom = box.bottom.coerceIn(top + 1, bitmap.height)

                val faceBitmap = Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
                recognizeFace(faceBitmap)
            }
            .addOnFailureListener {
                binding.tvResult.text = "An kasa gano fuska: ${it.message}"
            }
    }

    private fun recognizeFace(faceBitmap: Bitmap) {
        val embedding = faceNetHelper.getEmbedding(faceBitmap)
        val savedFaces = faceStore.loadAll()

        var bestMatch: String? = null
        var bestScore = -1f

        for (saved in savedFaces) {
            val score = FaceNetHelper.cosineSimilarity(embedding, saved.embedding)
            if (score > bestScore) {
                bestScore = score
                bestMatch = saved.name
            }
        }

        if (bestMatch != null && bestScore >= RECOGNITION_THRESHOLD) {
            binding.tvResult.text = "An gane: $bestMatch"
            speak("Barka $bestMatch")
        } else {
            binding.tvResult.text = "Ban gane wannan fuska ba. Da fatan za a shigar da suna."
            askForName(embedding)
        }
    }

    private fun askForName(embedding: FloatArray) {
        val input = EditText(this)
        input.hint = "Rubuta suna a nan"

        AlertDialog.Builder(this)
            .setTitle("Sabon Fuska")
            .setMessage("Ban gane wannan fuska ba. Menene sunansa?")
            .setView(input)
            .setPositiveButton("Ajiye") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    faceStore.saveFace(name, embedding)
                    binding.tvResult.text = "An ajiye: $name"
                    speak("An ajiye $name")
                } else {
                    Toast.makeText(this, "Ba a shigar da suna ba.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Soke", null)
            .show()
    }

    private fun speak(text: String) {
        textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onDestroy() {
        if (::textToSpeech.isInitialized) {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
        super.onDestroy()
    }
}
