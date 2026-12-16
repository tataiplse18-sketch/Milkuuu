package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.CustomerBalance
import com.example.domain.model.LedgerEngine
import com.example.domain.model.MilkType
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberText
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightEmerald
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RedText
import com.example.ui.theme.SoftEmeraldSurface
import com.example.ui.theme.SoftTeal
import com.example.ui.theme.TabularStyle
import com.example.ui.theme.TealAccent

@Composable
fun DairyDropLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.linearGradient(listOf(DeepEmerald, TealAccent))
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.66f)) {
            val w = this.size.width
            val h = this.size.height
            val dropPath = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                cubicTo(w * 0.88f, h * 0.44f, w * 0.94f, h * 0.78f, w * 0.5f, h * 0.95f)
                cubicTo(w * 0.06f, h * 0.78f, w * 0.12f, h * 0.44f, w * 0.5f, h * 0.04f)
                close()
            }
            drawPath(path = dropPath, color = Color.White)
            // Golden ledger line inside drop
            drawLine(
                color = AmberWarning,
                start = Offset(w * 0.34f, h * 0.64f),
                end = Offset(w * 0.66f, h * 0.64f),
                strokeWidth = w * 0.09f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = DeepEmerald,
                radius = w * 0.09f,
                center = Offset(w * 0.5f, h * 0.47f),
            )
        }
    }
}

@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val bgColor = MaterialTheme.colorScheme.background
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    val tealGlow = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
    val amberGlow = AmberWarning.copy(alpha = 0.07f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawWithCache {
                val b1 = Brush.radialGradient(
                    colors = listOf(primaryGlow, Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.08f),
                    radius = size.width * 0.75f,
                )
                val b2 = Brush.radialGradient(
                    colors = listOf(tealGlow, Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.28f),
                    radius = size.width * 0.65f,
                )
                val b3 = Brush.radialGradient(
                    colors = listOf(amberGlow, Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.85f),
                    radius = size.width * 0.6f,
                )
                onDrawBehind {
                    drawCircle(
                        brush = b1,
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.width * 0.75f,
                    )
                    drawCircle(
                        brush = b2,
                        center = Offset(size.width * 0.92f, size.height * 0.28f),
                        radius = size.width * 0.65f,
                    )
                    drawCircle(
                        brush = b3,
                        center = Offset(size.width * 0.25f, size.height * 0.85f),
                        radius = size.width * 0.6f,
                    )
                }
            },
    ) {
        content()
    }
}

@Composable
fun OnlineSyncPill(
    isOnline: Boolean,
    pendingSyncCount: Int,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, icon, text) = when {
        !isOnline && pendingSyncCount > 0 ->
            Quadruple(AmberSoft, AmberText, Icons.Rounded.CloudOff, "Offline • $pendingSyncCount")
        !isOnline ->
            Quadruple(AmberSoft, AmberText, Icons.Rounded.CloudOff, "Offline")
        pendingSyncCount > 0 ->
            Quadruple(SoftTeal, DeepEmerald, Icons.Rounded.CloudSync, "Sync ($pendingSyncCount)")
        else ->
            Quadruple(SoftEmeraldSurface, DeepEmerald, Icons.Rounded.CloudDone, "Online")
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.2f)),
        modifier = modifier.testTag("sync_status_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun DairyTopBar(
    dairyName: String,
    isOnline: Boolean,
    pendingSyncCount: Int,
    onOpenSearch: () -> Unit,
    onQuickAddCustomer: () -> Unit,
    onQuickAddPayment: () -> Unit,
    onQuickAddExpense: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var addMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            DairyDropLogo(size = 38.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dairyName.ifBlank { "DairyLedger" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                OnlineSyncPill(isOnline = isOnline, pendingSyncCount = pendingSyncCount)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("global_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Customer khojein",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }

            Box {
                Surface(
                    onClick = { addMenuExpanded = true },
                    color = DeepEmerald,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("global_quick_add_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Quick add",
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }

                DropdownMenu(
                    expanded = addMenuExpanded,
                    onDismissRequest = { addMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Naya Customer") },
                        leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                        onClick = {
                            addMenuExpanded = false
                            onQuickAddCustomer()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Payment Jama") },
                        leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                        onClick = {
                            addMenuExpanded = false
                            onQuickAddPayment()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Kharcha Darj") },
                        leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                        onClick = {
                            addMenuExpanded = false
                            onQuickAddExpense()
                        },
                    )
                }
            }
        }
    }
}

enum class MainNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD("dashboard", "Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    DELIVERY("delivery", "Delivery", Icons.Rounded.LocalDrink, Icons.Outlined.LocalDrink),
    CUSTOMERS("customers", "Grahak", Icons.Rounded.People, Icons.Outlined.People),
    PAYMENTS("payments", "Jama", Icons.Rounded.Payments, Icons.Outlined.Payments),
    MORE("more", "More", Icons.Rounded.GridView, Icons.Outlined.GridView),
}

@Composable
fun FloatingGlassDock(
    currentRoute: String,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(26.dp),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainNavTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    Surface(
                        onClick = { onSelectTab(tab) },
                        color = if (selected) DeepEmerald else Color.Transparent,
                        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("nav_tab_${tab.route}"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopSideRail(
    dairyName: String,
    currentRoute: String,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        header = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            ) {
                DairyDropLogo(size = 40.dp)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dairyName.take(10),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        },
    ) {
        MainNavTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                    )
                },
                label = { Text(tab.label, maxLines = 1) },
            )
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    size: Dp = 92.dp,
    strokeWidth: Dp = 10.dp,
    trackColor: Color = Color.White.copy(alpha = 0.22f),
    progressColor: Color = AmberWarning,
    centerContent: @Composable () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ringProgress",
    )

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = animatedProgress * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        centerContent()
    }
}

@Composable
fun BentoStatCard(
    title: String,
    value: String,
    subtitle: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.merge(TabularStyle),
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CustomerAvatar(
    name: String,
    isDelivered: Boolean = false,
    size: Dp = 46.dp,
) {
    val palette = listOf(
        Color(0xFF0D9488),
        Color(0xFF065F46),
        Color(0xFFD97706),
        Color(0xFF2563EB),
        Color(0xFF7C3AED),
        Color(0xFFDB2777),
    )
    val bg = if (isDelivered) {
        BrightEmerald
    } else {
        palette[kotlin.math.abs(name.hashCode()) % palette.size]
    }
    val initial = name.trim().firstOrNull()?.uppercase() ?: "?"

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
    }
}

@Composable
fun MilkTypeChip(
    milkType: MilkType,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (milkType) {
        MilkType.COW -> AmberSoft to AmberText
        MilkType.BUFFALO -> SoftTeal to DeepEmerald
        MilkType.MIXED -> SoftEmeraldSurface to DeepEmerald
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Text(
            text = milkType.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun BalanceBadge(
    balance: CustomerBalance?,
    billingModel: BillingModel,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, label) = when (billingModel) {
        BillingModel.PREPAID -> {
            val wallet = balance?.walletBalance ?: 0.0
            when {
                wallet <= 0.0 -> Triple(RedSoft, RedText, "Wallet Khatm ${LedgerEngine.formatInr(wallet)}")
                wallet <= 200.0 -> Triple(AmberSoft, AmberText, "Low Wallet ${LedgerEngine.formatInr(wallet)}")
                else -> Triple(SoftEmeraldSurface, DeepEmerald, "Wallet ${LedgerEngine.formatInr(wallet)}")
            }
        }
        BillingModel.POSTPAID -> {
            val due = balance?.totalOutstanding ?: 0.0
            val adv = balance?.advanceCredit ?: 0.0
            when {
                due > 0.0 -> Triple(RedSoft, RedText, "Udhar ${LedgerEngine.formatInr(due)}")
                adv > 0.0 -> Triple(SoftEmeraldSurface, DeepEmerald, "Jama ${LedgerEngine.formatInr(adv)}")
                else -> Triple(SoftEmeraldSurface, DeepEmerald, "Clear ₹0")
            }
        }
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.merge(TabularStyle),
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (ctaLabel != null && onCtaClick != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onCtaClick,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(ctaLabel)
                }
            }
        }
    }
}

@Composable
fun LoadingSkeletonView(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(4) { idx ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (idx == 0) 140.dp else 88.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
            )
        }
    }
}

@Composable
fun ErrorRetryCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = RedDanger,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = "Data load nahi ho paya",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Dobara Koshish Karein")
                }
            }
        }
    }
}
