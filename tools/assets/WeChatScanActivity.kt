package __PACKAGE__

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.widget.Toast
import com.king.camera.scan.AnalyzeResult
import com.king.wechat.qrcode.DecodeResult
import com.king.wechat.qrcode.WeChatQRCodeDetector
import com.king.wechat.qrcode.scanning.WeChatCameraScanActivity
import org.opencv.OpenCV

/**
 * 微信离线扫码引擎（WeChatQRCode + OpenCV）的承载页。
 *
 * 由 uni-app x 扫码页（platform/wechat-scan.uts）用 startActivityForResult 拉起：
 *   RESULT_OK + extra "scan_result"      识别到的文本
 *   RESULT_CANCELED + extra "scan_error" 引擎初始化失败，调用方回退原扫码
 *   其它 RESULT_CANCELED                 用户按返回取消
 *
 * 权限申请、CameraX 预览、连续帧分析都由 WeChatCameraScanActivity 负责，
 * 这里只做一次性初始化、失败兜底与结果回传。
 */
class WeChatScanActivity : WeChatCameraScanActivity() {

    override fun initUI() {
        try {
            ensureEngine(applicationContext)
        } catch (t: Throwable) {
            // 例如 OpenCV so 加载失败、模型拷贝失败：把原因带回 UTS，切回原 camera 扫码。
            val data = Intent()
            data.putExtra(EXTRA_ERROR, t.message ?: t.javaClass.name)
            setResult(RESULT_CANCELED, data)
            finish()
            return
        }
        super.initUI()
    }

    override fun onScanResultCallback(result: AnalyzeResult<DecodeResult>) {
        val texts = result.result.texts
        if (texts.isEmpty()) {
            cameraScan.setAnalyzeImage(true)
            return
        }
        cameraScan.setAnalyzeImage(false)
        val data = Intent()
        data.putExtra(EXTRA_RESULT, texts[0])
        setResult(RESULT_OK, data)
        finish()
    }

    companion object {
        const val EXTRA_RESULT = "scan_result"
        const val EXTRA_ERROR = "scan_error"

        @Volatile
        private var engineReady = false

        @Synchronized
        private fun ensureEngine(context: Context) {
            if (engineReady) return
            Toast.makeText(context, "正在加载离线扫码引擎…", Toast.LENGTH_SHORT).show()
            if (!OpenCV.initOpenCV()) {
                throw IllegalStateException("OpenCV 初始化失败")
            }
            // 首次会把 assets/models 下的 4 个模型文件拷到应用外部文件目录再加载。
            WeChatQRCodeDetector.init(context)
            // init 内部 catch 了异常只打日志；这里用一次空白小图确认 lateinit 引擎真初始化成功，
            // 否则留到相机分析线程才抛会造成「一直扫不出、只能返回」。
            val probe = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
            probe.eraseColor(Color.WHITE)
            try {
                WeChatQRCodeDetector.detectAndDecode(probe)
            } finally {
                probe.recycle()
            }
            engineReady = true
        }
    }
}
