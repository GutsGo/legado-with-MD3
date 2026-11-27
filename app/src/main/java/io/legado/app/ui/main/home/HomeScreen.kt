package io.legado.app.ui.main.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import io.legado.app.ui.widget.components.coui.appVerticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.core.ui.bookshelf.DimensionalBookshelf
import io.legado.app.core.ui.bookshelf.DimensionalShelfBook
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.SearchBook
import io.legado.app.domain.model.HomeDashboardSection
import io.legado.app.domain.model.HomeDailyReadTime
import io.legado.app.domain.model.MAX_DAILY_READING_GOAL_MINUTES
import io.legado.app.lib.permission.Permissions
import io.legado.app.lib.permission.PermissionsCompat
import io.legado.app.ui.config.backupConfig.BackupOptionSheet
import io.legado.app.ui.config.backupConfig.RestoreOptionSheet
import io.legado.app.ui.main.LocalMainPageIndex
import io.legado.app.ui.main.LocalMainPagerTopBarHost
import io.legado.app.ui.main.MainPagerPageChromeEffect
import io.legado.app.ui.main.homepage.HomepageFeedActions
import io.legado.app.ui.main.homepage.HomepageManageActions
import io.legado.app.ui.main.homepage.HomepageModuleFeed
import io.legado.app.ui.main.homepage.HomepageModuleManageSheet
import io.legado.app.ui.main.homepage.HomepageUiState
import io.legado.app.ui.main.homepage.HomepageViewModel
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.extendIntoHorizontalPadding
import io.legado.app.ui.widget.components.AppPullToRefresh
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.book.SearchBookPreviewSheet
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.button.series.SmallTonalButton
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.conflict.BookshelfConflictSheet
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.image.cover.BookshelfCover
import io.legado.app.ui.widget.components.menu.AppAction
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.menu.AppActionMenu
import io.legado.app.ui.widget.components.progressIndicator.AppContainedLoadingIndicator
import io.legado.app.ui.widget.components.settingItem.TinySwitchSettingItem
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.utils.isContentScheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import io.legado.app.utils.sendToClip
import io.legado.app.utils.takePersistablePermissionSafely
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.text.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeRouteScreen(
    onOpenBook: (Book) -> Unit,
    onNavigateToBookInfo: (
        name: String?,
        author: String?,
        bookUrl: String,
        origin: String?,
        coverPath: String?,
        sharedCoverKey: String?,
    ) -> Unit,
    onOpenExploreShow: (
        title: String?,
        sourceUrl: String,
        exploreUrl: String?,
    ) -> Unit,
    onOpenBackupSettings: () -> Unit,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: HomeViewModel = koinViewModel(),
    homepageViewModel: HomepageViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val homepageState by homepageViewModel.uiState.collectAsStateWithLifecycle()
    var previewBook by remember { mutableStateOf<SearchBook?>(null) }
    var previewSharedCoverKey by remember { mutableStateOf<String?>(null) }

    val feedActions = remember(homepageViewModel, onNavigateToBookInfo, onOpenExploreShow) {
        HomepageFeedActions(
            onModuleHeaderClick = { sourceUrl, exploreUrl, title ->
                onOpenExploreShow(title, sourceUrl, exploreUrl)
            },
            onRetryModule = homepageViewModel::retryModule,
            onLoadMoreModule = homepageViewModel::loadMoreModule,
            onBookClick = { book: SearchBook, sharedCoverKey: String? ->
                onNavigateToBookInfo(
                    book.name,
                    book.author,
                    book.bookUrl,
                    book.origin,
                    book.coverUrl,
                    sharedCoverKey,
                )
            },
            onKindUrlClick = homepageViewModel::onKindUrlClick,
            onRefreshButtonGroup = homepageViewModel::refreshButtonGroup,
        )
    }
    val manageActions = remember(homepageViewModel) {
        HomepageManageActions(
            onToggleSet = { url, isEnabled ->
                homepageViewModel.toggleSourceFilter(url, isEnabled)
            },
            onGetSourceModules = { url, setId ->
                homepageViewModel.getSourceModules(url, setId)
            },
            onSyncSourceModules = { homepageViewModel.syncSourceModules(it) },
            onToggleModule = { id, visible ->
                homepageViewModel.setModuleVisible(id, visible)
            },
            onJoinModule = { sourceUrl, targetSetId, def ->
                homepageViewModel.joinModule(sourceUrl, targetSetId, def)
            },
            onAddCustomModule = { sourceUrl, targetSetId, def ->
                homepageViewModel.addCustomModule(sourceUrl, targetSetId, def)
            },
            onAddButtonGroupFromKinds = { sourceUrl, targetSetId, title, kinds ->
                homepageViewModel.addButtonGroupFromKinds(sourceUrl, targetSetId, title, kinds)
            },
            onAddRankingFromKinds = { sourceUrl, targetSetId, title, type, kinds ->
                homepageViewModel.addRankingFromKinds(
                    sourceUrl,
                    targetSetId,
                    title,
                    type,
                    kinds
                )
            },
            onGetExploreKinds = { homepageViewModel.getSourceExploreKinds(it) },
            onUpdateModule = { globalId, def ->
                homepageViewModel.updateModule(globalId, def)
            },
            onDeleteModule = { homepageViewModel.deleteModule(it) },
            onReorderModules = { homepageViewModel.reorderJoinedModules(it) },
            onReorderSets = { homepageViewModel.reorderCustomSets(it) },
            onSetCustomSetTitle = { id, title ->
                homepageViewModel.setModuleCustomSetTitle(id, title)
            },
            onCreateCustomSet = { homepageViewModel.createCustomSet(it) },
            onRenameCustomSet = { id, name ->
                homepageViewModel.renameCustomSet(id, name)
            },
            onDeleteCustomSet = { homepageViewModel.deleteCustomSet(it) },
            onAssignModuleToCustomSet = { id, setId ->
                homepageViewModel.assignModuleToCustomSet(id, setId)
            },
        )
    }

    var pendingBackupDestination by remember {
        mutableStateOf<HomeBackupDestination?>(null)
    }
    val backupDirectoryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val destination = pendingBackupDestination
        pendingBackupDestination = null
        if (uri != null && destination != null) {
            uri.takePersistablePermissionSafely(context)
            val path = if (uri.isContentScheme()) {
                uri.toString()
            } else {
                uri.path.orEmpty()
            }
            if (path.isNotEmpty()) {
                viewModel.onIntent(
                    HomeIntent.BackupDirectorySelected(
                        destination = destination,
                        path = path,
                    )
                )
            }
        }
    }
    val restoreFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let {
            viewModel.onIntent(HomeIntent.RestoreLocalFileSelected(it.toString()))
        }
    }

    LaunchedEffect(viewModel, context) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is HomeEffect.OpenBook -> onOpenBook(effect.book)
                HomeEffect.OpenBackupSettings -> onOpenBackupSettings()
                is HomeEffect.SelectBackupDirectory -> {
                    pendingBackupDestination = effect.destination
                    runCatching { backupDirectoryLauncher.launch(null) }
                }

                is HomeEffect.RequestBackupStoragePermission -> {
                    PermissionsCompat.Builder()
                        .addPermissions(*Permissions.Group.STORAGE)
                        .rationale(R.string.tip_perm_request_storage)
                        .onGranted {
                            viewModel.onIntent(
                                HomeIntent.BackupDirectorySelected(
                                    destination = effect.destination,
                                    path = effect.path,
                                )
                            )
                        }
                        .request()
                }

                HomeEffect.SelectRestoreFile -> {
                    restoreFileLauncher.launch(arrayOf("application/zip"))
                }

                is HomeEffect.ShowMessage -> {
                    val message = buildString {
                        append(context.getString(effect.messageRes))
                        effect.detail?.takeIf { it.isNotBlank() }?.let {
                            append('\n')
                            append(it)
                        }
                    }
                    context.toastOnUi(message)
                }
            }
        }
    }

    LaunchedEffect(homepageViewModel) {
        homepageViewModel.effects.collectLatest { effect ->
            when (effect) {
                is io.legado.app.ui.main.homepage.HomepageEffect.NavigateToBookInfo ->
                    onNavigateToBookInfo(
                        effect.name,
                        effect.author,
                        effect.bookUrl,
                        effect.origin,
                        effect.coverPath,
                        effect.sharedCoverKey,
                    )

                is io.legado.app.ui.main.homepage.HomepageEffect.NavigateToExploreShow ->
                    onOpenExploreShow(effect.title, effect.sourceUrl, effect.exploreUrl)

                is io.legado.app.ui.main.homepage.HomepageEffect.ShowSnackbar -> {}
            }
        }
    }

    HomeScreen(
        state = state,
        homepageState = homepageState,
        homepageFeedActions = feedActions,
        homepageManageActions = manageActions,
        onIntent = viewModel::onIntent,
        onRefreshHomepage = homepageViewModel::onRefresh,
        onToggleHomepageManage = homepageViewModel::toggleManageMode,
        onNavigateToReadRecord = onNavigateToReadRecord,
        onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
        onDashboardBookDetails = { book ->
            book.bookUrl?.let { url ->
                onNavigateToBookInfo(book.name, book.author, url, book.origin, book.coverPath, null)
            }
        },
        onHomepageBookLongClick = { book, sharedCoverKey ->
            previewBook = book
            previewSharedCoverKey = sharedCoverKey
        },
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )

    SearchBookPreviewSheet(
        data = previewBook,
        shelfState = previewBook?.let { homepageViewModel.getCurrentBookShelfState(it) },
        sharedCoverKey = previewSharedCoverKey,
        onDismissRequest = { previewBook = null },
        onOpenDetail = { book, sharedCoverKey ->
            previewBook = null
            onNavigateToBookInfo(
                book.name,
                book.author,
                book.bookUrl,
                book.origin,
                book.coverUrl,
                sharedCoverKey,
            )
        },
        onAddToShelf = { book ->
            homepageViewModel.onAddToShelf(book)
        },
    )

    BookshelfConflictSheet(
        conflict = homepageState.bookshelfConflict,
        isResolving = homepageState.isResolvingBookshelfConflict,
        onDismissRequest = homepageViewModel::dismissBookshelfConflict,
        onOpenExistingBook = homepageViewModel::openBookshelfConflictBook,
        onCoexist = homepageViewModel::coexistWithBookshelfConflict,
        onMigrate = homepageViewModel::migrateBookshelfConflict,
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalSharedTransitionApi::class,
)
@Composable
fun HomeScreen(
    state: HomeUiState,
    homepageState: HomepageUiState,
    homepageFeedActions: HomepageFeedActions,
    homepageManageActions: HomepageManageActions,
    onIntent: (HomeIntent) -> Unit,
    onRefreshHomepage: () -> Unit,
    onToggleHomepageManage: () -> Unit,
    onNavigateToReadRecord: () -> Unit = {},
    onNavigateToReadRecordOverview: () -> Unit = {},
    onDashboardBookDetails: (HomeRecentBookUi) -> Unit = {},
    onHomepageBookLongClick: (SearchBook, String?) -> Unit = { _, _ -> },
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val pagerTopBarHost = LocalMainPagerTopBarHost.current
    val mainPageIndex = LocalMainPageIndex.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val selectedSets = remember(homepageState.manageState.sets) {
        homepageState.manageState.sets.filter { it.isSelected }
    }
    val pagerState = rememberPagerState(pageCount = {
        selectedSets.size.coerceAtLeast(1)
    })

    var errorMessage by remember { mutableStateOf<String?>(null) }

    val currentPageSourceName by remember(selectedSets, pagerState) {
        derivedStateOf { selectedSets.getOrNull(pagerState.currentPage)?.sourceName }
    }

    // 顶栏左侧不再展示「首页」页名，改用今日日期（本地化日期模式，解析失败回退页名）。
    val todayTitle = remember {
        runCatching {
            LocalDate.now().format(
                DateTimeFormatter.ofPattern(context.getString(R.string.home_app_bar_date_pattern))
            )
        }.getOrDefault(context.getString(R.string.home))
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                val url = selectedSets.getOrNull(page)?.sourceUrl ?: return@collect
                onIntent(HomeIntent.SelectSourceSet(url))
            }
    }

    LaunchedEffect(state.selectedSourceSetUrl, pagerState) {
        val targetUrl = state.selectedSourceSetUrl ?: return@LaunchedEffect
        val targetIndex = selectedSets.indexOfFirst { it.sourceUrl == targetUrl }
        if (targetIndex >= 0 && targetIndex != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetIndex)
        }
    }

    val homeTopBarActions: @Composable RowScope.() -> Unit = {
        AppActionMenu(
            groups = persistentListOf(
                AppActionGroup(
                    id = "home_settings",
                    actions = persistentListOf(
                        AppAction(
                            "homepage_module_manage",
                            stringResource(R.string.homepage_module_manage),
                        ),
                        AppAction(
                            "dashboard_settings",
                            stringResource(R.string.home_dashboard_settings),
                        ),
                    ),
                ),
                AppActionGroup(
                    id = "home_pages",
                    actions = selectedSets.mapIndexed { index, source ->
                        AppAction(
                            id = "page:$index",
                            label = source.sourceName,
                            selected = index == pagerState.currentPage,
                        )
                    }.toImmutableList(),
                ),
            ),
            onAction = { id ->
                when {
                    id == "homepage_module_manage" -> onToggleHomepageManage()
                    id == "dashboard_settings" ->
                        onIntent(HomeIntent.DashboardSettingsClick)
                    id.startsWith("page:") -> {
                        val index = id.removePrefix("page:").toIntOrNull()
                        if (index != null && index in selectedSets.indices) {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        }
                    }
                }
            },
        ) {
            AppIcon(
                imageVector = AppIcons.MoreVert,
                contentDescription = stringResource(R.string.more_menu),
                modifier = this.modifier,
            )
        }
    }

    if (pagerTopBarHost != null) {
        MainPagerPageChromeEffect(
            host = pagerTopBarHost,
            pageIndex = mainPageIndex,
            subtitle = currentPageSourceName,
            actions = homeTopBarActions,
            titleOverride = todayTitle,
        )
    }

    AppScaffold(
        modifier = if (pagerTopBarHost != null) {
            Modifier
        } else {
            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        },
        contentWindowInsets = WindowInsets(0),
        topBar = {
            if (pagerTopBarHost == null) {
                GlassMediumFlexibleTopAppBar(
                    title = todayTitle,
                    subtitle = currentPageSourceName,
                    scrollBehavior = scrollBehavior,
                    actions = homeTopBarActions,
                )
            }
        },
    ) { paddingValues ->
        AppPullToRefresh(
            isRefreshing = homepageState.isRefreshing,
            onRefresh = onRefreshHomepage,
            modifier = Modifier.fillMaxSize(),
            // 横划顶栏由 OxygenX 自己处理收拢，宿主不再把旧顶栏的收拢进度交给刷新门控。
            scrollBehavior = if (pagerTopBarHost != null) null else scrollBehavior,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val dashboardScrollState = rememberScrollState()
                val moduleNestedScrollConnection = remember(dashboardScrollState) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            return if (available.y >= 0f) {
                                Offset.Zero
                            } else {
                                val consumed = dashboardScrollState.dispatchRawDelta(-available.y)
                                Offset(0f, -consumed)
                            }
                        }

                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            return if (available.y <= 0f) {
                                Offset.Zero
                            } else {
                                val c = dashboardScrollState.dispatchRawDelta(-available.y)
                                Offset(0f, -c)
                            }
                        }
                    }
                }
                val viewportHeight = maxHeight
                val hasDashboard = state.visibleSections.isNotEmpty()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .appVerticalScroll(dashboardScrollState),
                ) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(paddingValues.calculateTopPadding() + 8.dp),
                    )
                    if (hasDashboard) {
                        HomeDashboardContent(
                            state = state,
                            onIntent = onIntent,
                            onNavigateToReadRecord = onNavigateToReadRecord,
                            onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
                            onBookDetails = onDashboardBookDetails,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(viewportHeight),
                    ) {
                        if (selectedSets.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppText(stringResource(R.string.homepage_no_source_sets_selected))
                            }
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .nestedScroll(moduleNestedScrollConnection),
                                key = { index ->
                                    selectedSets.getOrNull(index)?.sourceUrl ?: index
                                },
                            ) { pageIndex ->
                                val source = selectedSets.getOrNull(pageIndex)
                                val sourceModules = remember(homepageState.modules, source) {
                                    homepageState.modules.filter { module ->
                                        if (source?.isCustomSet == true) {
                                            val setId =
                                                HomepageViewModel.customSetIdFromUrl(source.sourceUrl)
                                            module.customSetId == setId
                                        } else {
                                            module.sourceUrl == source?.sourceUrl
                                        }
                                    }
                                }
                                HomepageModuleFeed(
                                    modules = sourceModules,
                                    actions = homepageFeedActions,
                                    modifier = Modifier.fillMaxSize(),
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    onBookLongClick = onHomepageBookLongClick,
                                    onErrorClick = { errorMessage = it },
                                )
                            }
                        }
                    }
                }

            }
        }

        HomepageModuleManageSheet(
            data = if (homepageState.isManageMode) Unit else null,
            onDismissRequest = onToggleHomepageManage,
            state = homepageState.manageState,
            actions = homepageManageActions,
        )

        HomeDialogs(
            dialog = state.activeDialog,
            onIntent = onIntent,
        )
        HomeSheets(
            sheet = state.activeSheet,
            visibleSections = state.visibleSections,
            onIntent = onIntent,
        )
        AppAlertDialog(
            data = errorMessage,
            onDismissRequest = { errorMessage = null },
            title = stringResource(R.string.error_details),
            confirmText = stringResource(R.string.copy_text),
            onConfirm = { message ->
                context.sendToClip(message)
                errorMessage = null
            },
            dismissText = stringResource(R.string.close),
            onDismiss = { errorMessage = null },
            content = { message ->
                SelectionContainer {
                    AppText(
                        text = message,
                        style = LegadoTheme.typography.bodyMedium,
                        modifier = Modifier
                            .heightIn(max = 400.dp)
                            .appVerticalScroll(rememberScrollState()),
                    )
                }
            },
        )
    }
}

@Composable
internal fun HomeDashboardContent(
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
    onBookDetails: (HomeRecentBookUi) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val sidePadding = 16.dp
    Column(
        modifier = modifier.padding(horizontal = sidePadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (HomeDashboardSection.DimensionalBookshelf in state.visibleSections &&
            state.dimensionalShelfBooks.isNotEmpty()
        ) {
            val books = state.dimensionalShelfBooks
            val shelfBooks = remember(books) {
                books.map { book ->
                    val url = requireNotNull(book.bookUrl)
                    DimensionalShelfBook(
                        key = url,
                        bookUrl = url,
                        title = book.name,
                        author = book.author,
                        cover = book.coverPath,
                        origin = book.origin,
                    )
                }.toImmutableList()
            }
            DimensionalBookshelf(
                books = shelfBooks,
                onOpen = { onIntent(HomeIntent.RecentHistoryBookClick(shelfBooks[it].bookUrl)) },
                onPreview = { onBookDetails(books[it]) },
                modifier = Modifier.extendIntoHorizontalPadding(sidePadding),
                preferCache = true,
            )
        }

        val showRecentBook = HomeDashboardSection.RecentBook in state.visibleSections
        if (showRecentBook) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp,
            ) {
                TodayFrontPage(
                    book = state.recentBook,
                    onBookClick = { onIntent(HomeIntent.RecentBookClick) },
                    modifier = Modifier.padding(14.dp),
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                )
            }
        }

        val hasStatRead = HomeDashboardSection.TotalReadBooks in state.visibleSections
        val hasStatTime = HomeDashboardSection.TotalReadTime in state.visibleSections
        val showDailyGoal = HomeDashboardSection.DailyGoal in state.visibleSections
        val showWeekly = HomeDashboardSection.WeeklyReading in state.visibleSections
        if (HomeDashboardSection.RecentBooks in state.visibleSections && state.recentBooks.isNotEmpty()) {
            RecentBooksRow(
                books = state.recentBooks,
                onBookClick = { url -> onIntent(HomeIntent.RecentHistoryBookClick(url)) },
            )
        }

        // 统计类信息收进同一张卡：大数字行 + 今日目标 + 最近 7 天迷你柱状图，保持相邻。
        if (hasStatRead || hasStatTime || showDailyGoal || (showWeekly && state.weeklyReadTime.isNotEmpty())) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (hasStatRead || hasStatTime) {
                        EditorialStatsRow(
                            readBooks = if (hasStatRead) state.totalReadBooks else null,
                            readHours = if (hasStatTime) {
                                String.format(
                                    "%.1f",
                                    state.totalReadTimeMillis / 3_600_000.0,
                                )
                            } else {
                                null
                            },
                            booksUnit = stringResource(R.string.unit_books),
                            hoursUnit = stringResource(R.string.unit_hours),
                            booksLabel = stringResource(R.string.home_total_read_books),
                            hoursLabel = stringResource(R.string.home_total_reading_time),
                            onReadBooksClick = onNavigateToReadRecord,
                            onReadTimeClick = onNavigateToReadRecordOverview,
                        )
                    }
                    if (showDailyGoal) {
                        if (hasStatRead || hasStatTime) {
                            HairlineRule(
                                progress = 0f,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        TodayGoalMeter(
                            todayReadTimeMillis = state.todayReadTimeMillis,
                            goalMinutes = state.dailyGoalMinutes,
                            onEditGoal = { onIntent(HomeIntent.ReadingGoalClick) },
                        )
                    }
                    if (showWeekly && state.weeklyReadTime.isNotEmpty()) {
                        // 今日目标块自带进度线，已经充当分隔；再画一条会出现双线。
                        if ((hasStatRead || hasStatTime) && !showDailyGoal) {
                            HairlineRule(
                                progress = 0f,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        WeeklyReadingChart(
                            data = state.weeklyReadTime,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (HomeDashboardSection.WebDavBackup in state.visibleSections) {
            WebDavBackupCard(
                latestBackup = state.latestBackup,
                isLoading = state.isBackupLoading,
                isLoadError = state.isBackupLoadError,
                isActionRunning = state.isBackupActionRunning,
                onBackup = { onIntent(HomeIntent.BackupClick) },
                onRestore = { onIntent(HomeIntent.RestoreClick) },
                onOpenSettings = { onIntent(HomeIntent.BackupSettingsClick) },
                onRetry = { onIntent(HomeIntent.RetryBackupInfo) },
            )
        }
    }
}

/**
 * 「今日头版」：最近在读的书，无图标的编辑排版块。
 * 书封与排版是主视觉；章内进度走细规则线。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun TodayFrontPage(
    book: HomeRecentBookUi?,
    onBookClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (book == null) {
            AppText(
                text = stringResource(R.string.home_no_recent_reading),
                style = LegadoTheme.typography.bodyMedium,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (book.bookUrl != null) {
                                    Modifier.clickable(
                                        role = Role.Button,
                                        onClick = onBookClick,
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(88.dp)
                                .aspectRatio(5f / 7f)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(12.dp),
                                    clip = false,
                                )
                                .clip(RoundedCornerShape(12.dp)),
                        ) {
                            BookshelfCover(
                                name = book.name,
                                author = book.author,
                                path = book.coverPath,
                                sourceOrigin = book.origin,
                                modifier = Modifier.fillMaxSize(),
                                coverModifier = Modifier.fillMaxSize(),
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                sharedCoverKey = book.bookUrl?.let { "home_recent_$it" },
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AppText(
                                text = book.name,
                                style = LegadoTheme.typography.headlineMediumEmphasized,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            AppText(
                                text = book.author,
                                style = LegadoTheme.typography.bodyMedium,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val chapterTitle = book.chapterTitle?.takeIf { it.isNotBlank() }
                            val chapterProgress = book.chapterProgress
                            if (chapterTitle != null || chapterProgress != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (chapterTitle != null) {
                                        AppText(
                                            text = chapterTitle,
                                            modifier = Modifier
                                                .weight(1f)
                                                .basicMarquee(),
                                            style = LegadoTheme.typography.bodySmall,
                                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip,
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                    chapterProgress?.let { progress ->
                                        val percent = remember(progress) {
                                            (progress * 100f)
                                                .roundToInt()
                                                .coerceIn(0, 100)
                                        }
                                        AppText(
                                            text = "$percent%",
                                            style = LegadoTheme.typography.labelLargeEmphasized,
                                            color = LegadoTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // 章内进度：顶部卡的进度条需要明确可读，比卡内分隔线粗一档。
                    book.chapterProgress?.let { progress ->
                        HairlineRule(
                            progress = progress,
                            thickness = 4.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
        }
    }
}

/** 今日目标：大号排版数字 + 全宽细规则线进度，行尾保留编辑入口。 */@Composable
private fun TodayGoalMeter(
    todayReadTimeMillis: Long,
    goalMinutes: Int,
    onEditGoal: () -> Unit,
) {
    val todayMinutes = (todayReadTimeMillis / 60_000L).toInt()
    val progress = (todayReadTimeMillis / 60_000f / goalMinutes)
        .coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppText(
            text = stringResource(R.string.home_today_reading_goal),
            style = LegadoTheme.typography.labelMedium,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row {
                AppText(
                    text = stringResource(
                        R.string.home_today_goal_value,
                        todayMinutes,
                        goalMinutes,
                    ),
                    style = LegadoTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alignBy(FirstBaseline),
                )
                AppText(
                    text = stringResource(R.string.home_minutes),
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    // 与大数字按首基线对齐，避免 Bottom 对齐让小字视觉下沉。
                    modifier = Modifier
                        .alignBy(FirstBaseline)
                        .padding(start = 6.dp),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            MediumTonalButton(
                onClick = onEditGoal,
                text = stringResource(R.string.home_set_goal),
            )
        }
        HairlineRule(
            progress = progress,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * 编辑风规则线：轨道为淡前景色，进度为主线色。
 * 默认 0.5dp 发丝线（分隔与细进度）；[thickness] 变粗时自动换成圆头进度，
 * 避免厚条出现生硬的方角。进度由伴随文本表达时不暴露进度条语义。
 */
@Composable
private fun HairlineRule(
    progress: Float,
    modifier: Modifier = Modifier,
    thickness: Dp = 0.5.dp,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "HairlineRuleProgress",
    )
    val progressColor = LegadoTheme.colorScheme.primary
    val trackColor = LegadoTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val isThick = thickness >= 2.dp

    Canvas(modifier = modifier.height(thickness)) {
        val barHeight = thickness.toPx()
        val y = (size.height - barHeight) / 2f
        val trackCorner = if (isThick) barHeight / 2f else 0f
        val centerY = size.height / 2f
        val progressWidth = size.width * animatedProgress

        if (isThick) {
            drawLine(
                color = trackColor,
                start = Offset(trackCorner, centerY),
                end = Offset(size.width - trackCorner, centerY),
                strokeWidth = barHeight,
                cap = StrokeCap.Round,
            )
        } else {
            drawRect(
                color = trackColor,
                topLeft = Offset(0f, y),
                size = Size(size.width, barHeight),
            )
        }

        if (progressWidth > 0f) {
            if (isThick) {
                // 圆头向外扩半个笔宽：线心从半径起、到 progressWidth - 半径止，
                // 视觉跨度才与轨道一致；不足一个笔宽时退化为圆点。
                val radius = barHeight / 2f
                if (progressWidth >= barHeight) {
                    drawLine(
                        color = progressColor,
                        start = Offset(radius, centerY),
                        end = Offset(progressWidth - radius, centerY),
                        strokeWidth = barHeight,
                        cap = StrokeCap.Round,
                    )
                } else {
                    drawCircle(
                        color = progressColor,
                        radius = progressWidth / 2f,
                        center = Offset(progressWidth / 2f, centerY),
                    )
                }
            } else {
                drawRect(
                    color = progressColor,
                    topLeft = Offset(0f, y),
                    size = Size(progressWidth, barHeight),
                )
            }
        }
    }
}

/** 统计以大号排版数字呈现，竖规则线分隔，不再套卡片。 */
@Composable
private fun EditorialStatsRow(
    readBooks: Int?,
    readHours: String?,
    booksUnit: String,
    hoursUnit: String,
    booksLabel: String,
    hoursLabel: String,
    onReadBooksClick: () -> Unit,
    onReadTimeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth()) {
        readBooks?.let { books ->
            StatSlot(
                value = books.toString(),
                unit = booksUnit,
                label = booksLabel,
                onClick = onReadBooksClick,
                modifier = Modifier.weight(1f),
            )
        }
        if (readBooks != null && readHours != null) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .width(0.5.dp)
                    .height(32.dp)
                    .background(LegadoTheme.colorScheme.outlineVariant),
            )
        }
        readHours?.let { hours ->
            StatSlot(
                value = hours,
                unit = hoursUnit,
                label = hoursLabel,
                onClick = onReadTimeClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatSlot(
    value: String,
    unit: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // label 统一放在数值上方（用户指定），数字与单位按首基线对齐。
        AppText(
            text = label,
            style = LegadoTheme.typography.labelMedium,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
        )
        Row {
            AppText(
                text = value,
                style = LegadoTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.alignBy(FirstBaseline),
            )
            AppText(
                text = unit,
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                // 与大数字按首基线对齐，避免 Bottom 对齐让小字视觉下沉。
                modifier = Modifier
                    .alignBy(FirstBaseline)
                    .padding(start = 4.dp),
            )
        }
    }
}

/** 最近 7 天阅读迷你柱状图：无 Y 轴，主色柱 + 星期标签，进度语义由图注与柱高表达。 */
@Composable
private fun WeeklyReadingChart(
    data: List<HomeDailyReadTime>,
    modifier: Modifier = Modifier,
) {
    val maxMillis = remember(data) {
        data.maxOfOrNull { it.readTimeMillis }?.coerceAtLeast(1L) ?: 1L
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppText(
            text = stringResource(R.string.home_last_7_days),
            style = LegadoTheme.typography.labelMedium,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            data.forEach { day ->
                val date = remember(day.epochDay) { LocalDate.ofEpochDay(day.epochDay) }
                val heightFactor = (day.readTimeMillis.toFloat() / maxMillis)
                    .coerceIn(0.02f, 1f)
                val animatedFactor by animateFloatAsState(
                    targetValue = heightFactor,
                    label = "WeeklyBarHeight",
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animatedFactor)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(
                                    if (day.readTimeMillis > 0) {
                                        LegadoTheme.colorScheme.primary
                                    } else {
                                        LegadoTheme.colorScheme.surfaceVariant
                                    }
                                ),
                        )
                    }
                    AppText(
                        text = date.dayOfWeek.getDisplayName(
                            java.time.format.TextStyle.NARROW,
                            Locale.getDefault(),
                        ),
                        style = LegadoTheme.typography.labelSmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentBooksRow(
    books: List<HomeRecentBookUi>,
    onBookClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppText(
            text = stringResource(R.string.home_recent_books),
            style = LegadoTheme.typography.labelMedium,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(books, key = { index, book -> "${book.bookUrl}_$index" }) { index, book ->
                RecentHistoryBookCard(
                    book = book,
                    onClick = { book.bookUrl?.let(onBookClick) },
                )
            }
        }
    }
}

@Composable
private fun RecentHistoryBookCard(
    book: HomeRecentBookUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(60.dp)
            .aspectRatio(5f / 7f)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = bookAccessibilityLabel(book.name, book.author)
                role = Role.Button
            },
    ) {
        BookshelfCover(
            name = book.name,
            author = book.author,
            path = book.coverPath,
            sourceOrigin = book.origin,
            modifier = Modifier.fillMaxSize(),
            coverModifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun WebDavBackupCard(
    latestBackup: HomeBackupUi?,
    isLoading: Boolean,
    isLoadError: Boolean,
    isActionRunning: Boolean,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
) {
    val lastBackupText = when {
        isLoading -> stringResource(R.string.home_loading_webdav_backup)
        latestBackup != null -> {
            val date = remember(latestBackup.lastModify) {
                DateFormat.getDateTimeInstance(
                    DateFormat.MEDIUM,
                    DateFormat.SHORT,
                ).format(Date(latestBackup.lastModify))
            }
            stringResource(R.string.home_latest_backup_value, date)
        }

        isLoadError -> stringResource(R.string.home_webdav_backup_load_error)
        else -> stringResource(R.string.home_no_webdav_backup)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = stringResource(R.string.home_webdav_backup),
                        style = LegadoTheme.typography.titleSmallEmphasized,
                    )
                    AppText(
                        text = lastBackupText,
                        style = LegadoTheme.typography.bodySmall,
                        color = if (isLoadError) {
                            LegadoTheme.colorScheme.error
                        } else {
                            LegadoTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (isLoading || isActionRunning) {
                    AppContainedLoadingIndicator(
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isLoadError && !isLoading) {
                SmallTonalButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onRetry,
                    text = stringResource(R.string.retry),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallTonalButton(
                        modifier = Modifier.weight(1f),
                        onClick = onBackup,
                        enabled = !isActionRunning,
                        text = stringResource(R.string.backup),
                    )
                    SmallTonalButton(
                        modifier = Modifier.weight(1f),
                        onClick = onRestore,
                        enabled = !isActionRunning,
                        text = stringResource(R.string.restore),
                    )
                    SmallTonalButton(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSettings,
                        enabled = !isActionRunning,
                        text = stringResource(R.string.setting),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeDashboardSettingsSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    visibleSections: Set<HomeDashboardSection>,
    onSectionVisibilityChanged: (HomeDashboardSection, Boolean) -> Unit,
) {
    if (!show) return
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (section in HomeDashboardSection.entries) {
                TinySwitchSettingItem(
                    title = stringResource(section.labelRes()),
                    checked = section in visibleSections,
                    onCheckedChange = { visible ->
                        onSectionVisibilityChanged(section, visible)
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeDialogs(
    dialog: HomeDialog?,
    onIntent: (HomeIntent) -> Unit,
) {
    val goalDialog = dialog as? HomeDialog.SetReadingGoal
    var goalInput by remember(goalDialog?.currentMinutes) {
        mutableStateOf(goalDialog?.currentMinutes?.toString().orEmpty())
    }
    val goalMinutes = goalInput.toIntOrNull()
    val isGoalValid = goalMinutes != null &&
            goalMinutes in 1..MAX_DAILY_READING_GOAL_MINUTES

    AppAlertDialog(
        show = goalDialog != null,
        onDismissRequest = { onIntent(HomeIntent.DismissDialog) },
        title = stringResource(R.string.home_set_reading_goal),
        content = {
            OutlinedTextField(
                value = goalInput,
                onValueChange = { value ->
                    goalInput = value.filter(Char::isDigit)
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    AppText(stringResource(R.string.home_goal_minutes_label))
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmText = stringResource(R.string.ok),
        onConfirm = if (isGoalValid) {
            {
                onIntent(HomeIntent.UpdateReadingGoal(goalMinutes))
            }
        } else {
            null
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(HomeIntent.DismissDialog) },
    )

    val restoreDialog = dialog as? HomeDialog.ConfirmRestore
    AppAlertDialog(
        show = restoreDialog != null,
        onDismissRequest = { onIntent(HomeIntent.DismissDialog) },
        title = stringResource(R.string.restore_confirmation),
        text = restoreDialog?.let {
            stringResource(R.string.home_webdav_restore_confirmation, it.backupName)
        },
        confirmText = stringResource(R.string.ok),
        onConfirm = { onIntent(HomeIntent.ConfirmRestore) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(HomeIntent.DismissDialog) },
    )
}

@Composable
private fun HomeSheets(
    sheet: HomeSheet?,
    visibleSections: Set<HomeDashboardSection>,
    onIntent: (HomeIntent) -> Unit,
) {
    HomeDashboardSettingsSheet(
        show = sheet is HomeSheet.DashboardSettings,
        onDismissRequest = { onIntent(HomeIntent.DismissSheet) },
        visibleSections = visibleSections,
        onSectionVisibilityChanged = { section, visible ->
            onIntent(HomeIntent.SetSectionVisible(section, visible))
        },
    )
    BackupOptionSheet(
        show = sheet is HomeSheet.BackupOptions,
        onDismissRequest = { onIntent(HomeIntent.DismissSheet) },
        onBackupToLocal = {
            onIntent(
                HomeIntent.BackupDestinationSelected(HomeBackupDestination.Local)
            )
        },
        onBackupToNetwork = {
            onIntent(
                HomeIntent.BackupDestinationSelected(HomeBackupDestination.WebDav)
            )
        },
        onBackupToLocalAndNetwork = {
            onIntent(
                HomeIntent.BackupDestinationSelected(HomeBackupDestination.LocalAndWebDav)
            )
        },
    )
    RestoreOptionSheet(
        show = sheet is HomeSheet.RestoreOptions,
        onDismissRequest = { onIntent(HomeIntent.DismissSheet) },
        onRestoreFromLocal = { onIntent(HomeIntent.RestoreFromLocal) },
        onRestoreFromNetwork = { onIntent(HomeIntent.RestoreFromNetwork) },
    )
}

@Composable
private fun AppModalBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = title,
    ) {
        content()
    }
}

@StringRes
private fun HomeDashboardSection.labelRes(): Int = when (this) {
    HomeDashboardSection.RecentBook -> R.string.home_recent_reading
    HomeDashboardSection.TotalReadBooks -> R.string.home_total_read_books
    HomeDashboardSection.TotalReadTime -> R.string.home_total_reading_time
    HomeDashboardSection.RecentBooks -> R.string.home_recent_books
    HomeDashboardSection.DailyGoal -> R.string.home_today_reading_goal
    HomeDashboardSection.WeeklyReading -> R.string.home_last_7_days
    HomeDashboardSection.WebDavBackup -> R.string.home_webdav_backup
    HomeDashboardSection.DimensionalBookshelf -> R.string.dimensional_bookshelf
}

private fun bookAccessibilityLabel(
    name: String,
    author: String,
): String {
    return if (author.isBlank()) name else "$name, $author"
}
