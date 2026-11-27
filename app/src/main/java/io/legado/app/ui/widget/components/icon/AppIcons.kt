package io.legado.app.ui.widget.components.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.itos.coui.icons.CouiIcons
import io.legado.app.ui.main.MainDestination
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.icon.symbols.AppSymbols
import io.oxygenx.icons.material.MaterialSymbols
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Album
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.ContactsBook
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.MoreCircle
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Pin
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Unpin
import top.yukonga.miuix.kmp.icon.extended.WorldClock

/**
 * Material / Miuix / COUI / Oxygen 的图标出口。
 *
 * Material 与 Mochi 使用本项目生成的 Lucide 图标（`AppSymbols`）：
 * 统一描边风格，没有实心变体，选中态由 tint 与导航栏指示背景区分。
 * Miuix、COUI、Oxygen 保持各自图标集不变；COUI 缺图形时仍回落到原 Material Icons，
 * 避免换图标时连带改变其它引擎的观感。
 *
 * Oxygen 全部使用 Material Symbols Outlined、wght=300、FILL=0，与库内核心图标统一。
 *
 * COUI 图标库只收录系统设置、云服务与相册一类图形，覆盖面小于 Material Icons：
 * 没有编辑、删除、勾选、历史、刷新、信息等图形。这里只做语义确实等价的映射，
 * 缺项一律落到 Material 图标，保证调用方无需关心引擎差异。
 */
object AppIcons {

    private val engine: ComposeEngine
        @Composable
        get() = LegadoTheme.composeEngine

    /**
     * 行首图标（菜单项、设置项）。
     *
     * COUI 的原生菜单与设置列表不带行首图标，与 Miuix 设置项（`ArrowPreference` /
     * `SwitchPreference` 不接收图标）保持同一取向，因此 Coui 返回 null 由组件跳过整块图标；
     * Material/Mochi、Oxygen 与 Miuix 菜单（仍要保留图标）原样返回。
     */
    @Composable
    fun leadingOrNull(icon: ImageVector): ImageVector? = when (engine) {
        ComposeEngine.Coui -> null
        else -> icon
    }

    val Search: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Search
            ComposeEngine.Miuix -> MiuixIcons.Search
            ComposeEngine.Coui -> CouiIcons.Outlined.Search
            else -> AppSymbols.Search
        }

    /**
     * 空状态占位图标。
     *
     * Miuix / COUI / Oxygen 的图标集都没有幽灵图形，这里统一回落 Lucide 描边版本，
     * 只有这一处刻意不按引擎切换，避免为单个装饰性占位图形引入风格不匹配的近似图标。
     */
    val Ghost: ImageVector
        @Composable
        get() = AppSymbols.Ghost

    val MoreVert: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.MoreVert
            ComposeEngine.Miuix -> MiuixIcons.More
            ComposeEngine.Coui -> CouiIcons.Filled.More
            else -> AppSymbols.MoreVert
        }

    // COUI 没有编辑图标：Material/Mochi 换 Symbols，COUI 保持原 Material 图标
    val Edit: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Edit
            ComposeEngine.Miuix -> MiuixIcons.Edit
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.Edit
            else -> Icons.Default.Edit
        }

    // COUI 没有删除图标
    val Delete: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Delete
            ComposeEngine.Miuix -> MiuixIcons.Delete
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.Delete
            else -> Icons.Default.Delete
        }

    val Close: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Close
            ComposeEngine.Miuix -> MiuixIcons.Close
            ComposeEngine.Coui -> CouiIcons.Filled.Close
            else -> AppSymbols.Close
        }

    val Back: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.ArrowBackIosNew
            ComposeEngine.Miuix -> MiuixIcons.ChevronBackward
            ComposeEngine.Coui -> CouiIcons.Filled.Back
            else -> AppSymbols.ArrowBack
        }

    val Filter: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.FilterAlt
            ComposeEngine.Miuix -> MiuixIcons.Filter
            ComposeEngine.Coui -> CouiIcons.Outlined.ListFilter
            else -> AppSymbols.FilterAlt
        }

    val Settings: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Settings
            ComposeEngine.Miuix -> MiuixIcons.Settings
            ComposeEngine.Coui -> CouiIcons.Outlined.Setting
            else -> AppSymbols.Settings
        }

    // COUI 没有缺陷报告图标
    val BugReport: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.BugReport
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.BugReport
            else -> Icons.Default.BugReport
        }

    // 精确/非精确搜索是一对开关图标，COUI 只有定位图钉、没有对应的「未定位」图形，
    // 两态都保持 Material 图标，避免切换时视觉不成对
    val PrecisionSearch: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.MyLocation
            ComposeEngine.Miuix -> MiuixIcons.Pin
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.MyLocation
            else -> Icons.Default.MyLocation
        }

    val UnPrecisionSearch: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.LocationSearching
            ComposeEngine.Miuix -> MiuixIcons.Unpin
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.LocationSearching
            else -> Icons.Default.LocationSearching
        }

    // COUI 没有时钟类图标，历史记录保持 Material 图标
    val History: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.History
            ComposeEngine.Miuix -> MiuixIcons.WorldClock
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.History
            else -> Icons.Default.History
        }

    // COUI 的 Next 是前进箭头而非刷新，重试保持 Material 图标
    val Replay: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Replay
            ComposeEngine.Miuix -> MiuixIcons.Refresh
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.Replay
            else -> Icons.Default.Replay
        }

    val MoreCircle: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.MoreHoriz
            ComposeEngine.Miuix -> MiuixIcons.MoreCircle
            ComposeEngine.Coui -> CouiIcons.Filled.More
            else -> AppSymbols.MoreHoriz
        }

    // COUI 没有勾选图标
    val Check: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Check
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.Check
            else -> Icons.Default.Check
        }

    val Add: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Add
            ComposeEngine.Miuix -> MiuixIcons.Add
            ComposeEngine.Coui -> CouiIcons.Filled.Add
            else -> AppSymbols.Add
        }

    // COUI 没有信息图标（SettingDetail 是设置齿轮，不能替代）
    val Info: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Info
            ComposeEngine.Miuix -> MiuixIcons.Info
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.Info
            else -> Icons.Outlined.Info
        }

    val Group: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Sell
            ComposeEngine.Miuix -> MiuixIcons.Filter
            ComposeEngine.Coui -> CouiIcons.Filled.Users
            else -> AppSymbols.Sell
        }

    // ————————————— 播放器专用：Miuix/COUI 没有对应图标 —————————————
    // Material/Mochi 使用 Symbols，COUI 保持原 Material 图标，避免更换引擎时观感跳变。

    val Previous: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.SkipPrevious
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.SkipPrevious
            else -> Icons.Default.SkipPrevious
        }

    val Next: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.SkipNext
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.SkipNext
            else -> Icons.Default.SkipNext
        }

    val Speed: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Speed
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.Speed
            else -> Icons.Default.Speed
        }

    val Episodes: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.List
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.List
            else -> Icons.AutoMirrored.Filled.List
        }

    val Fullscreen: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.Fullscreen
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.Fullscreen
            else -> Icons.Default.Fullscreen
        }

    val FullscreenExit: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.FullscreenExit
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.FullscreenExit
            else -> Icons.Default.FullscreenExit
        }

    val PictureInPicture: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.PictureInPictureAlt
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.PictureInPictureAlt
            else -> Icons.Default.PictureInPictureAlt
        }

    val MiniWindow: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.OpenInNew
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.OpenInNew
            else -> Icons.Default.OpenInNew
        }

    val ExpandLess: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.ExpandLess
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.KeyboardArrowUp
            else -> Icons.Default.KeyboardArrowUp
        }

    val ExpandMore: ImageVector
        @Composable
        get() = when (engine) {
            ComposeEngine.Oxygen -> MaterialSymbols.ExpandMore
            ComposeEngine.Material, ComposeEngine.Mochi -> AppSymbols.KeyboardArrowDown
            else -> Icons.Default.KeyboardArrowDown
        }

    /**
     * 底栏图标：Material/Mochi 使用 Symbols 的 Outlined/Filled 双态，
     * 其余引擎保持各自图标集（Miuix 只有 Regular 单套，COUI 用 Filled/Outlined 区分）。
     */
    @Composable
    fun mainDestination(destination: MainDestination, selected: Boolean): ImageVector {
        return when (engine) {
            ComposeEngine.Oxygen -> when (destination) {
                MainDestination.Home -> MaterialSymbols.Home
                MainDestination.Bookshelf -> MaterialSymbols.LibraryBooks
                MainDestination.Explore -> MaterialSymbols.Explore
                MainDestination.Rss -> MaterialSymbols.RssFeed
                MainDestination.My -> MaterialSymbols.Person
            }

            ComposeEngine.Miuix -> when (destination) {
                MainDestination.Home -> MiuixIcons.Regular.ContactsBook
                MainDestination.Bookshelf -> MiuixIcons.Regular.Notes
                MainDestination.Explore -> MiuixIcons.Regular.Album
                MainDestination.Rss -> MiuixIcons.Regular.Favorites
                MainDestination.My -> MiuixIcons.Regular.Settings
            }

            ComposeEngine.Coui -> when (destination) {
                MainDestination.Home -> CouiIcons.Filled.Grid
                MainDestination.Bookshelf -> CouiIcons.Filled.BookOpen
                MainDestination.Explore ->
                    if (selected) CouiIcons.Filled.WandSpark else CouiIcons.Outlined.WandSpark

                MainDestination.Rss ->
                    if (selected) CouiIcons.Filled.CloudLink else CouiIcons.Outlined.CloudLink

                MainDestination.My -> CouiIcons.Filled.UserCircle
            }

            else -> when (destination) {
                MainDestination.Home -> AppSymbols.Home
                MainDestination.Bookshelf -> AppSymbols.LibraryBooks
                MainDestination.Explore -> AppSymbols.Explore
                MainDestination.Rss -> AppSymbols.RssFeed
                MainDestination.My -> AppSymbols.Person
            }
        }
    }
}
