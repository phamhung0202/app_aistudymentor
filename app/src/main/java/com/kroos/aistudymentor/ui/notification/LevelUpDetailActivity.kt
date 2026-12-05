package com.kroos.aistudymentor.ui.notification

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.kroos.aistudymentor.databinding.ActivityLevelUpDetailBinding
import com.kroos.aistudymentor.model.GamificationCalculator
import com.kroos.aistudymentor.util.StatusBarUtils
import org.json.JSONObject

class LevelUpDetailActivity : AppCompatActivity() {

    private lateinit var b: ActivityLevelUpDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StatusBarUtils.setupStatusBar(this, isLightBackground = true)
        b = ActivityLevelUpDetailBinding.inflate(layoutInflater)
        setContentView(b.root)

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(b.rootLevelUpDetail) { _, insets ->
            val statusBarInset = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            val navBarInset = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            val density = resources.displayMetrics.density
            b.rootLevelUpDetail.setPadding(
                b.rootLevelUpDetail.paddingLeft,
                statusBarInset.top + (20 * density).toInt(),
                b.rootLevelUpDetail.paddingRight,
                navBarInset.bottom + (20 * density).toInt()
            )
            insets
        }

        title = "Level-Up Rewards"

        val jsonStr = intent.getStringExtra("extra_data_json").orEmpty()
        b.btnClose.setOnClickListener { finish() }

        loadDetail(jsonStr)
    }

    private fun loadDetail(jsonStr: String) {
        if (jsonStr.isNotBlank()) {
            try {
                val json = JSONObject(jsonStr)
                val level = json.optInt("level", 1)
                val rankTitle = json.optString("rankTitle", GamificationCalculator.LEVEL_TITLES[level - 1])
                val totalXp = json.optLong("totalXp", GamificationCalculator.LEVEL_THRESHOLDS[level - 1])

                b.avatarPreview.setLevel(level)
                b.txtRankTitle.text = "Level $level - $rankTitle"
                b.txtTotalXp.text = "$totalXp XP Earned"
                b.txtFrameRewardName.text = "$rankTitle Avatar Frame"
                return
            } catch (e: Exception) {
                // Fallback below
            }
        }

        b.avatarPreview.setLevel(1)
        b.txtRankTitle.text = "Level 1 - Beginner"
        b.txtTotalXp.text = "0 XP Earned"
        b.txtFrameRewardName.text = "Beginner Avatar Frame"
    }
}
