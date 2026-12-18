package com.burixer85.minevera.scan.presentation.camera

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.burixer85.minevera.scan.presentation.ScanStep
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Reads each camera frame with ML Kit: barcodes while looking for a product, text while looking
 * for its date. Frames that arrive while one is still being read are dropped.
 */
class ScanAnalyzer(
    private val stepProvider: () -> ScanStep,
    private val onBarcodes: (List<String>) -> Unit,
    private val onTextLines: (List<String>) -> Unit,
) : ImageAnalysis.Analyzer {

    private val barcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            // No UPC-E: it is not used on Spanish groceries and it is what the decoder invents from a long
            // barcode seen at an angle. The GS1 codes (square DataMatrix, long GS1-128, QR with a GS1 link) can carry
            // the expiry date; whatever else they read that is not a product is dropped by ProductCode.
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_DATA_MATRIX, Barcode.FORMAT_CODE_128, Barcode.FORMAT_QR_CODE,
            )
            .build(),
    )
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val busy = AtomicBoolean(false)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(proxy: ImageProxy) {
        val mediaImage = proxy.image
        if (mediaImage == null || !busy.compareAndSet(false, true)) {
            proxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
        val task = when (stepProvider()) {
            ScanStep.PRODUCT -> barcodeScanner.process(image).addOnSuccessListener { barcodes ->
                barcodes.mapNotNull { it.rawValue }.takeIf { it.isNotEmpty() }?.let(onBarcodes)
            }
            ScanStep.DATE -> textRecognizer.process(image).addOnSuccessListener { text ->
                onTextLines(text.textBlocks.flatMap { it.lines }.map { it.text })
            }
        }
        task.addOnCompleteListener {
            busy.set(false)
            proxy.close()
        }
    }

    fun close() {
        barcodeScanner.close()
        textRecognizer.close()
    }
}
