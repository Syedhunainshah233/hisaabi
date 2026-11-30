package com.syedhunain.hisaabi.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syedhunain.hisaabi.data.Prefs
import com.syedhunain.hisaabi.util.Ads

/** Email address businesses write to when they want to advertise in Hisaabi. */
const val AD_SALES_EMAIL = "syedhunainshah120@gmail.com"

/**
 * "TO-LET" box: a banner-sized, highlighted space that says it is available for ads.
 * Tapping it opens an email to [AD_SALES_EMAIL]. Hidden while the user has a no-ads day.
 */
@Composable
fun AdSpaceBox(prefs: Prefs, modifier: Modifier = Modifier, backdrop: Color = MaterialTheme.colorScheme.background) {
    if (Ads.adFree(prefs)) return
    val s = LocalStr.current
    val ctx = LocalContext.current
    val shape = RoundedCornerShape(12.dp)
    // Solid backdrop: the box also sits in bottom bars, where the list scrolls underneath.
    Box(
        modifier
            .fillMaxWidth()
            .background(backdrop)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(Brand.GoldLight.copy(alpha = 0.16f))
            .drawBehind {
                drawRoundRect(
                    color = Brand.Gold,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx())),
                    ),
                )
            }
            .bounceClick {
                val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$AD_SALES_EMAIL"))
                    .putExtra(Intent.EXTRA_SUBJECT, s.adSpaceSubject)
                    .putExtra(Intent.EXTRA_TEXT, s.adSpaceBody)
                Ads.suppressNextReturn()
                runCatching { ctx.startActivity(mail) }.onFailure { toast(ctx, AD_SALES_EMAIL) }
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Brand.Emerald)
                .padding(horizontal = 6.dp, vertical = 3.dp),
        ) {
            Text("TO-LET", color = Brand.GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                s.adSpaceTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                s.adSpaceSub, fontSize = 11.sp, color = LocalExt.current.muted,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Filled.Email, contentDescription = null, tint = Brand.Gold, modifier = Modifier.size(22.dp))
    }
    }
}
