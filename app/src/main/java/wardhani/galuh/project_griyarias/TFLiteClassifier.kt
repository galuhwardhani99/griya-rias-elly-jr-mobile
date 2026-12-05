package wardhani.galuh.project_griyarias.auth

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.BufferedReader
import java.io.FileInputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

data class ClassificationResult(
    val label: String,
    val confidence: Float
)

class TFLiteClassifier(
    private val context: Context,
    private val modelFileName: String = "model.tflite",
    private val labelFileName: String = "labels.txt"
) {
    private var interpreter: Interpreter? = null
    private val labels = mutableListOf<String>()

    var isModelLoaded: Boolean = false
        private set

    private var inputWidth: Int = 224
    private var inputHeight: Int = 224
    private var isInputQuantized: Boolean = false
    private var isOutputQuantized: Boolean = false

    init {
        loadModelAndLabels()
    }

    private fun loadModelAndLabels() {
        try {
            loadLabels()
            loadModel()
            isModelLoaded = true
        } catch (e: Exception) {
            isModelLoaded = false
        }
    }

    private fun loadLabels() {
        labels.clear()
        try {
            context.assets.open(labelFileName).use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    var line: String? = reader.readLine()
                    while (line != null) {
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty()) {
                            val cleanLabel = trimmed.replaceFirst(Regex("^\\d+\\s+"), "")
                            labels.add(cleanLabel)
                        }
                        line = reader.readLine()
                    }
                }
            }
        } catch (e: Exception) {
            if (labels.isEmpty()) {
                labels.addAll(listOf("Nicolla", "Raissa", "Mawar", "Eko"))
            }
        }
    }

    private fun loadModel() {
        val fileDescriptor = context.assets.openFd(modelFileName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        val modelByteBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)

        val options = Interpreter.Options().apply {
            setNumThreads(4)
        }

        val tflite = Interpreter(modelByteBuffer, options)
        interpreter = tflite

        val inputTensor = tflite.getInputTensor(0)
        val inputShape = inputTensor.shape()
        if (inputShape.size >= 4) {
            inputHeight = inputShape[1]
            inputWidth = inputShape[2]
        }
        isInputQuantized = inputTensor.dataType() == DataType.UINT8

        val outputTensor = tflite.getOutputTensor(0)
        isOutputQuantized = outputTensor.dataType() == DataType.UINT8
    }

    suspend fun classify(bitmap: Bitmap): ClassificationResult = withContext(Dispatchers.Default) {
        val tflite = interpreter
        if (tflite == null || !isModelLoaded) {
            return@withContext ClassificationResult(
                label = "Letakkan model.tflite di folder assets",
                confidence = 0f
            )
        }

        val resizedBitmap = Bitmap.createScaledBitmap(bitmap, inputWidth, inputHeight, true)
        val bytesPerChannel = if (isInputQuantized) 1 else 4
        val byteBuffer = ByteBuffer.allocateDirect(bytesPerChannel * inputWidth * inputHeight * 3).apply {
            order(ByteOrder.nativeOrder())
        }

        val intValues = IntArray(inputWidth * inputHeight)
        resizedBitmap.getPixels(intValues, 0, inputWidth, 0, 0, inputWidth, inputHeight)

        for (pixel in intValues) {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF

            if (isInputQuantized) {
                byteBuffer.put(r.toByte())
                byteBuffer.put(g.toByte())
                byteBuffer.put(b.toByte())
            } else {
                byteBuffer.putFloat((r - 127.5f) / 127.5f)
                byteBuffer.putFloat((g - 127.5f) / 127.5f)
                byteBuffer.putFloat((b - 127.5f) / 127.5f)
            }
        }

        val outputTensor = tflite.getOutputTensor(0)
        val numClasses = outputTensor.shape()[1]

        var maxIndex = 0
        var maxConfidence = -1f

        if (isOutputQuantized) {
            // Model Quantized (UINT8): output berupa ByteArray (0..255), dibagi 255f agar menjadi 0.0..1.0
            val outputBytes = Array(1) { ByteArray(numClasses) }
            tflite.run(byteBuffer, outputBytes)

            for (i in 0 until numClasses) {
                val score = (outputBytes[0][i].toInt() and 0xFF) / 255.0f
                if (score > maxConfidence) {
                    maxConfidence = score
                    maxIndex = i
                }
            }
        } else {
            // Model Floating Point (FLOAT32): output berupa FloatArray (0.0..1.0)
            val outputScores = Array(1) { FloatArray(numClasses) }
            tflite.run(byteBuffer, outputScores)

            for (i in 0 until numClasses) {
                val score = outputScores[0][i]
                if (score > maxConfidence) {
                    maxConfidence = score
                    maxIndex = i
                }
            }
        }

        val label = if (maxIndex in labels.indices) {
            labels[maxIndex]
        } else {
            "Kelas #$maxIndex"
        }

        ClassificationResult(label, maxConfidence)
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}