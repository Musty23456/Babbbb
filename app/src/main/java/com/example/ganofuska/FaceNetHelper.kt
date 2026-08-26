package com.example.ganofuska

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.sqrt

/**
 * Wannan class din ke amfani da model din mobilefacenet.tflite domin
 * mayar da hoton fuska (bitmap) zuwa "embedding" - jerin lambobi wanda
 * ke wakiltar fasalin fuskar. Fuskoki iri daya suna samar da embeddings
 * masu kama da juna, don haka za mu iya kwatanta su.
 */
class FaceNetHelper(context: Context) {

    private val interpreter: Interpreter
    private val inputSize = 112 // mobilefacenet yana bukatar hoto 112x112
    private val embeddingDim: Int

    init {
        val model = loadModelFile(context, "mobilefacenet.tflite")
        interpreter = Interpreter(model)
        embeddingDim = interpreter.getOutputTensor(0).shape()[1]
    }

    private fun loadModelFile(context: Context, filename: String): ByteBuffer {
        val fd = context.assets.openFd(filename)
        val inputStream = FileInputStream(fd.fileDescriptor)
        val channel = inputStream.channel
        return channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
    }

    fun getEmbedding(faceBitmap: Bitmap): FloatArray {
        val resized = Bitmap.createScaledBitmap(faceBitmap, inputSize, inputSize, true)
        val inputBuffer = ByteBuffer.allocateDirect(4 * inputSize * inputSize * 3)
        inputBuffer.order(ByteOrder.nativeOrder())

        val pixels = IntArray(inputSize * inputSize)
        resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)

        for (pixel in pixels) {
            val r = (pixel shr 16 and 0xFF)
            val g = (pixel shr 8 and 0xFF)
            val b = (pixel and 0xFF)
            // Daidaita launi zuwa tsakanin -1 zuwa 1, yadda model din ke bukata
            inputBuffer.putFloat((r - 127.5f) / 127.5f)
            inputBuffer.putFloat((g - 127.5f) / 127.5f)
            inputBuffer.putFloat((b - 127.5f) / 127.5f)
        }

        val output = Array(1) { FloatArray(embeddingDim) }
        interpreter.run(inputBuffer, output)
        return output[0]
    }

    companion object {
        /**
         * Yana kwatanta embeddings guda biyu, ya mayar da adadi tsakanin -1 da 1.
         * Yawan lambar (kusa da 1) yana nufin fuskokin sun yi kama sosai.
         */
        fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
            var dot = 0f
            var normA = 0f
            var normB = 0f
            for (i in a.indices) {
                dot += a[i] * b[i]
                normA += a[i] * a[i]
                normB += b[i] * b[i]
            }
            val denom = sqrt(normA) * sqrt(normB)
            return if (denom == 0f) 0f else dot / denom
        }
    }
}
