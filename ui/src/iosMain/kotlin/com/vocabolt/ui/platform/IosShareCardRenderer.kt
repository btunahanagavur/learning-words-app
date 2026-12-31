package com.vocabolt.ui.platform

import com.snapword.app.domain.ShareCardContent
import com.snapword.app.platform.nowMillis
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.NSFontAttributeName
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.NSLineBreakByWordWrapping
import platform.UIKit.NSMutableParagraphStyle
import platform.UIKit.NSParagraphStyleAttributeName
import platform.UIKit.NSTextAlignmentCenter
import platform.UIKit.NSTextAlignmentLeft
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIBezierPath
import platform.UIKit.UIColor
import platform.UIKit.UIFont
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImagePNGRepresentation
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.drawInRect
import platform.UIKit.popoverPresentationController
import platform.posix.memcpy

/**
 * Cihazda 1080×1350 PNG paylaşım kartı oluşturur (CoreGraphics / UIKit).
 * Varsayılan olarak kelime listesi içermez.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
object IosShareCardRenderer {
    const val WIDTH = 1080.0
    const val HEIGHT = 1350.0

    fun renderPngBytes(content: ShareCardContent): ByteArray {
        UIGraphicsBeginImageContextWithOptions(CGSizeMake(WIDTH, HEIGHT), true, 1.0)
        try {
            // Charcoal background (#141414)
            colorOf(0x14, 0x14, 0x14).setFill()
            UIBezierPath.bezierPathWithRect(CGRectMake(0.0, 0.0, WIDTH, HEIGHT)).fill()

            // Inner panel (#1D1D1D) with #333333 border
            val panel = UIBezierPath.bezierPathWithRoundedRect(
                CGRectMake(64.0, 64.0, WIDTH - 128.0, HEIGHT - 128.0),
                cornerRadius = 40.0
            )
            colorOf(0x1D, 0x1D, 0x1D).setFill()
            panel.fill()
            colorOf(0x33, 0x33, 0x33).setStroke()
            panel.lineWidth = 3.0
            panel.stroke()

            val accent = colorOf(0xFF, 0xC5, 0x31)

            // Top lightning mark
            accent.setFill()
            val bolt = UIBezierPath.bezierPath().apply {
                moveToPoint(CGPointMake(156.0, 130.0))
                addLineToPoint(CGPointMake(120.0, 180.0))
                addLineToPoint(CGPointMake(148.0, 180.0))
                addLineToPoint(CGPointMake(140.0, 224.0))
                addLineToPoint(CGPointMake(182.0, 166.0))
                addLineToPoint(CGPointMake(152.0, 166.0))
                closePath()
            }
            bolt.fill()

            drawText(
                text = content.footer,
                rect = CGRectMake(200.0, 150.0, 600.0, 60.0),
                font = UIFont.boldSystemFontOfSize(42.0),
                color = colorOf(0xF5, 0xF5, 0xF3),
                centered = false
            )

            // Geometric badge emblem
            val cx = WIDTH / 2.0
            val cy = 440.0
            val circle = UIBezierPath.bezierPathWithOvalInRect(
                CGRectMake(cx - 128.0, cy - 128.0, 256.0, 256.0)
            )
            colorOf(0x29, 0x29, 0x29).setFill()
            circle.fill()
            accent.setStroke()
            circle.lineWidth = 10.0
            circle.stroke()

            accent.setFill()
            val star = UIBezierPath.bezierPath().apply {
                moveToPoint(CGPointMake(cx, cy - 64.0))
                addLineToPoint(CGPointMake(cx + 50.0, cy - 16.0))
                addLineToPoint(CGPointMake(cx + 34.0, cy + 54.0))
                addLineToPoint(CGPointMake(cx - 34.0, cy + 54.0))
                addLineToPoint(CGPointMake(cx - 50.0, cy - 16.0))
                closePath()
            }
            star.fill()

            drawText(
                text = content.headline.uppercase(),
                rect = CGRectMake(100.0, 625.0, WIDTH - 200.0, 72.0),
                font = UIFont.boldSystemFontOfSize(44.0),
                color = colorOf(0xA3, 0xA3, 0xA0),
                centered = true
            )

            drawText(
                text = content.metric,
                rect = CGRectMake(90.0, 705.0, WIDTH - 180.0, 170.0),
                font = UIFont.boldSystemFontOfSize(126.0),
                color = colorOf(0xF5, 0xF5, 0xF3),
                centered = true
            )

            drawText(
                text = content.subtitle,
                rect = CGRectMake(100.0, 895.0, WIDTH - 200.0, 130.0),
                font = UIFont.systemFontOfSize(38.0),
                color = accent,
                centered = true
            )

            if (content.optionalWords.isNotEmpty()) {
                drawText(
                    text = content.optionalWords.joinToString(" · "),
                    rect = CGRectMake(110.0, 1055.0, WIDTH - 220.0, 110.0),
                    font = UIFont.systemFontOfSize(34.0),
                    color = colorOf(0xD5, 0xD5, 0xD0),
                    centered = true
                )
            }

            drawText(
                text = "Boltfolio · Offline-first vocabulary",
                rect = CGRectMake(100.0, HEIGHT - 150.0, WIDTH - 200.0, 50.0),
                font = UIFont.systemFontOfSize(28.0),
                color = colorOf(0x75, 0x75, 0x70),
                centered = true
            )

            val image = UIGraphicsGetImageFromCurrentImageContext() ?: return ByteArray(0)
            val data = UIImagePNGRepresentation(image) ?: return ByteArray(0)
            if (data.length == 0uL) return ByteArray(0)
            val out = ByteArray(data.length.toInt())
            out.usePinned { pinned ->
                memcpy(pinned.addressOf(0), data.bytes, data.length)
            }
            return out
        } finally {
            UIGraphicsEndImageContext()
        }
    }

    fun shareCard(content: ShareCardContent, onError: (String) -> Unit) {
        val pngBytes = runCatching { renderPngBytes(content) }.getOrNull()
        if (pngBytes == null || pngBytes.isEmpty()) {
            onError("Paylaşım kartı oluşturulamadı.")
            return
        }
        val path = "${NSTemporaryDirectory().removeSuffix("/")}/vocabolt-share-${nowMillis()}.png"
        val nsData = pngBytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = pngBytes.size.toULong())
        }
        if (!nsData.writeToFile(path, atomically = true)) {
            onError("Paylaşım görseli kaydedilemedi.")
            return
        }
        val vc = topViewController() ?: run {
            onError("Paylaşım penceresi açılamadı.")
            return
        }
        val url = NSURL.fileURLWithPath(path)
        val activity = UIActivityViewController(activityItems = listOf(url), applicationActivities = null)
        activity.popoverPresentationController?.apply {
            sourceView = vc.view
            val w = vc.view.bounds.useContents { size.width }
            val h = vc.view.bounds.useContents { size.height }
            sourceRect = CGRectMake(w / 2.0, h / 2.0, 1.0, 1.0)
            permittedArrowDirections = 0uL
        }
        vc.presentViewController(activity, animated = true, completion = null)
    }

    private fun drawText(
        text: String,
        rect: kotlinx.cinterop.CValue<platform.CoreGraphics.CGRect>,
        font: UIFont,
        color: UIColor,
        centered: Boolean
    ) {
        val style = NSMutableParagraphStyle().apply {
            setAlignment(if (centered) NSTextAlignmentCenter else NSTextAlignmentLeft)
            setLineBreakMode(NSLineBreakByWordWrapping)
        }
        val attrs: Map<Any?, Any?> = mapOf(
            NSFontAttributeName to font,
            NSForegroundColorAttributeName to color,
            NSParagraphStyleAttributeName to style
        )
        NSString.create(string = text).drawInRect(rect, withAttributes = attrs)
    }

    private fun colorOf(r: Int, g: Int, b: Int): UIColor =
        UIColor(red = r / 255.0, green = g / 255.0, blue = b / 255.0, alpha = 1.0)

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
