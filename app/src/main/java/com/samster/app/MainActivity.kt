package com.samster.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : AppCompatActivity() {

    private lateinit var player: ExoPlayer
    private var currentMediaUri: Uri? = null
    private val workspaceApps = mutableListOf<Pair<String, String>>()

    private val pickAudio = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@registerForActivityResult
        currentMediaUri = uri
        findViewById<TextView>(R.id.tvMusicTitle).text = uri.lastPathSegment ?: "Audio"
        playUri(uri)
    }

    private val pickVideo = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@registerForActivityResult
        currentMediaUri = uri
        playUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        player = ExoPlayer.Builder(this).build()
        findViewById<PlayerView>(R.id.playerViewVideo).player = player

        setupTabs()
        setupMediaControls()
        setupAppMode()
        setupZteSpace()
        setupOverlayButton()
    }

    private fun playUri(uri: Uri) {
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.playWhenReady = true
    }

    private fun setupTabs() {
        val panelMusic = findViewById<LinearLayout>(R.id.panelMusic)
        val panelVideo = findViewById<LinearLayout>(R.id.panelVideo)
        val panelAppMode = findViewById<LinearLayout>(R.id.panelAppMode)
        val panelZteSpace = findViewById<LinearLayout>(R.id.panelZteSpace)

        fun showPanel(target: View) {
            panelMusic.visibility = if (target == panelMusic) View.VISIBLE else View.GONE
            panelVideo.visibility = if (target == panelVideo) View.VISIBLE else View.GONE
            panelAppMode.visibility = if (target == panelAppMode) View.VISIBLE else View.GONE
            panelZteSpace.visibility = if (target == panelZteSpace) View.VISIBLE else View.GONE
        }

        findViewById<Button>(R.id.btnTabMusic).setOnClickListener { showPanel(panelMusic) }
        findViewById<Button>(R.id.btnTabVideo).setOnClickListener { showPanel(panelVideo) }
        findViewById<Button>(R.id.btnTabAppMode).setOnClickListener { showPanel(panelAppMode) }
        findViewById<Button>(R.id.btnTabZteSpace).setOnClickListener { showPanel(panelZteSpace) }
    }

    private fun setupMediaControls() {
        findViewById<Button>(R.id.btnPickAudio).setOnClickListener { pickAudio.launch("audio/*") }
        findViewById<Button>(R.id.btnToggleMusic).setOnClickListener {
            if (player.isPlaying) player.pause() else player.play()
        }
        findViewById<Button>(R.id.btnPickVideo).setOnClickListener { pickVideo.launch("video/*") }
        findViewById<Button>(R.id.btnBgVideoMode).setOnClickListener {
            startFloatingService()
            Toast.makeText(this, "Background audio mode imewashwa", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupAppMode() {
        val etPhone = findViewById<EditText>(R.id.etPhoneOrWa)
        val etMsg = findViewById<EditText>(R.id.etReplyText)

        findViewById<Button>(R.id.btnSendWhatsApp).setOnClickListener {
            val phone = etPhone.text.toString().trim()
            val text = Uri.encode(etMsg.text.toString().trim())
            if (phone.isEmpty()) {
                Toast.makeText(this, "Weka namba kwanza", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$phone?text=$text"))
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnSendSms).setOnClickListener {
            val phone = etPhone.text.toString().trim()
            val text = etMsg.text.toString().trim()
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
                putExtra("sms_body", text)
            }
            startActivity(intent)
        }
    }

    private fun setupZteSpace() {
        val statusTv = findViewById<TextView>(R.id.tvKeepAliveStatus)
        val container = findViewById<LinearLayout>(R.id.containerSpaceApps)

        fun refreshSpace() {
            statusTv.text = "Slots: ${workspaceApps.size} / 5 (No Auto-Clear)"
            container.removeAllViews()
            workspaceApps.forEach { (label, pkg) ->
                val btn = Button(this).apply {
                    text = "Fungua: $label"
                    setOnClickListener {
                        packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
                    }
                }
                container.addView(btn)
            }
        }

        findViewById<Button>(R.id.btnAddSpaceApp).setOnClickListener {
            if (workspaceApps.size >= 5) {
                Toast.makeText(this, "Umeshafika kikomo cha apps 5", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val launchables = packageManager.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
            )
            val labels = launchables.map { it.loadLabel(packageManager).toString() }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("Chagua App ya ZTE Space")
                .setItems(labels) { _, idx ->
                    val resolve = launchables[idx]
                    workspaceApps.add(labels[idx] to resolve.activityInfo.packageName)
                    refreshSpace()
                }
                .show()
        }
    }

    private fun setupOverlayButton() {
        findViewById<Button>(R.id.btnStartOverlay).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                Toast.makeText(this, "Ruhusu Display over other apps", Toast.LENGTH_LONG).show()
            } else {
                startFloatingService()
            }
        }
    }

    private fun startFloatingService() {
        val intent = Intent(this, FloatingTaskbarService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}
