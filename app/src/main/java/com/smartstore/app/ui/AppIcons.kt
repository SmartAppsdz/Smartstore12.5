package com.smartstore.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Standardized icon dimension tokens for SmartStore's enterprise iconography system.
 * Single visual language: Material Symbols Outlined (`Icons.Outlined` / `Icons.AutoMirrored.Outlined`).
 */
object SmartIconSize {
    /** Small inline icons inside pills, chips, and compact metadata rows. */
    val Inline: Dp = 16.dp
    /** Compact trailing/leading icons inside dense buttons and list subtitles. */
    val Compact: Dp = 18.dp
    /** Standard action icons inside buttons, form fields, and menus. */
    val Action: Dp = 20.dp
    /** Standard header/dialog/card icons. */
    val Standard: Dp = 22.dp
    /** Main & bottom navigation bar icons. */
    val Nav: Dp = 24.dp
    /** Large feature icons for section headers or prominent action cards. */
    val Feature: Dp = 32.dp
    /** Dashboard feature illustrations and secondary empty states. */
    val Hero: Dp = 44.dp
    /** Primary full-screen empty, confirmation, or onboarding illustrations. */
    val Illustration: Dp = 56.dp
    /** Minimum accessible interactive touch target for all icon controls. */
    val TouchTarget: Dp = 48.dp
}

/**
 * Centralized semantic iconography catalog for SmartStore.
 *
 * Rules:
 * - One cohesive family: Material Symbols Outlined.
 * - Directional icons ALWAYS use `Icons.AutoMirrored.Outlined` so Arabic RTL mirrors properly.
 * - Universal symbols (search, settings, delete, cart, print, camera, lock, check) NEVER mirror.
 * - Never use emojis or Unicode characters as UI icon substitutes.
 */
object SmartIcons {
    /* ── Directional Navigation (AutoMirrored for RTL/LTR) ── */
    val Back: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack
    val Forward: ImageVector = Icons.AutoMirrored.Outlined.ArrowForward
    val ChevronEnd: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight
    val ListView: ImageVector = Icons.AutoMirrored.Outlined.List
    val Logout: ImageVector = Icons.AutoMirrored.Outlined.Logout
    val Send: ImageVector = Icons.AutoMirrored.Outlined.Send
    val CancelTransaction: ImageVector = Icons.AutoMirrored.Outlined.Undo

    /* ── Core Navigation & Shell ── */
    val Dashboard: ImageVector = Icons.Outlined.Dashboard
    val MoreHub: ImageVector = Icons.Outlined.Apps
    val MoreOverflow: ImageVector = Icons.Outlined.MoreVert
    val Settings: ImageVector = Icons.Outlined.Settings
    val Density: ImageVector = Icons.Outlined.ViewAgenda
    val StoreBrand: ImageVector = Icons.Outlined.Storefront

    /* ── Common Actions ── */
    val Add: ImageVector = Icons.Outlined.Add
    val AddProduct: ImageVector = Icons.Outlined.AddBox
    val AddToCart: ImageVector = Icons.Outlined.AddShoppingCart
    val Edit: ImageVector = Icons.Outlined.Edit
    val Delete: ImageVector = Icons.Outlined.Delete
    val DeleteOutline: ImageVector = Icons.Outlined.DeleteOutline
    val DeleteForever: ImageVector = Icons.Outlined.DeleteForever
    val Close: ImageVector = Icons.Outlined.Close
    val Check: ImageVector = Icons.Outlined.Check
    val DoneAll: ImageVector = Icons.Outlined.DoneAll
    val Search: ImageVector = Icons.Outlined.Search
    val Filter: ImageVector = Icons.Outlined.FilterList
    val Refresh: ImageVector = Icons.Outlined.Refresh
    val Copy: ImageVector = Icons.Outlined.ContentCopy
    val Share: ImageVector = Icons.Outlined.Share
    val Tune: ImageVector = Icons.Outlined.Tune
    val ReturnOrder: ImageVector = Icons.Outlined.Replay

    /* ── Commerce, POS & Invoices ── */
    val PointOfSale: ImageVector = Icons.Outlined.PointOfSale
    val Purchases: ImageVector = Icons.Outlined.ShoppingCart
    val SalesBag: ImageVector = Icons.Outlined.ShoppingBag
    val Receipt: ImageVector = Icons.Outlined.Receipt
    val InvoiceList: ImageVector = Icons.Outlined.ReceiptLong
    val BarcodeScan: ImageVector = Icons.Outlined.QrCodeScanner
    val ShiftStart: ImageVector = Icons.Outlined.PlayArrow
    val ShiftClose: ImageVector = Icons.Outlined.Assessment

    /* ── Inventory, Products & Categories ── */
    val Stock: ImageVector = Icons.Outlined.Inventory2
    val StockCount: ImageVector = Icons.Outlined.Inventory
    val Category: ImageVector = Icons.Outlined.Category
    val Suppliers: ImageVector = Icons.Outlined.LocalShipping

    /* ── Customers, Users & Permissions ── */
    val Customers: ImageVector = Icons.Outlined.People
    val User: ImageVector = Icons.Outlined.Person
    val UserAdd: ImageVector = Icons.Outlined.PersonAdd
    val UsersManage: ImageVector = Icons.Outlined.ManageAccounts
    val SwitchUser: ImageVector = Icons.Outlined.SwitchAccount

    /* ── Finance, Cash & Reports ── */
    val CashWallet: ImageVector = Icons.Outlined.AccountBalanceWallet
    val Reports: ImageVector = Icons.Outlined.BarChart
    val Insights: ImageVector = Icons.Outlined.Insights
    val ProfitChart: ImageVector = Icons.Outlined.ShowChart
    val Calendar: ImageVector = Icons.Outlined.CalendarMonth
    val AuditHistory: ImageVector = Icons.Outlined.History

    /* ── Backup, Import, Export & Files ── */
    val BackupSync: ImageVector = Icons.Outlined.CloudSync
    val BackupQuick: ImageVector = Icons.Outlined.Backup
    val CloudUpload: ImageVector = Icons.Outlined.CloudUpload
    val Export: ImageVector = Icons.Outlined.Upload
    val ExportSpreadsheet: ImageVector = Icons.Outlined.TableView
    val Import: ImageVector = Icons.Outlined.Download
    val ImportFile: ImageVector = Icons.Outlined.UploadFile
    val Restore: ImageVector = Icons.Outlined.Restore
    val FolderOpen: ImageVector = Icons.Outlined.FolderOpen

    /* ── Printing & Connectivity ── */
    val Print: ImageVector = Icons.Outlined.Print
    val Bluetooth: ImageVector = Icons.Outlined.Bluetooth

    /* ── Security, Auth & Visibility ── */
    val Lock: ImageVector = Icons.Outlined.Lock
    val Key: ImageVector = Icons.Outlined.Key
    val Security: ImageVector = Icons.Outlined.Security
    val Verified: ImageVector = Icons.Outlined.Verified
    val VisibilityOn: ImageVector = Icons.Outlined.Visibility
    val VisibilityOff: ImageVector = Icons.Outlined.VisibilityOff

    /* ── Communication & Location ── */
    val Phone: ImageVector = Icons.Outlined.Phone
    val Email: ImageVector = Icons.Outlined.Email
    val Location: ImageVector = Icons.Outlined.Place
    val MyLocation: ImageVector = Icons.Outlined.MyLocation

    /* ── Theme & Language ── */
    val Language: ImageVector = Icons.Outlined.Language
    val LightMode: ImageVector = Icons.Outlined.LightMode
    val DarkMode: ImageVector = Icons.Outlined.DarkMode

    /* ── Semantic Status & Empty States ── */
    val Info: ImageVector = Icons.Outlined.Info
    val Success: ImageVector = Icons.Outlined.CheckCircle
    val Warning: ImageVector = Icons.Outlined.WarningAmber
    val Error: ImageVector = Icons.Outlined.Error
    val ErrorOutline: ImageVector = Icons.Outlined.ErrorOutline
    val EmptyInbox: ImageVector = Icons.Outlined.Inbox

    /* ── Business Activity Types ── */
    val ActivityGeneral: ImageVector = Icons.Outlined.Store
    val ActivityElectronics: ImageVector = Icons.Outlined.Smartphone
    val ActivityClothing: ImageVector = Icons.Outlined.Checkroom
    val ActivityRestaurant: ImageVector = Icons.Outlined.Restaurant
    val ActivityPharmacy: ImageVector = Icons.Outlined.Medication
    val ActivityGrocery: ImageVector = Icons.Outlined.ShoppingBasket
    val ActivityRetail: ImageVector = Icons.Outlined.Storefront
    val ActivityServices: ImageVector = Icons.Outlined.Build
    val ActivityWholesale: ImageVector = Icons.Outlined.Inventory2
}

/**
 * Standardized accessible icon button with a guaranteed 48dp touch target,
 * subtle press scale feedback, and consistent disabled state opacity.
 */
@Composable
fun SmartIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalContentColor.current,
    iconSize: Dp = SmartIconSize.Standard
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "smartIconPressScale"
    )
    IconButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier.size(SmartIconSize.TouchTarget)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            modifier = Modifier
                .size(iconSize)
                .scale(scale)
        )
    }
}
