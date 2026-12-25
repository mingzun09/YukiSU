package org.rouyashiki.yukisu.ui.component

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons

/**
 * Monochrome ColorOS 17 vector icons for slots where COUI-Icons' bundled asset
 * contains a multi-layer colored background circle (such as `AppUpdate`, which
 * flattens into a solid dot when monochrome-tinted).
 */
object YukiCouiIcons {
    /**
     * Exact inner silhouette from COUI-Kit's `coui_app_update_filled.xml` (circle +
     * upward arrow cutout using `EvenOdd` fill), normalized to a 24dp viewport so it
     * renders crisply under any monochrome tint in both light and dark modes.
     */
    val Update: ImageVector by lazy {
        ImageVector.Builder(
            name = "YukiCoui.Update",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            group(translationX = -4f, translationY = -4f) {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.EvenOdd,
                ) {
                    // Outer circle: center (16, 16), radius 10 (maps to 2..22 in 24dp viewport)
                    moveTo(16f, 6f)
                    curveTo(10.477f, 6f, 6f, 10.477f, 6f, 16f)
                    curveTo(6f, 21.523f, 10.477f, 26f, 16f, 26f)
                    curveTo(21.523f, 26f, 26f, 21.523f, 26f, 16f)
                    curveTo(26f, 10.477f, 21.523f, 6f, 16f, 6f)
                    close()
                    // Inner upward arrow cutout
                    moveTo(20.707f, 14.293f)
                    lineTo(16.707f, 10.293f)
                    curveTo(16.317f, 9.902f, 15.683f, 9.902f, 15.293f, 10.293f)
                    lineTo(11.293f, 14.293f)
                    curveTo(10.902f, 14.683f, 10.902f, 15.317f, 11.293f, 15.707f)
                    curveTo(11.683f, 16.098f, 12.317f, 16.098f, 12.707f, 15.707f)
                    lineTo(15f, 13.414f)
                    lineTo(15f, 21f)
                    curveTo(15f, 21.552f, 15.448f, 22f, 16f, 22f)
                    curveTo(16.552f, 22f, 17f, 21.552f, 17f, 21f)
                    lineTo(17f, 13.414f)
                    lineTo(19.293f, 15.707f)
                    curveTo(19.683f, 16.098f, 20.317f, 16.098f, 20.707f, 15.707f)
                    curveTo(21.098f, 15.317f, 21.098f, 14.683f, 20.707f, 14.293f)
                    close()
                }
            }
        }.build()
    }
}

/**
 * Maps legacy Material icon names to official COUI-Kit (ColorOS 17) [CouiIcons]
 * so the entire manager renders a cohesive COUI icon language with zero Material Symbols.
 */
@Composable
fun ImageVector.toCouiIcon(): ImageVector = when (name.substringAfterLast('.')) {
    "Adb", "DeveloperMode", "Terminal", "SettingsSuggest" -> CouiIcons.Filled.SettingDetail
    "Add", "AddCircle" -> CouiIcons.Filled.Add
    "AdminPanelSettings", "ManageAccounts", "Person", "AccountCircle" -> CouiIcons.Filled.ShieldUser
    "Android" -> CouiIcons.Filled.PhoneStack
    "Archive", "Inventory2", "Storage", "Folder", "Source", "Download", "Save", "FileDownload" -> CouiIcons.Filled.CloudData
    "ArrowBack" -> CouiIcons.Filled.Back
    "AutoAwesome", "AutoFixHigh", "Brush", "ColorLens", "Palette", "Opacity" -> CouiIcons.Filled.WandSpark
    "Block", "Cancel", "RemoveCircle", "RemoveModerator" -> CouiIcons.Filled.PrivacyLock
    "BugReport", "Science", "Biotech" -> CouiIcons.Filled.Lab
    "Build", "Tune", "Engineering" -> CouiIcons.Filled.GridSliders
    "CheckCircle", "TaskAlt", "Verified", "Security", "Fence", "LocalPolice" -> CouiIcons.Filled.ShieldCheck
    "Close" -> CouiIcons.Filled.Close
    "DarkMode" -> CouiIcons.Filled.DarkLight
    "Delete", "DeleteForever", "DeleteSweep", "FolderDelete" -> CouiIcons.Filled.Delete
    "Description", "Article", "Code", "EditNote", "WebAsset", "Wysiwyg" -> CouiIcons.Filled.BookOpen
    "Edit", "Create" -> CouiIcons.Filled.Pen
    "ElectricalServices", "Memory", "Bolt" -> CouiIcons.Filled.ShieldFlash
    "EnhancedEncryption", "Lock" -> CouiIcons.Filled.Lock
    "ErrorOutline", "Warning", "Info", "Help", "HelpOutline" -> CouiIcons.Filled.Info
    "Extension", "GridView", "Apps" -> CouiIcons.Filled.Grid
    "FilterList" -> CouiIcons.Filled.ListFilter
    "FolderOff", "VisibilityOff" -> CouiIcons.Filled.SquareEyeClosed
    "Key", "VpnKey" -> CouiIcons.Filled.ShieldKey
    "LightMode" -> CouiIcons.Filled.Sun
    "Link", "OpenInNew", "Language" -> CouiIcons.Filled.CloudLink
    "MoreVert" -> CouiIcons.Filled.More
    "NavigateNext" -> CouiIcons.Filled.Next
    "PhoneAndroid", "Smartphone" -> CouiIcons.Filled.Phone
    "Photo", "Wallpaper", "Image" -> CouiIcons.Filled.Photo
    "Refresh", "Sync", "SwapHoriz", "Undo", "RestartAlt", "RestoreFromTrash" -> CouiIcons.Filled.Transfer
    "Search" -> CouiIcons.Outlined.Search
    "Settings" -> CouiIcons.Filled.Setting
    "Share" -> CouiIcons.Filled.Share
    "Star", "Favorite" -> CouiIcons.Filled.Favorite
    "Translate" -> CouiIcons.Outlined.Translate
    "Update", "SystemUpdate", "AppUpdate" -> YukiCouiIcons.Update
    else -> this
}

/** Renders an icon using COUI-Kit's [CouiIcon], automatically normalizing legacy Material icons to [CouiIcons]. */
@Composable
fun YukiIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    CouiIcon(
        imageVector = imageVector.toCouiIcon(),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
    )
}
