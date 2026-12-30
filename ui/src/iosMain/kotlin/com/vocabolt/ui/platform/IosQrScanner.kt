package com.vocabolt.ui.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.useContents
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UIApplication
import platform.UIKit.UIButton
import platform.UIKit.UIButtonTypeSystem
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventTouchUpInside
import platform.UIKit.UIControlStateNormal
import platform.UIKit.UIModalPresentationFullScreen
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIView
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import platform.darwin.dispatch_get_main_queue

/**
 * iOS `AVCaptureSession` tabanlı canlı kamera QR okuyucu.
 * Simülatörde veya kamera izni reddedildiğinde nazikçe hata döner; metin/pano yapıştırma yedeği her zaman çalışır.
 */
@OptIn(ExperimentalForeignApi::class)
class IosQrScanner {
    private var activeController: QrScannerViewController? = null

    fun scan(onResult: (String) -> Unit, onError: (String) -> Unit) {
        NSOperationQueue.mainQueue.addOperationWithBlock {
            val device = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo)
            if (device == null) {
                onError("Bu cihazda kamera bulunamadı. QR metnini yapıştırabilirsin.")
                return@addOperationWithBlock
            }
            when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
                AVAuthorizationStatusAuthorized -> presentScanner(device, onResult, onError)
                AVAuthorizationStatusNotDetermined -> {
                    AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                        NSOperationQueue.mainQueue.addOperationWithBlock {
                            if (granted) {
                                presentScanner(device, onResult, onError)
                            } else {
                                onError("Kamera izni verilmedi. Ayarlar'dan açabilir veya QR metnini yapıştırabilirsin.")
                            }
                        }
                    }
                }
                else -> onError("Kamera izni kapalı. Ayarlar'dan açabilir veya QR metnini yapıştırabilirsin.")
            }
        }
    }

    private fun presentScanner(
        device: AVCaptureDevice,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val presenter = topViewController() ?: run {
            onError("Kamera ekranı açılamadı.")
            return
        }
        val vc = QrScannerViewController(
            device = device,
            onCode = { code ->
                activeController = null
                onResult(code)
            },
            onCancel = {
                activeController = null
            },
            onFailure = { msg ->
                activeController = null
                onError(msg)
            }
        )
        vc.modalPresentationStyle = UIModalPresentationFullScreen
        activeController = vc
        presenter.presentViewController(vc, animated = true, completion = null)
    }

    private fun topViewController(): UIViewController? {
        val app = UIApplication.sharedApplication
        val scenes = app.connectedScenes.filterIsInstance<UIWindowScene>()
        val active = scenes.firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: scenes.firstOrNull()
        val win = active?.windows?.filterIsInstance<UIWindow>()?.firstOrNull { it.isKeyWindow() }
            ?: active?.windows?.filterIsInstance<UIWindow>()?.firstOrNull()
            ?: app.keyWindow
        var current = win?.rootViewController ?: return null
        while (current.presentedViewController != null) {
            current = current.presentedViewController!!
        }
        return current
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class QrScannerViewController(
    private val device: AVCaptureDevice,
    private val onCode: (String) -> Unit,
    private val onCancel: () -> Unit,
    private val onFailure: (String) -> Unit
) : UIViewController(nibName = null, bundle = null) {
    private val session = AVCaptureSession()
    private val sessionQueue = NSOperationQueue()
    private var previewLayer: AVCaptureVideoPreviewLayer? = null
    private var frameGuide: UIView? = null
    private var closeButton: UIButton? = null
    private var metadataDelegate: NSObject? = null
    private var delivered = false

    override fun viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor.blackColor

        val input = AVCaptureDeviceInput.deviceInputWithDevice(device, error = null)
        if (input == null || !session.canAddInput(input)) {
            dismissViewControllerAnimated(true) { onFailure("Kamera başlatılamadı.") }
            return
        }
        session.addInput(input)

        val output = AVCaptureMetadataOutput()
        if (!session.canAddOutput(output)) {
            dismissViewControllerAnimated(true) { onFailure("QR okuyucu başlatılamadı.") }
            return
        }
        session.addOutput(output)

        val delegate = object : NSObject(), AVCaptureMetadataOutputObjectsDelegateProtocol {
            override fun captureOutput(
                output: AVCaptureOutput,
                didOutputMetadataObjects: List<*>,
                fromConnection: AVCaptureConnection
            ) {
                if (delivered) return
                val qrObj = didOutputMetadataObjects
                    .filterIsInstance<AVMetadataMachineReadableCodeObject>()
                    .firstOrNull { !it.stringValue.isNullOrBlank() }
                    ?: return
                val code = qrObj.stringValue?.trim().orEmpty()
                if (code.isEmpty()) return
                delivered = true
                stopSession()
                dismissViewControllerAnimated(true) {
                    onCode(code)
                }
            }
        }
        metadataDelegate = delegate
        output.setMetadataObjectsDelegate(delegate, queue = dispatch_get_main_queue())
        output.metadataObjectTypes = listOf(AVMetadataObjectTypeQRCode)

        val preview = AVCaptureVideoPreviewLayer.layerWithSession(session)
        preview.videoGravity = AVLayerVideoGravityResizeAspectFill
        preview.frame = view.bounds
        view.layer.addSublayer(preview)
        previewLayer = preview

        val guide = UIView().apply {
            backgroundColor = UIColor.clearColor
            this.layer.borderColor = UIColor(red = 1.0, green = 0.77, blue = 0.19, alpha = 0.9).CGColor
            this.layer.borderWidth = 3.0
            this.layer.cornerRadius = 16.0
        }
        view.addSubview(guide)
        frameGuide = guide

        val btn = UIButton.buttonWithType(UIButtonTypeSystem).apply {
            setTitle("Kapat", forState = UIControlStateNormal)
            setTitleColor(UIColor.whiteColor, forState = UIControlStateNormal)
            backgroundColor = UIColor(red = 0.08, green = 0.08, blue = 0.08, alpha = 0.75)
            this.layer.cornerRadius = 12.0
            addTarget(
                this@QrScannerViewController,
                action = NSSelectorFromString("closeTapped"),
                forControlEvents = UIControlEventTouchUpInside
            )
        }
        view.addSubview(btn)
        closeButton = btn

        sessionQueue.addOperationWithBlock {
            if (!session.isRunning()) {
                session.startRunning()
            }
        }
    }

    @ObjCAction
    fun closeTapped() {
        if (delivered) return
        delivered = true
        stopSession()
        dismissViewControllerAnimated(true) {
            onCancel()
        }
    }

    override fun viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        val w = view.bounds.useContents { size.width }
        val h = view.bounds.useContents { size.height }
        previewLayer?.frame = view.bounds
        val boxSize = minOf(w, h) * 0.68
        frameGuide?.setFrame(CGRectMake((w - boxSize) / 2.0, (h - boxSize) / 2.0, boxSize, boxSize))
        closeButton?.setFrame(CGRectMake(w - 104.0, 56.0, 84.0, 42.0))
    }

    override fun viewWillDisappear(animated: Boolean) {
        super.viewWillDisappear(animated)
        stopSession()
    }

    private fun stopSession() {
        if (session.isRunning()) {
            sessionQueue.addOperationWithBlock {
                if (session.isRunning()) session.stopRunning()
            }
        }
    }
}
