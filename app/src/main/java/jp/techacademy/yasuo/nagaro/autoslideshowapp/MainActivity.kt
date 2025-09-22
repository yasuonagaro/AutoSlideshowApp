package jp.techacademy.yasuo.nagaro.autoslideshowapp

import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.support.v7.app.AppCompatActivity
import android.os.Bundle
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.view.View
import jp.techacademy.yasuo.nagaro.autoslideshowapp.databinding.ActivityMainBinding
import java.util.*
import android.os.Handler
import android.os.Looper
import android.widget.Button

class MainActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityMainBinding

    private val PERMISSIONS_REQUEST_CODE = 100
    private val buttonIds = listOf(R.id.reverseButton, R.id.autoPlayButton, R.id.forwardButton) // ボタンIDのリスト
    private var imageUris = mutableListOf<Uri>() // URIのリスト
    private var currentImageIndex = 0 // 現在表示しているURLのインデックス
    private var autoplay = false // 自動再生のオンオフフラグ。デフォルトはオフ
    private var timer: Timer? = null
    private var handler = Handler(Looper.getMainLooper())

    // APIレベルによって許可が必要なパーミッションを切り替える
    private val readImagesPermission =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) android.Manifest.permission.READ_MEDIA_IMAGES
        else android.Manifest.permission.READ_EXTERNAL_STORAGE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)

        // ボタンIDリストからボタンIDを取得してイベントリスナーを設定する
        for (buttonId in buttonIds) {
            binding.root.findViewById<Button>(buttonId).setOnClickListener(this)
        }

        val view = binding.root
        setContentView(view)

        // パーミッションの許可状態を確認する
        if (checkSelfPermission(readImagesPermission) == PackageManager.PERMISSION_GRANTED) {
            // 許可されている場合
            getContentsInfo() //URIを取得
            showImage(currentImageIndex) // 1枚目の画像を表示（メソッド側の制御でURIがある場合のみ表示）
        } else {
            // 許可されていない場合：許可ダイアログを表示する
            requestPermissions(
                arrayOf(readImagesPermission),
                PERMISSIONS_REQUEST_CODE
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            PERMISSIONS_REQUEST_CODE ->
                if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    getContentsInfo()
                }
        }
    }

    private fun getContentsInfo() {
        // 画像の情報を取得する
        val resolver = contentResolver
        val cursor = resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, // データの種類
            null, // 項目（null = 全項目）
            null, // フィルタ条件（null = フィルタなし）
            null, // フィルタ用パラメータ
            null // ソート (nullソートなし）
        )

        if (cursor!!.moveToFirst()) {
            do {
                // indexからIDを取得し、そのIDから画像のURIを取得する
                val fieldIndex = cursor.getColumnIndex(MediaStore.Images.Media._ID)
                val id = cursor.getLong(fieldIndex)
                val imageUri =
                    ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

                imageUris.add(imageUri) // リストにURIを追加

                Log.d("ANDROID", "URI : $imageUri")
            } while (cursor.moveToNext())
        }
        cursor.close()
    }

    private fun showImage(index:Int) {
        // 画像ファイルがあれば画像を表示
        if (imageUris.isNotEmpty()) {
            binding.imageView.setImageURI(imageUris[index])
        }
        // ない場合何もしない
    }

    override fun onClick(v: View) {

        // 戻るボタンを押した場合
        if (v.id == R.id.reverseButton) {
            Log.d("UI_PARTS", "戻るボタンをタップしました")
            currentImageIndex --
            if (currentImageIndex <= 0) {
                currentImageIndex = imageUris.size - 1
            }
            showImage(currentImageIndex)
        }
        // 自動再生ボタンを押した場合
        else if (v.id == R.id.autoPlayButton) {
            Log.d("UI_PARTS", "自動再生ボタンをタップしました")
            // 自動再生がオフになっていた場合
            if (!autoplay) {
                Log.d("UI_PARTS", "自動再生をオンにしました")
                autoplay = true // 自動再生をオン
                binding.autoPlayButton.text = "停止"

                timer = Timer()
                // 画像送り用タイマーのオン
                timer!!.schedule(object : TimerTask() {
                    override fun run() {
                        handler.post {
                            currentImageIndex ++
                            if (currentImageIndex >= imageUris.size) {
                                currentImageIndex = 0
                            }
                            showImage(currentImageIndex)
                        }
                    }
                }, 2000, 2000) // 2秒後に開始、2秒間隔
            }
            // 自動再生がオンになっていた場合
            else {
                Log.d("UI_PARTS", "自動再生をオフにしました")
                autoplay = false // 自動再生をオフ
                binding.autoPlayButton.text = "再生"
                timer!!.cancel() // タイマーをキャンセル
            }

            // 自動再生をオンにしたら戻る・進むボタンを押せないようにする。オフの場合は押せるようにする
            // ボタンIDリストからボタンIDを取得
            for (buttonId in buttonIds) {
                if (buttonId != R.id.autoPlayButton) {
                    val button = binding.root.findViewById<Button>(buttonId)
                    button?.isEnabled = !autoplay
                }
            }
        }
        // 進むボタンを押した場合
        else if (v.id == R.id.forwardButton) {
            Log.d("UI_PARTS", "進むボタンをタップしました")
            currentImageIndex ++
            if (currentImageIndex >= imageUris.size) {
                currentImageIndex = 0
            }
            showImage(currentImageIndex)
        }
    }
}