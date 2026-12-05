package com.archive2027.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.archive2027.ArchiveViewModel
import com.archive2027.R
import com.archive2027.data.BridgeWork
import com.archive2027.data.uuid
import com.archive2027.domain.*
import com.archive2027.nexus.Acknowledgement
import com.archive2027.nexus.Delivery
import com.archive2027.nexus.GrantReason
import java.time.LocalDate

@Composable
internal fun RewardsScreen(data: Archive, model: ArchiveViewModel, date: LocalDate) {
    var tab by rememberSaveable { mutableStateOf("Shop") }
    var edit by rememberSaveable { mutableStateOf<String?>(null) }
    var confirm by rememberSaveable { mutableStateOf<String?>(null) }
    var revealed by rememberSaveable { mutableStateOf<String?>(null) }
    val busy by model.saving.collectAsStateWithLifecycle()
    val vibrate = rememberMotionSignal()
    val credit = data.preferences.creditName

    Page(tint = Color(0xFFF4E6EB)) {
        Heading("Rewards")
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 171.dp).clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(listOf(Paper, Apricot, Rose)))) {
            val pictureWidth = maxWidth * .50f
            Image(painterResource(R.drawable.rewards_counter), null, Modifier.align(Alignment.CenterEnd)
                .width(pictureWidth).height(172.dp).clip(RoundedCornerShape(topStart = 84.dp, bottomStart = 84.dp)),
                contentScale = ContentScale.Crop, alignment = Alignment.Center)
            Column(Modifier.align(Alignment.CenterStart).padding(18.dp)
                .width((maxWidth - pictureWidth - 20.dp).coerceAtLeast(110.dp)),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Label("Available balance", AccentDark)
                Text(data.balance.toString(), color = Ink, style = FigureStyle.copy(fontSize = 59.sp, lineHeight = 64.sp))
                Body(credit, color = Ink)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("Shop", "Vouchers", "Relis", "History").forEach { kind -> ToggleChip(kind, tab == kind, { tab = kind }) }
        }
        when (tab) {
            "Shop" -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Section("Personal shop", Modifier.weight(1f))
                    Action("+ New reward", { edit = "new" }, background = Rose)
                }
                val active = data.rewards.filterNot(ShopItem::archived)
                if (active.isEmpty()) {
                    Body("Set a credit price for a treat you want to earn.")
                    Action("Add a coffee break", { edit = "coffee" }, background = Lift, foreground = Ink)
                } else active.forEach { reward ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(White)
                        .border(1.dp, Rule, RoundedCornerShape(23.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(reward.title, Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.titleMedium)
                            Label("${reward.price} $credit", AccentDark)
                        }
                        if (reward.detail.isNotBlank()) Body(reward.detail, color = PaperSlate)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Action("Redeem", { confirm = reward.id }, enabled = !busy && data.balance >= reward.price)
                            Action("Edit", { edit = reward.id }, background = Mint, foreground = Ink)
                        }
                    }
                }
            }
            "Vouchers" -> {
                Section("Your vouchers")
                if (data.vouchers.isEmpty()) Body("Redeem a reward to create your first voucher.")
                data.vouchers.forEach { voucher ->
                    VoucherTicket(voucher, credit, animate = false) {
                        model.perform { model.store.consume(voucher.id, date); vibrate() }
                    }
                }
            }
            "Relis" -> {
                val preferences = data.preferences
                val price = preferences.packPrice
                RelisPanel(price, credit, data.balance, busy) { confirm = "pack" }
                if (data.transfers.isEmpty()) {
                    val criteria = listOfNotNull(
                        "${preferences.dailyPercent}% of a day’s checkpoints".takeIf { preferences.dailyPercent > 0 },
                        "${preferences.weeklyDays} complete days in a week".takeIf { preferences.weeklyDays > 0 },
                        "an achieved goal".takeIf { preferences.milestoneGrants }
                    )
                    if (criteria.isNotEmpty()) Body("Ways to earn a sealed pack: ${criteria.joinToString(" · ")}.")
                } else {
                    Action("Retry local delivery", { BridgeWork.enqueue(model.getApplication()) }, background = Lift, foreground = Ink)
                    data.transfers.forEach { transfer ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Raised).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(transfer.grant.reason.label(), color = Ink, style = MaterialTheme.typography.titleMedium)
                            Label(if (transfer.confirmed) "Delivered" else if (transfer.simulated) "Pending · simulated receipt" else "Pending",
                                if (transfer.confirmed) Glacier else Iris)
                            if (transfer.status.isNotBlank()) Body(transfer.status)
                            if (!transfer.confirmed) Action("Simulate receipt", {
                                model.perform {
                                    val result = model.store.simulate(transfer.grant) as Delivery.Acknowledged
                                    model.show(if (result.status == Acknowledgement.STORED) "Simulation received the pack."
                                        else "Simulation already has this pack.")
                                }
                            }, enabled = !busy, background = Lift, foreground = Ink)
                        }
                    }
                }
            }
            else -> {
                Section("Credit history")
                if (data.credits.isEmpty()) Body("Completed checkpoints and redeemed rewards will show up here.")
                data.credits.forEach { event ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(event.label, color = Ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Label(event.date.full())
                        }
                        Label(if (event.amount > 0) "+${event.amount}" else event.amount.toString(),
                            if (event.amount > 0) Glacier else Danger)
                    }
                    Hairline()
                }
            }
        }
    }

    edit?.let { id ->
        RewardEditor(data.rewards.firstOrNull { it.id == id }, id == "coffee", model) { edit = null }
    }
    confirm?.let { id ->
        val item = data.rewards.firstOrNull { it.id == id }
        val pack = id == "pack"
        val requestId = rememberSaveable(id) { uuid() }
        val price = item?.price ?: data.preferences.packPrice
        FormDialog(if (pack) "Sealed collectible" else "Redeem ${item?.title.orEmpty()}", { confirm = null }) {
            Body("This uses $price $credit. Your balance will be ${data.balance - price}.")
            Action(if (pack) "Buy pack" else "Create voucher", {
                model.perform {
                    if (pack) model.store.buyPack(date, requestId) else model.store.redeem(id, date, requestId)
                    confirm = null
                    revealed = if (pack) "pack" else requestId
                    vibrate()
                }
            }, Modifier.fillMaxWidth(), enabled = !busy && price > 0 && data.balance >= price)
        }
    }
    revealed?.let { id ->
        if (id == "pack") {
            FormDialog("Pack sealed", { revealed = null }) {
                Reveal {
                    Image(painterResource(R.drawable.relis_glacier), null, Modifier.fillMaxWidth().height(230.dp)
                        .clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                }
                Body("Your collectible is queued for Relis.")
                Action("View transfers", { tab = "Relis"; revealed = null })
            }
        } else data.vouchers.firstOrNull { it.id == id }?.let { voucher ->
            FormDialog("Voucher issued", { revealed = null }) {
                VoucherTicket(voucher, credit, animate = true, use = null)
                Action("View vouchers", { tab = "Vouchers"; revealed = null })
            }
        }
    }
}

@Composable
private fun RelisPanel(price: Int, credit: String, balance: Int, busy: Boolean, buy: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Raised),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(painterResource(R.drawable.relis_glacier), null, Modifier.fillMaxWidth().height(165.dp), contentScale = ContentScale.Crop)
        Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Section("Sealed collectibles")
            Body("Earn a pack here and open it in Relis after local delivery.")
            if (price > 0) Action("Buy sealed pack · $price $credit", buy, enabled = !busy && balance >= price, background = Lavender)
        }
    }
}

@Composable
private fun RewardEditor(item: ShopItem?, coffee: Boolean, model: ArchiveViewModel, close: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(item?.title ?: if (coffee) "Coffee break" else "") }
    var detail by rememberSaveable { mutableStateOf(item?.detail.orEmpty()) }
    var price by rememberSaveable { mutableStateOf(item?.price?.toString() ?: if (coffee) "12" else "") }
    val busy by model.saving.collectAsStateWithLifecycle()
    val amount = price.toIntOrNull()
    FormDialog(if (item == null) "New reward" else "Edit reward", close) {
        Field(title, { title = it }, "Reward name", max = 80)
        Field(detail, { detail = it }, "Details", lines = 2, max = 240)
        Field(price, { price = it.filter(Char::isDigit) }, "Credit price", max = 7, keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
        Action("Save reward", {
            model.perform { model.store.saveReward(ShopItem(item?.id ?: uuid(), title, detail, requireNotNull(amount))); close() }
        }, Modifier.fillMaxWidth(), enabled = !busy && title.isNotBlank() && amount != null && amount in 1..1_000_000)
        if (item != null) Action("Archive reward", {
            model.perform { model.store.saveReward(item.copy(archived = true)); close() }
        }, enabled = !busy, background = Lift, foreground = Danger)
    }
}

@Composable
private fun VoucherTicket(voucher: Voucher, credit: String, animate: Boolean, use: (() -> Unit)?) {
    val content: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().clip(VoucherPaper)
            .background(Brush.linearGradient(listOf(Paper, Rose, Lavender))).padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Label(if (voucher.used == null) "Personal voucher" else "Used ${voucher.used.short()}", AccentDark, Modifier.weight(1f))
                Glyph("rewards", AccentDark, Modifier.size(22.dp))
            }
            Section(voucher.title, color = Ink)
            Canvas(Modifier.fillMaxWidth().height(5.dp)) {
                val skip = 8.dp.toPx()
                for (i in 0 until (size.width / skip).toInt()) {
                    val x = i * skip
                    drawLine(Ink.copy(alpha = .42f), Offset(x, 2.dp.toPx()), Offset(x + 4.dp.toPx(), 2.dp.toPx()))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Label(voucher.redeemed.short(), PaperSlate)
                Label("${voucher.cost} $credit", Ink)
            }
            if (voucher.used == null && use != null) Action("Mark used", use, background = Ink, foreground = White)
        }
    }
    if (animate) Reveal(content) else content()
}

@Composable
private fun Reveal(content: @Composable () -> Unit) {
    val reduced = LocalReduced.current
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) progress.snapTo(1f)
        else progress.animateTo(1f, spring(dampingRatio = .77f, stiffness = 310f))
    }
    Box(Modifier.graphicsLayer {
        val settle = progress.value
        translationY = (1f - settle) * 37.dp.toPx()
        rotationZ = (1f - settle) * -6f
        scaleX = .87f + settle * .13f
        scaleY = .91f + settle * .09f
        alpha = (.62f + settle * .38f).coerceIn(0f, 1f)
    }) { content() }
}

private object VoucherPaper : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val corner = with(density) { 19.dp.toPx() }
        val cut = with(density) { 8.dp.toPx() }
        val w = size.width
        val h = size.height
        val seam = h * .59f
        return Outline.Generic(Path().apply {
            moveTo(corner, 0f)
            lineTo(w - corner, 0f); quadraticTo(w, 0f, w, corner)
            lineTo(w, seam - cut); cubicTo(w - cut * 1.45f, seam - cut, w - cut * 1.45f, seam + cut, w, seam + cut)
            lineTo(w, h - corner); quadraticTo(w, h, w - corner, h)
            lineTo(corner, h); quadraticTo(0f, h, 0f, h - corner)
            lineTo(0f, seam + cut); cubicTo(cut * 1.45f, seam + cut, cut * 1.45f, seam - cut, 0f, seam - cut)
            lineTo(0f, corner); quadraticTo(0f, 0f, corner, 0f)
            close()
        })
    }
}

internal fun GrantReason.label(): String = when (this) {
    GrantReason.DAILY -> "Daily completion"
    GrantReason.WEEKLY -> "Weekly objective"
    GrantReason.MILESTONE -> "Goal milestone"
    GrantReason.SHOP -> "Shop purchase"
}
