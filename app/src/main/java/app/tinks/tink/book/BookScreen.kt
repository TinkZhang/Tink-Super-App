package app.tinks.tink.book

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.drawToBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import app.tinks.tink.R
import app.tinks.tink.time.TimeEntry
import app.tinks.tink.ui.components.YearContributionGraph
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.Year
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun BookScreen(
    viewModel: BookViewModel,
    onOpenDrawer: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onScreenEntered() }
    BookScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onOpenDrawer = onOpenDrawer,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookScreen(
    state: BookUiState,
    onEvent: (BookEvent) -> Unit = {},
    onOpenDrawer: () -> Unit = {},
) {
    val navigationBackStack = state.navigationBackStack()
    val currentScreen = navigationBackStack.last()
    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            when (currentScreen) {
                BooksScreenState.Home -> HomeSearchBar(onEvent, onOpenDrawer)
                BooksScreenState.Search -> ActiveBookSearchBar(state, onEvent)
                is BooksScreenState.Detail -> Unit
                else -> BooksTopBar(
                    screen = currentScreen,
                    selectedArchiveStatus = state.selectedArchiveStatus,
                    onOpenDrawer = onOpenDrawer,
                    onBack = { onEvent(BookEvent.NavigateBack) },
                    onSearch = { onEvent(BookEvent.OpenSearch) },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(Modifier.fillMaxSize()) {
                ReadKeeperNavDisplay(
                    backStack = navigationBackStack,
                    state = state,
                    onEvent = onEvent,
                    modifier = Modifier.fillMaxSize(),
                )
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}

private fun BookUiState.navigationBackStack(): List<BooksScreenState> =
    when {
        navigationStack.isEmpty() -> listOf(screen)
        navigationStack.last() == screen -> navigationStack
        else -> navigationStack + screen
    }

private fun BookState.listTitle(selectedArchiveStatus: ArchiveStatus?): String =
    if (this == BookState.Archived) {
        when (selectedArchiveStatus) {
            ArchiveStatus.Done -> "Done"
            ArchiveStatus.Abandon, null -> "Abandoned"
        }
    } else {
        label
    }

@Composable
private fun ReadKeeperNavDisplay(
    backStack: List<BooksScreenState>,
    state: BookUiState,
    onEvent: (BookEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestState by rememberUpdatedState(state)
    val latestOnEvent by rememberUpdatedState(onEvent)
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { latestOnEvent(BookEvent.NavigateBack) },
    ) { screen ->
        NavEntry(screen) {
            ReadKeeperDestination(
                screen = screen,
                state = latestState,
                onEvent = latestOnEvent,
            )
        }
    }
}

@Composable
private fun ReadKeeperDestination(
    screen: BooksScreenState,
    state: BookUiState,
    onEvent: (BookEvent) -> Unit,
) {
    when (screen) {
        BooksScreenState.Home -> BooksHome(state, onEvent)
        is BooksScreenState.List -> BookList(
            state = screen.state,
            books = when (screen.state) {
                BookState.Reading -> state.readingBooks
                BookState.Wish -> state.wishlistBooks
                BookState.Archived -> state.archivedBooks.filterByStatus(
                    state.selectedArchiveStatus ?: ArchiveStatus.Abandon
                )
            },
            categories = state.categories,
            selectedCategory = state.selectedCategory,
            readingTimeEntries = state.readingTimeEntries,
            emptyText = "No ${screen.state.listTitle(state.selectedArchiveStatus).lowercase()} books",
            onCategorySelected = { onEvent(BookEvent.SelectCategory(it)) },
            onEvent = onEvent,
        )
        BooksScreenState.Search -> BookSearch(state, onEvent)
        is BooksScreenState.SearchResults -> BookSearch(state, onEvent)
        BooksScreenState.YearlySummary -> YearlySummaryScreen(state, onEvent)
        BooksScreenState.SummaryImage -> SummaryImageScreen(state, onEvent)
        is BooksScreenState.Detail -> BookDetail(
            book = state.selectedBook,
            notes = state.notes,
            categories = state.categories,
            readingTimeEntries = state.readingTimeEntries,
            onEvent = onEvent,
        )
        is BooksScreenState.Notes -> NotesList(state.notes, state.selectedBook, onEvent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BooksTopBar(
    screen: BooksScreenState,
    selectedArchiveStatus: ArchiveStatus?,
    onOpenDrawer: () -> Unit,
    onBack: () -> Unit,
    onSearch: () -> Unit,
) {
    val title = when (screen) {
        BooksScreenState.Home -> "ReadKeeper"
        BooksScreenState.Search -> "Find a book"
        is BooksScreenState.SearchResults -> "Search results"
        is BooksScreenState.List -> screen.state.listTitle(selectedArchiveStatus)
        BooksScreenState.YearlySummary -> "Reading summary"
        BooksScreenState.SummaryImage -> "Share image"
        is BooksScreenState.Detail -> "Book details"
        is BooksScreenState.Notes -> "Reading notes"
    }
    TopAppBar(
        title = { Text(title) },
        windowInsets = WindowInsets(0.dp),
        navigationIcon = {
            if (screen == BooksScreenState.Home) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("book_menu_button"),
                ) {
                    Icon(Icons.Filled.Menu, contentDescription = "打开抽屉")
                }
            } else {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("book_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回上级")
                }
            }
        },
        actions = {
            if (screen is BooksScreenState.List || screen is BooksScreenState.SearchResults) {
                IconButton(onClick = onSearch) {
                    Icon(Icons.Filled.Search, contentDescription = "Search books")
                }
            }
        },
    )
}

@Composable
private fun BooksHome(
    state: BookUiState,
    onEvent: (BookEvent) -> Unit,
) {
    var progressBook by remember { mutableStateOf<Book?>(null) }
    val abandonedCount = state.archivedBooks.count { it.archiveStatus == ArchiveStatus.Abandon }
    val doneCount = state.archivedBooks.count { it.archiveStatus == ArchiveStatus.Done }
    val continueBooks = state.readingBooks.take(5)

    progressBook?.let { book ->
        ProgressTimeDialog(
            book = book,
            readingTimeEntries = state.readingTimeEntries,
            onDismiss = { progressBook = null },
            onSave = { event ->
                onEvent(event)
                progressBook = null
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("book_home_content"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.readingBooks.isEmpty()) {
            item {
                CurrentReadingCard(null, onEvent)
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SummaryBadgeButton(
                    "Reading",
                    state.readingBooks.size,
                    Icons.Filled.Bookmark,
                    containerColor = ReadKeeperYellow,
                    contentColor = ReadKeeperOnYellow,
                    modifier = Modifier.weight(1f),
                ) {
                    onEvent(BookEvent.OpenList(BookState.Reading))
                }
                SummaryBadgeButton(
                    "Wishlist",
                    state.wishlistBooks.size,
                    Icons.Filled.Favorite,
                    containerColor = ReadKeeperRed,
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f),
                ) {
                    onEvent(BookEvent.OpenList(BookState.Wish))
                }
                SummaryBadgeButton(
                    "Abandoned",
                    abandonedCount,
                    Icons.Filled.Archive,
                    containerColor = ReadKeeperBlue,
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f),
                ) {
                    onEvent(BookEvent.OpenArchivedStatus(ArchiveStatus.Abandon))
                }
                SummaryBadgeButton(
                    "Done",
                    doneCount,
                    Icons.Outlined.CheckCircle,
                    containerColor = ReadKeeperGreen,
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f),
                ) {
                    onEvent(BookEvent.OpenArchivedStatus(ArchiveStatus.Done))
                }
            }
        }
        if (continueBooks.isNotEmpty()) {
            item {
                SectionHeader(title = "Continue reading", action = "All") {
                    onEvent(BookEvent.OpenList(BookState.Reading))
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (book in continueBooks) {
                        key(book.id) {
                            ContinueReadingRow(
                                book = book,
                                onOpen = { onEvent(BookEvent.OpenDetail(book.id)) },
                                onUpdateProgress = { progressBook = book },
                            )
                        }
                    }
                }
            }
        }
        item {
            ReadingContributionCard(
                year = Year.now().value,
                markedDates = state.readingRecordDates,
            )
        }
        item {
            YearlySummaryEntry(state.currentYearlySummary()) {
                onEvent(BookEvent.OpenYearlySummary)
            }
        }
    }
}

@Composable
private fun ContinueReadingRow(
    book: Book,
    onOpen: () -> Unit,
    onUpdateProgress: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f)
                    .clickable(onClick = onOpen)
                    .testTag("book_item_${book.id}")
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookCover(book.coverUrl, book.title, Modifier.width(38.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        book.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ProgressLine(book)
                }
            }
            IconButton(
                onClick = onUpdateProgress,
                modifier = Modifier.size(48.dp).testTag("book_quick_progress_${book.id}"),
            ) {
                Box(
                    modifier = Modifier.size(32.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_reading_progress),
                        contentDescription = "Update progress for ${book.title}",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingContributionCard(
    year: Int,
    markedDates: Set<LocalDate>,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("book_reading_contribution"),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Reading records",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "$year · ${markedDates.size.contributionDayText()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            YearContributionGraph(
                year = year,
                markedDates = markedDates,
                markedColor = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun Int.contributionDayText(): String =
    if (this == 1) "1 day" else "$this days"

private data class ReadingProgressLogDraft(
    val startTime: Instant,
    val startProgressLabel: String,
)

@Composable
private fun SectionHeader(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (action != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(action)
            }
        }
    }
}

@Composable
private fun YearlySummaryEntry(
    summary: YearlyReadingSummary,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("book_yearly_summary"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.LibraryBooks,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(32.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Yearly ReadKeeper summary", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${summary.year} · ${summary.bookCount} books · ${summary.pageCount} pages",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeSearchBar(
    onEvent: (BookEvent) -> Unit,
    onOpenDrawer: () -> Unit,
) {
    SearchBar(
        inputField = {
            SearchBarDefaults.InputField(
                query = "",
                onQueryChange = {
                    onEvent(BookEvent.OpenSearch)
                    onEvent(BookEvent.SearchKeywordChanged(it))
                },
                onSearch = { onEvent(BookEvent.OpenSearch) },
                expanded = false,
                onExpandedChange = { if (it) onEvent(BookEvent.OpenSearch) },
                placeholder = { Text("Search books") },
                leadingIcon = {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("book_menu_button"),
                    ) {
                        Icon(Icons.Filled.Menu, contentDescription = "打开抽屉")
                    }
                },
            )
        },
        expanded = false,
        onExpandedChange = { if (it) onEvent(BookEvent.OpenSearch) },
        windowInsets = WindowInsets(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("book_search_entry"),
    ) {}
}

@Composable
private fun CurrentReadingCard(
    book: Book?,
    onEvent: (BookEvent) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("book_current_reading"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        if (book == null) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("No active reading book", style = MaterialTheme.typography.titleLarge)
                Button(onClick = { onEvent(BookEvent.OpenSearch) }) {
                    Icon(Icons.Filled.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Find a book")
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEvent(BookEvent.OpenDetail(book.id)) }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BookCover(book.coverUrl, book.title, Modifier.width(88.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        book.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(book.author.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    ProgressLine(book)
                    FilledTonalButton(onClick = { onEvent(BookEvent.OpenNotes(book.id)) }) {
                        Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Notes")
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBadgeButton(
    label: String,
    count: Int,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier.height(88.dp),
        contentAlignment = Alignment.Center,
    ) {
        BadgedBox(
            badge = {
                Badge {
                    Text(count.badgeText())
                }
            },
        ) {
            FilledTonalIconButton(
                onClick = onClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                ),
                modifier = Modifier
                    .size(72.dp)
                    .testTag("book_list_${label.lowercase()}"),
            ) {
                Icon(
                    icon,
                    contentDescription = "$label ${count.badgeText()}",
                    modifier = Modifier.size(36.dp),
                )
            }
        }
    }
}

private fun Int.badgeText(): String = if (this > 99) "99+" else toString()

@Composable
private fun BookList(
    state: BookState,
    books: List<Book>,
    @Suppress("UNUSED_PARAMETER") categories: List<String>,
    selectedCategory: String?,
    readingTimeEntries: List<app.tinks.tink.time.TimeEntry> = emptyList(),
    emptyText: String,
    onCategorySelected: (String?) -> Unit,
    onEvent: (BookEvent) -> Unit,
) {
    val localCategories = remember(books) {
        books.mapNotNull { it.category?.trim()?.takeIf { c -> c.isNotEmpty() } }
            .distinct()
            .sorted()
    }
    val activeCategory = selectedCategory?.takeIf { it in localCategories }
    val filteredBooks = remember(books, activeCategory) {
        if (activeCategory == null) books
        else books.filter { it.category?.trim() == activeCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("book_list_content"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            BookCategoryFilters(
                categories = localCategories,
                selectedCategory = activeCategory,
                allLabel = if (state == BookState.Archived) "All categories" else "All",
                onCategorySelected = onCategorySelected,
            )
        }
        if (filteredBooks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        emptyText,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        items(filteredBooks, key = { it.id }) { book ->
            BookListCard(book, onEvent, readingTimeEntries)
        }
    }
}

@Composable
private fun BookCategoryFilters(
    categories: List<String>,
    selectedCategory: String?,
    allLabel: String = "All",
    onCategorySelected: (String?) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text(allLabel) },
                modifier = Modifier.testTag("book_category_all"),
            )
        }
        items(categories, key = { it }) { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(category) },
                modifier = Modifier.testTag("book_category_$category"),
            )
        }
    }
}

@Composable
internal fun BookListCard(
    book: Book,
    onEvent: (BookEvent) -> Unit,
    readingTimeEntries: List<app.tinks.tink.time.TimeEntry> = emptyList(),
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEvent(BookEvent.OpenDetail(book.id)) }
            .testTag("book_item_${book.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCover(
                url = book.coverUrl,
                title = book.title,
                modifier = Modifier.width(86.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 126.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    book.author ?: book.publisher.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                when (book.state) {
                    BookState.Reading -> ReadingListCardInfo(book)
                    BookState.Wish -> WishlistCardInfo(book, onEvent)
                    BookState.Archived -> ArchivedListCardInfo(book, readingTimeEntries)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.ReadingListCardInfo(book: Book) {
    BookMetadataRow(book.rating, book.pages, book.publishYear)
    book.platform?.takeIf { it.isNotBlank() }?.let { platform ->
        PlatformIconBadge(platform)
    }
    Spacer(Modifier.weight(1f))
    ProgressLine(book)
}

@Composable
private fun ColumnScope.WishlistCardInfo(
    book: Book,
    onEvent: (BookEvent) -> Unit,
) {
    BookMetadataRow(book.rating, book.pages, book.publishYear)
    book.platform?.takeIf { it.isNotBlank() }?.let { platform ->
        PlatformIconBadge(platform)
    }
    Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            book.category?.takeIf { it.isNotBlank() }?.let { cat ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } ?: Spacer(Modifier.width(1.dp))
            FilledTonalButton(
                onClick = { onEvent(BookEvent.MoveToReading(book)) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(30.dp)
                    .testTag("book_move_to_reading_${book.id}"),
            ) {
                Icon(
                    Icons.Outlined.BookmarkAdd,
                    contentDescription = "Move to reading",
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("Start", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
}

@Composable
private fun ColumnScope.ArchivedListCardInfo(
    book: Book,
    readingTimeEntries: List<app.tinks.tink.time.TimeEntry> = emptyList(),
) {
    BookMetadataRow(book.rating, book.pages, book.publishYear)
    book.platform?.takeIf { it.isNotBlank() }?.let { platform ->
        PlatformIconBadge(platform)
    }
    Spacer(Modifier.weight(1f))
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 2.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val status = book.archiveStatus
            Icon(
                archiveStatusIcon(status),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = archiveStatusColor(status),
            )
            Text(
                listOfNotNull(status?.label ?: "Abandoned", book.archivedDate).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = archiveStatusColor(status),
            )
        }
        if (book.archiveStatus == ArchiveStatus.Done) {
            val durationText = book.readingDurationLabel(readingTimeEntries)
            val isZero = durationText == "0.0 h"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = if (isZero) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
                Text(
                    text = durationText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isZero) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (isZero) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        } else {
            Text(
                book.archiveProgressLabel(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BookSearch(
    state: BookUiState,
    onEvent: (BookEvent) -> Unit,
) {
    val isResultPage = state.screen is BooksScreenState.SearchResults
    val context = LocalContext.current
    LaunchedEffect(state.searchErrorMessage) {
        state.searchErrorMessage?.takeIf { isResultPage }?.let { message ->
            Toast.makeText(context, "Book search failed: $message", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(state.toastId) {
        state.toastMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when {
            isResultPage && state.searchResults.isNotEmpty() -> {
                items(state.searchResults) { draft ->
                    BookSearchResultCard(
                        draft = draft,
                        isWishlistChecked = draft.searchResultKey() in state.wishlistSearchResultKeys,
                        isReadingChecked = draft.searchResultKey() in state.readingSearchResultKeys,
                        onEvent = onEvent,
                    )
                }
            }
            isResultPage && state.searchErrorMessage != null -> {
                item {
                    SearchStateMessage(
                        title = "Search failed",
                        message = state.searchErrorMessage,
                    )
                }
            }
            isResultPage && !state.isLoading -> {
                item {
                    SearchStateMessage(
                        title = "No books found",
                        message = "Try a different title, author, or ISBN.",
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchStateMessage(
    title: String,
    message: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 32.dp)
            .testTag("book_search_state_message"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveBookSearchBar(
    state: BookUiState,
    onEvent: (BookEvent) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    SearchBar(
        inputField = {
            SearchBarDefaults.InputField(
                query = state.searchKeyword,
                onQueryChange = { onEvent(BookEvent.SearchKeywordChanged(it)) },
                onSearch = { onEvent(BookEvent.SubmitSearch) },
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .testTag("book_search_input"),
                expanded = false,
                onExpandedChange = {},
                placeholder = { Text("Title, author, or ISBN") },
                leadingIcon = {
                    IconButton(
                        onClick = { onEvent(BookEvent.NavigateBack) },
                        modifier = Modifier.testTag("book_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回上级")
                    }
                },
                trailingIcon = {
                    IconButton(onClick = { onEvent(BookEvent.SubmitSearch) }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search books")
                    }
                },
            )
        },
        expanded = false,
        onExpandedChange = {},
        windowInsets = WindowInsets(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("book_search_field"),
    ) {}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BookSearchResultCard(
    draft: BookDraft,
    isWishlistChecked: Boolean = false,
    isReadingChecked: Boolean = false,
    onEvent: (BookEvent) -> Unit,
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = { context.copyBookTitleAndOpenZlib(draft.title) },
            )
            .testTag("book_search_result_item"),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BookCover(draft.coverUrl, draft.title, Modifier.width(88.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(130.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    draft.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    draft.author ?: draft.publisher.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BookMetadataRow(draft.rating, draft.pages, draft.publishYear)
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SearchResultToggleButton(
                        checked = isWishlistChecked,
                        checkedColor = ReadKeeperRed,
                        uncheckedColor = ReadKeeperRed,
                        checkedIcon = Icons.Filled.Favorite,
                        uncheckedIcon = Icons.Outlined.FavoriteBorder,
                        checkedContentDescription = "Added to wishlist",
                        uncheckedContentDescription = "Add to wishlist",
                        modifier = Modifier.testTag("book_add_wishlist"),
                    ) {
                        onEvent(
                            if (isWishlistChecked) {
                                BookEvent.UncheckDraftWishlist(draft)
                            } else {
                                BookEvent.AddDraftToWishlist(draft)
                            }
                        )
                    }
                    SearchResultToggleButton(
                        checked = isReadingChecked,
                        checkedColor = ReadKeeperYellow,
                        uncheckedColor = ReadKeeperYellow,
                        checkedIcon = Icons.Filled.Bookmark,
                        uncheckedIcon = Icons.Outlined.BookmarkAdd,
                        checkedContentDescription = "Added to reading",
                        uncheckedContentDescription = "Add to reading",
                        modifier = Modifier.testTag("book_add_reading"),
                    ) {
                        onEvent(
                            if (isReadingChecked) {
                                BookEvent.UncheckDraftReading(draft)
                            } else {
                                BookEvent.AddDraftToReading(draft)
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun Context.copyBookTitleAndOpenZlib(title: String) {
    getSystemService(ClipboardManager::class.java)
        .setPrimaryClip(ClipData.newPlainText("Book title", title))

    val launchIntent = packageManager.getLaunchIntentForPackage(ZLIB_PACKAGE_NAME)
    if (launchIntent == null) {
        Toast.makeText(this, "Unable to open Z-Library app", Toast.LENGTH_SHORT).show()
        return
    }

    startActivity(launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
private fun SearchResultToggleButton(
    checked: Boolean,
    checkedColor: Color,
    uncheckedColor: Color,
    checkedIcon: ImageVector,
    uncheckedIcon: ImageVector,
    checkedContentDescription: String,
    uncheckedContentDescription: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (checked) checkedColor else uncheckedColor.copy(alpha = 0.14f),
            contentColor = if (checked) {
                if (checkedColor == ReadKeeperYellow) ReadKeeperOnYellow else Color.White
            } else {
                uncheckedColor
            },
        ),
        modifier = modifier,
    ) {
        Icon(
            imageVector = if (checked) checkedIcon else uncheckedIcon,
            contentDescription = if (checked) checkedContentDescription else uncheckedContentDescription,
        )
    }
}

@Composable
private fun YearlySummaryScreen(
    state: BookUiState,
    onEvent: (BookEvent) -> Unit,
) {
    val years = state.summaryYears()
    val summary = state.currentYearlySummary()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("book_yearly_summary_content"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            YearSelector(
                year = summary.year,
                years = years,
                onYearSelected = { onEvent(BookEvent.SelectSummaryYear(it)) },
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryMetricCard("Books", summary.bookCount.toString(), Modifier.weight(1f))
                SummaryMetricCard("Pages", summary.pageCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onEvent(BookEvent.OpenSummaryImage) },
                    enabled = summary.books.isNotEmpty(),
                    modifier = Modifier.testTag("book_yearly_summary_save"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Create image")
                }
                FilledTonalButton(
                    onClick = { onEvent(BookEvent.OpenSummaryImage) },
                    enabled = summary.books.isNotEmpty(),
                    modifier = Modifier.testTag("book_yearly_summary_share"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
        if (summary.books.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Text(
                        "No finished books for ${summary.year}.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        } else {
            item {
                Text("Book covers", style = MaterialTheme.typography.titleMedium)
            }
            items(summary.books.chunked(3)) { rowBooks ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowBooks.forEach { book ->
                        BookCover(
                            url = book.coverUrl,
                            title = book.title,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - rowBooks.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            item {
                SummaryBookList(summary.books)
            }
        }
    }
}

@Composable
private fun SummaryImageScreen(
    state: BookUiState,
    onEvent: (BookEvent) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val summary = state.currentYearlySummary()
    var posterBounds by remember { mutableStateOf<IntRect?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("book_summary_image_content"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            BookSummaryPoster(
                summary = summary,
                modifier = Modifier.onGloballyPositioned { coordinates ->
                    val position = coordinates.positionInRoot()
                    posterBounds = IntRect(
                        left = position.x.roundToInt(),
                        top = position.y.roundToInt(),
                        right = position.x.roundToInt() + coordinates.size.width,
                        bottom = position.y.roundToInt() + coordinates.size.height,
                    )
                },
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val bitmap = captureBookSummaryBitmap(view, posterBounds)
                        if (bitmap == null) {
                            Toast.makeText(context, "Image is not ready yet", Toast.LENGTH_SHORT)
                                .show()
                        } else {
                            saveBookSummaryImage(context, bitmap, summary.year)
                        }
                    },
                    enabled = summary.books.isNotEmpty(),
                    modifier = Modifier.testTag("book_save_summary_image"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save image")
                }
                FilledTonalButton(
                    onClick = {
                        val bitmap = captureBookSummaryBitmap(view, posterBounds)
                        if (bitmap == null) {
                            Toast.makeText(context, "Image is not ready yet", Toast.LENGTH_SHORT)
                                .show()
                        } else {
                            shareBookSummaryImage(context, bitmap, summary.year)
                        }
                    },
                    enabled = summary.books.isNotEmpty(),
                    modifier = Modifier.testTag("book_share_summary_image"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

@Composable
private fun YearSelector(
    year: Int,
    years: List<Int>,
    onYearSelected: (Int) -> Unit,
) {
    val index = years.indexOf(year).takeIf { it >= 0 } ?: 0
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = { years.getOrNull(index + 1)?.let(onYearSelected) },
                enabled = years.getOrNull(index + 1) != null,
            ) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Previous year")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    year.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text("Reading summary", style = MaterialTheme.typography.labelLarge)
            }
            IconButton(
                onClick = { years.getOrNull(index - 1)?.let(onYearSelected) },
                enabled = years.getOrNull(index - 1) != null,
            ) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Next year")
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(8.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BookSummaryPoster(
    summary: YearlyReadingSummary,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_readkeeperlogo),
                    contentDescription = "ReadKeeper",
                    modifier = Modifier.size(44.dp),
                    tint = Color.Unspecified,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "ReadKeeper",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        summary.year.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${summary.bookCount} books finished · ${summary.pageCount} pages",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            if (summary.books.isEmpty()) {
                Text("No finished books yet.", style = MaterialTheme.typography.bodyLarge)
            } else {
                SummaryPosterCoverGrid(summary.books)
                SummaryBookList(summary.books, containerColor = Color.Transparent)
            }
        }
    }
}

@Composable
private fun SummaryPosterCoverGrid(books: List<Book>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        books.take(12).chunked(4).forEach { rowBooks ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowBooks.forEach { book ->
                    BookCover(
                        url = book.coverUrl,
                        title = book.title,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(4 - rowBooks.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SummaryBookList(
    books: List<Book>,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(8.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Book list", style = MaterialTheme.typography.titleMedium)
            books.forEach { book ->
                SummaryBookRow(book)
            }
        }
    }
}

@Composable
private fun SummaryBookRow(book: Book) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                book.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${book.summaryStartDate()} - ${book.summaryEndDate()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            book.pages?.let { "$it pages" } ?: "-- pages",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        book.platform?.takeIf { it.isNotBlank() }?.let {
            PlatformIconBadge(it)
        }
    }
}

private data class YearlyReadingSummary(
    val year: Int,
    val books: List<Book>,
) {
    val bookCount: Int = books.size
    val pageCount: Int = books.sumOf { it.pages ?: it.currentPage ?: 0 }
}

private fun BookUiState.summaryYears(): List<Int> {
    val years = archivedBooks
        .filter { it.archiveStatus == ArchiveStatus.Done }
        .mapNotNull { it.summaryYear() }
        .distinct()
        .sortedDescending()
    return years.ifEmpty { listOf(Year.now().value) }
}

private fun BookUiState.currentYearlySummary(): YearlyReadingSummary {
    val years = summaryYears()
    val year = selectedSummaryYear?.takeIf { it in years } ?: years.first()
    val books = archivedBooks
        .filter { it.archiveStatus == ArchiveStatus.Done && it.summaryYear() == year }
        .sortedBy { it.archivedDate.orEmpty() }
    return YearlyReadingSummary(year = year, books = books)
}

private fun List<Book>.filterByStatus(status: ArchiveStatus?): List<Book> =
    status?.let { selected -> filter { it.archiveStatus == selected } } ?: this

private fun Book.summaryYear(): Int? = archivedDate?.take(4)?.toIntOrNull()

private fun Book.summaryStartDate(): String =
    createdAt?.take(10)?.takeIf { it.isNotBlank() } ?: "Start --"

private fun Book.summaryEndDate(): String = archivedDate?.takeIf { it.isNotBlank() } ?: "End --"

private fun Book.archiveProgressLabel(): String =
    category?.takeIf { it.isNotBlank() }
        ?: pageProgressLabel()
        ?: progressPercentageForDisplay()?.let { "${it.toInt()}%" }
        ?: ""

private fun Book.readingDurationLabel(
    readingTimeEntries: List<app.tinks.tink.time.TimeEntry> = emptyList(),
): String {
    val estimatedMinutes = estimateMinutesFromTimeEntries(readingTimeEntries) ?: readingDurationMinutes
    return String.format(Locale.US, "%.1f h", estimatedMinutes / 60.0)
}

private fun Book.estimateMinutesFromTimeEntries(
    entries: List<app.tinks.tink.time.TimeEntry>,
): Int? {
    val matching = entries.filter { it.title.startsWith(title, ignoreCase = true) }
    if (matching.isEmpty()) return null
    val pageRangeRegex = Regex("""Page\s+(\d+)\s*-\s*Page\s+(\d+)""", RegexOption.IGNORE_CASE)
    val percentRangeRegex = Regex("""(\d+(?:\.\d+)?)%\s*-\s*(\d+(?:\.\d+)?)%""")

    var fractionSum = 0.0
    var deltaMinutesSum = 0L
    val totalPages = pages?.takeIf { it > 0 }?.toDouble()

    for (entry in matching) {
        val minutes = runCatching {
            java.time.Duration.between(entry.start, entry.end).toMinutes()
        }.getOrDefault(0L)
        if (minutes <= 0L) continue

        val pageMatch = pageRangeRegex.find(entry.title)
        val percentMatch = percentRangeRegex.find(entry.title)
        val fractionDelta = when {
            pageMatch != null && totalPages != null -> {
                val startPage = pageMatch.groupValues[1].toDoubleOrNull() ?: continue
                val endPage = pageMatch.groupValues[2].toDoubleOrNull() ?: continue
                ((endPage - startPage) / totalPages).takeIf { it > 0.0 }
            }
            percentMatch != null -> {
                val startPct = percentMatch.groupValues[1].toDoubleOrNull() ?: continue
                val endPct = percentMatch.groupValues[2].toDoubleOrNull() ?: continue
                ((endPct - startPct) / 100.0).takeIf { it > 0.0 }
            }
            else -> null
        } ?: continue

        fractionSum += fractionDelta
        deltaMinutesSum += minutes
    }
    if (fractionSum <= 0.0 || deltaMinutesSum <= 0L) return null
    return (deltaMinutesSum.toDouble() / fractionSum).toInt().coerceAtLeast(1)
}

private fun archiveStatusIcon(status: ArchiveStatus?): ImageVector =
    if (status == ArchiveStatus.Done) Icons.Outlined.CheckCircle else Icons.Filled.Archive

@Composable
private fun archiveStatusColor(status: ArchiveStatus?): Color =
    if (status == ArchiveStatus.Abandon) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

private fun captureBookSummaryBitmap(
    view: android.view.View,
    bounds: IntRect?,
): Bitmap? {
    bounds ?: return null
    val root = view.drawToBitmap(Bitmap.Config.ARGB_8888)
    val left = bounds.left.coerceIn(0, root.width - 1)
    val top = bounds.top.coerceIn(0, root.height - 1)
    val right = bounds.right.coerceIn(left + 1, root.width)
    val bottom = bounds.bottom.coerceIn(top + 1, root.height)
    return Bitmap.createBitmap(root, left, top, right - left, bottom - top)
}

private fun saveBookSummaryImage(
    context: Context,
    bitmap: Bitmap,
    year: Int,
) {
    val name = "readkeeper-summary-$year-${System.currentTimeMillis()}.png"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ReadKeeper")
    }
    runCatching {
        val uri =
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create image")
        context.contentResolver.openOutputStream(uri)?.use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        } ?: error("Unable to write image")
    }.onSuccess {
        Toast.makeText(context, "Saved to Photos", Toast.LENGTH_SHORT).show()
    }.onFailure {
        Toast.makeText(context, "Unable to save image", Toast.LENGTH_SHORT).show()
    }
}

private fun shareBookSummaryImage(
    context: Context,
    bitmap: Bitmap,
    year: Int,
) {
    runCatching {
        val directory = File(context.cacheDir, "book-summary").apply { mkdirs() }
        val file = File(directory, "readkeeper-summary-$year.png")
        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share reading summary"))
    }.onFailure {
        Toast.makeText(context, "Unable to share image", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun BookMetadataRow(
    rating: Double?,
    pages: Int?,
    publishYear: Int?,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val ratingBg = if (isDark) Color(0xFF3E2D0C) else Color(0xFFFEF3C7)
    val ratingFg = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        rating?.let {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(ratingBg)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "★ ${String.format(Locale.US, "%.1f", it)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ratingFg,
                )
            }
        }
        pages?.let {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "${it}p",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        publishYear?.let {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "$it",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SearchMetadataValue(
    icon: ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BookDetail(
    book: Book?,
    notes: List<BookNote>,
    categories: List<String>,
    readingTimeEntries: List<TimeEntry>,
    onEvent: (BookEvent) -> Unit,
) {
    if (book == null) {
        BookDetailLoading(onEvent)
        return
    }
    var showEdit by remember(book.id) { mutableStateOf(false) }
    var showProgress by remember(book.id) { mutableStateOf(false) }
    var showDelete by remember(book.id) { mutableStateOf(false) }
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        book.title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                windowInsets = WindowInsets(0.dp),
                navigationIcon = {
                    IconButton(
                        onClick = { onEvent(BookEvent.NavigateBack) },
                        modifier = Modifier.testTag("book_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回上级")
                    }
                },
                actions = {
                    IconButton(onClick = { showEdit = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit book")
                    }
                    if (book.state != BookState.Archived) {
                        IconButton(onClick = { onEvent(BookEvent.Archive(book.id, ArchiveStatus.Done)) }) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = "Mark done")
                        }
                        IconButton(onClick = { onEvent(BookEvent.Archive(book.id, ArchiveStatus.Abandon)) }) {
                            Icon(Icons.Filled.Archive, contentDescription = "Abandon")
                        }
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete book",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (book.state == BookState.Reading) {
                ExtendedFloatingActionButton(
                    onClick = { showProgress = true },
                    icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    text = { Text("Progress") },
                    modifier = Modifier.testTag("book_edit_progress"),
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("book_detail_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { BookDetailHero(book) }
            if (book.archiveStatus == ArchiveStatus.Done) {
                item {
                    DoneBookRating(
                        rating = book.rating,
                        onRatingSelected = { rating ->
                            onEvent(BookEvent.UpdateRating(book.id, rating))
                        },
                    )
                }
            }
            if (book.state != BookState.Wish) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProgressLine(book, animateChanges = true)
                        if (book.archiveStatus == ArchiveStatus.Done) {
                            Text(
                                text = "Reading time · ${book.readingDurationLabel(readingTimeEntries)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("book_done_reading_duration"),
                            )
                        }
                    }
                }
            }
            if (book.state == BookState.Wish) {
                book.description?.takeIf { it.isNotBlank() }?.let { description ->
                    item {
                        DetailSectionTitle("Introduction")
                        Text(
                            description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                item {
                    DetailNotesSection(
                        notes = notes,
                        onOpenAllNotes = { onEvent(BookEvent.OpenNotes(book.id)) },
                    )
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showEdit) {
        EditBookDialog(
            book = book,
            categories = categories,
            onDismiss = { showEdit = false },
            onSave = { title, platform, category, pages, pageFormat ->
                onEvent(
                    BookEvent.SaveBook(
                        bookId = book.id,
                        title = title,
                        platform = platform,
                        category = category,
                        pages = pages,
                        pageFormat = pageFormat,
                        currentPage = null,
                    )
                )
                showEdit = false
            })
    }
    if (showProgress) {
        ProgressTimeDialog(
            book = book,
            readingTimeEntries = readingTimeEntries,
            onDismiss = { showProgress = false },
            onSave = { event ->
                onEvent(event)
                showProgress = false
            },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            confirmButton = {
                TextButton(onClick = { onEvent(BookEvent.DeleteBook(book.id)) }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text("Cancel")
                }
            },
            title = { Text("Delete book?") },
            text = { Text(book.title) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BookDetailLoading(onEvent: (BookEvent) -> Unit) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("Book details") },
                windowInsets = WindowInsets(0.dp),
                navigationIcon = {
                    IconButton(
                        onClick = { onEvent(BookEvent.NavigateBack) },
                        modifier = Modifier.testTag("book_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回上级")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("book_detail_loading"),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun BookDetailHero(book: Book) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        BookCover(book.coverUrl, book.title, Modifier.width(116.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BookDetailMetadata("Author", book.author)
            BookDetailMetadata("Press", book.publisher)
            BookDetailPlatformMetadata(book.platform)
            BookDetailMetadata("Pages", book.pages?.toString())
            BookDetailMetadata("Page type", if (book.pageFormat.usesPages) "Pages" else book.pageFormat.label)
            BookDetailMetadata("Publish year", book.publishYear?.toString())
            BookDetailMetadata("ISBN", book.isbn)
            if (book.archiveStatus != ArchiveStatus.Done) {
                BookDetailMetadata("Rating", book.rating?.let { String.format(Locale.US, "%.1f", it) })
            }
        }
    }
}

@Composable
private fun DoneBookRating(
    rating: Double?,
    onRatingSelected: (Double) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("book_done_rating"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DetailSectionTitle("Your rating")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            (1..5).forEach { star ->
                val selected = star <= (rating ?: 0.0)
                IconButton(
                    onClick = { onRatingSelected(star.toDouble()) },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("book_rating_$star"),
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = "Rate $star stars",
                        tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
        Text(
            text = rating?.let { String.format(Locale.US, "%.1f / 5", it) } ?: "Not rated",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BookDetailMetadata(
    label: String,
    value: String?,
) {
    value?.takeIf { it.isNotBlank() } ?: return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(84.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BookDetailPlatformMetadata(platform: String?) {
    platform?.takeIf { it.isNotBlank() } ?: return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            "Platform",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(84.dp),
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painter = painterResource(platformIconDrawable(platform)),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = Color.Unspecified,
            )
            Text(
                platform,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DetailSectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun DetailNotesSection(
    notes: List<BookNote>,
    onOpenAllNotes: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailSectionTitle("Reading notes")
        if (notes.isEmpty()) {
            Text(
                "No notes yet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            notes.take(3).forEach { note ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    ListItem(
                        headlineContent = {
                            Text(
                                note.content,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        supportingContent = {
                            val metadata = listOfNotNull(
                                note.page?.let { "Page $it" },
                                note.progressPercentage?.let { "${it.toInt()}%" },
                            ).joinToString(" · ")
                            if (metadata.isNotBlank()) {
                                Text(metadata)
                            }
                        },
                    )
                }
            }
        }
        FilledTonalButton(
            onClick = onOpenAllNotes,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("book_open_notes"),
        ) {
            Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("All notes")
        }
    }
}

@Composable
private fun BookMetadataSection(book: Book) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(8.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Book metadata",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                book.isbn?.takeIf { it.isNotBlank() }?.let { isbn ->
                    item { AssistChip(onClick = {}, label = { Text("ISBN $isbn") }) }
                }
                book.pages?.let { pages ->
                    item { AssistChip(onClick = {}, label = { Text("$pages pages") }) }
                }
                book.rating?.let { rating ->
                    item {
                        AssistChip(
                            onClick = {},
                            label = { Text(String.format(Locale.US, "%.1f rating", rating)) })
                    }
                }
                book.publisher?.takeIf { it.isNotBlank() }?.let { publisher ->
                    item { AssistChip(onClick = {}, label = { Text(publisher) }) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotesList(
    notes: List<BookNote>,
    book: Book?,
    onEvent: (BookEvent) -> Unit,
) {
    var editingNote by remember { mutableStateOf<BookNote?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("book_notes_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (notes.isEmpty()) {
                item { Text("No notes yet", style = MaterialTheme.typography.bodyLarge) }
            }
            items(notes, key = { it.id }) { note ->
                val dismissState = rememberSwipeToDismissBoxState()
                LaunchedEffect(dismissState.currentValue) {
                    if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                        onEvent(BookEvent.DeleteNote(note.id))
                    }
                }
                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 24.dp)
                                .testTag("book_delete_note_${note.id}"),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete note",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    },
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingNote = note }
                    ) {
                        ListItem(
                            headlineContent = { Text(note.content) },
                            supportingContent = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        listOfNotNull(
                                            note.page?.let { "Page $it" },
                                            note.progressPercentage?.let { "${it.toInt()}%" },
                                        ).joinToString(" · ")
                                    )
                                    Text(note.createdAt.take(10))
                                }
                            }
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showCreate = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("book_add_note"),
        ) {
            Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = "Add note")
        }
    }
    if (showCreate) {
        NoteDialog(book = book, note = null, onDismiss = { showCreate = false }, onSave = {
            onEvent(it)
            showCreate = false
        })
    }
    if (editingNote != null) {
        NoteDialog(book = book, note = editingNote, onDismiss = { editingNote = null }, onSave = {
            onEvent(it)
            editingNote = null
        })
    }
}

@Composable
private fun EditBookDialog(
    book: Book,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String?, String?, Int?, BookPageFormat) -> Unit,
) {
    var title by remember(book.id) { mutableStateOf(book.title) }
    var platform by remember(book.id) { mutableStateOf(book.platform.orEmpty()) }
    var category by remember(book.id) { mutableStateOf(book.category.orEmpty()) }
    var pageText by remember(book.id) { mutableStateOf(book.pages?.toString().orEmpty()) }
    var pageFormat by remember(book.id) { mutableStateOf(book.pageFormat) }
    val platformOptions = listOf("Paper", "Kindle", "PDF", "WeRead")
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    title.trim(),
                    platform.trim().ifBlank { null },
                    category.trim().ifBlank { null },
                    pageText.toIntOrNull(),
                    pageFormat,
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        title = { Text("Edit book") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") })
                Text("Platform", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(platformOptions, key = { it }) { option ->
                        FilterChip(
                            selected = platform == option,
                            onClick = { platform = option },
                            label = { Text(option) },
                            leadingIcon = {
                                Icon(
                                    platformIcon(option),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
                OutlinedTextField(
                    value = platform,
                    onValueChange = { platform = it },
                    label = { Text("Custom platform") },
                    singleLine = true,
                )
                Text("Page type", style = MaterialTheme.typography.labelLarge)
                PageFormatSelector(pageFormat) { pageFormat = it }
                if (pageFormat.usesPages) {
                    OutlinedTextField(
                        value = pageText,
                        onValueChange = { pageText = it.filter(Char::isDigit) },
                        label = { Text("Pages") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.testTag("book_pages_input"),
                    )
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.testTag("book_category_input"),
                )
                if (categories.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = { it }) { value ->
                            FilterChip(
                                selected = category == value,
                                onClick = { category = value },
                                label = { Text(value) },
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
internal fun ProgressTimeDialog(
    book: Book,
    readingTimeEntries: List<TimeEntry>,
    onDismiss: () -> Unit,
    onSave: (BookEvent.UpdateReadingProgress) -> Unit,
) {
    val usesPages = book.pageFormat.usesPages
    var progressText by remember(book.id) {
        mutableStateOf(
            if (usesPages) book.currentPage?.toString().orEmpty()
            else book.progressPercentage?.formatPercentInput(book.pageFormat).orEmpty()
        )
    }
    val page = if (usesPages) progressText.toIntOrNull() else null
    val progress = if (usesPages) null else progressText.toDoubleOrNull()?.coerceIn(0.0, 100.0)
    var logReadingTime by remember(book.id) { mutableStateOf(false) }
    var editedStartTime by remember(book.id) { mutableStateOf<Instant?>(null) }
    var stopTime by remember(book.id) { mutableStateOf(Instant.now().truncatedTo(ChronoUnit.MINUTES)) }
    val draft = if (logReadingTime) {
        book.createProgressLogDraft(page, progress, readingTimeEntries, stopTime)
    } else null
    val startTime = draft?.let { editedStartTime ?: it.startTime }
    val invalidTime = startTime != null && !stopTime.isAfter(startTime)
    val fieldLabel = if (usesPages) "Current page" else "Progress %"
    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(BookEvent.UpdateReadingProgress(book.id, startTime, stopTime.takeIf { logReadingTime }, page, progress))
                },
                enabled = (page != null || progress != null) && !invalidTime,
                modifier = Modifier.testTag("book_progress_save"),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Update progress") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(colors.secondaryContainer)
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(fieldLabel, style = MaterialTheme.typography.labelLarge, color = colors.onSecondaryContainer)
                    TextField(
                        value = progressText,
                        onValueChange = {
                            progressText = if (usesPages) it.filter(Char::isDigit) else it.asPercentInput()
                        },
                        textStyle = MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (usesPages) KeyboardType.Number else KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = colors.onSecondaryContainer,
                            unfocusedTextColor = colors.onSecondaryContainer,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = colors.primary,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier.fillMaxWidth()
                            .semantics { contentDescription = fieldLabel }
                            .testTag(if (usesPages) "book_progress_page" else "book_progress_percent"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().testTag("book_log_reading_time").toggleable(
                        value = logReadingTime,
                        role = Role.Switch,
                        onValueChange = {
                            focusManager.clearFocus()
                            logReadingTime = it
                        },
                    ).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Log reading time", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (logReadingTime) "Creates a Google Calendar event" else "Saves progress only",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Switch(checked = logReadingTime, onCheckedChange = null)
                }
                if (draft != null && startTime != null) {
                    BookDetailMetadata("From", draft.startProgressLabel)
                    ReadingSessionPickerRow("Start", "start", startTime) { editedStartTime = it }
                    ReadingSessionPickerRow("End", "stop", stopTime) {
                        editedStartTime = startTime
                        stopTime = it
                    }
                    if (invalidTime) {
                        Text("End must be after start.", color = colors.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingSessionPickerRow(
    label: String,
    tagSuffix: String,
    instant: Instant,
    onChange: (Instant) -> Unit,
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val zone = ZoneId.systemDefault()
    val dateTime = instant.atZone(zone)
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReadingSessionPickerButton(
                field = "Date",
                icon = Icons.Outlined.CalendarMonth,
                value = dateTime.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)),
                onClick = { showDate = true },
                modifier = Modifier.weight(1f).testTag("book_session_${tagSuffix}_date"),
            )
            ReadingSessionPickerButton(
                field = "Time",
                icon = Icons.Outlined.Schedule,
                value = dateTime.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a")),
                onClick = { showTime = true },
                modifier = Modifier.weight(1f).testTag("book_session_${tagSuffix}_time"),
            )
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = dateTime.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(
                    enabled = state.selectedDateMillis != null,
                    onClick = {
                        state.selectedDateMillis?.let {
                            val date = Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate()
                            onChange(date.atTime(dateTime.toLocalTime()).atZone(zone).toInstant())
                        }
                        showDate = false
                    },
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = state)
        }
    }
    if (showTime) {
        val state = rememberTimePickerState(dateTime.hour, dateTime.minute, is24Hour)
        TimePickerDialog(
            onDismissRequest = { showTime = false },
            title = { Text("Select ${label.lowercase()} time") },
            confirmButton = {
                TextButton(onClick = {
                    val time = LocalTime.of(state.hour, state.minute)
                    onChange(dateTime.toLocalDate().atTime(time).atZone(zone).toInstant())
                    showTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } },
        ) {
            TimePicker(state = state)
        }
    }
}

@Composable
private fun ReadingSessionPickerButton(
    field: String,
    icon: ImageVector,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(field, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    value,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun PageFormatSelector(
    selectedFormat: BookPageFormat,
    onFormatSelected: (BookPageFormat) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = selectedFormat.usesPages,
                onClick = { onFormatSelected(BookPageFormat.Page) },
                label = { Text("Pages") },
            )
            FilterChip(
                selected = !selectedFormat.usesPages,
                onClick = {
                    onFormatSelected(
                        if (selectedFormat.usesPages) BookPageFormat.Percent100 else selectedFormat
                    )
                },
                label = { Text("Percent") },
            )
        }
        if (!selectedFormat.usesPages) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(BookPageFormat.Percent100, BookPageFormat.Percent1000, BookPageFormat.Percent10000),
                    key = { it.wireValue },
                ) { format ->
                    FilterChip(
                        selected = selectedFormat == format,
                        onClick = { onFormatSelected(format) },
                        label = { Text(format.label) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteDialog(
    book: Book?,
    note: BookNote?,
    onDismiss: () -> Unit,
    onSave: (BookEvent.SaveNote) -> Unit,
) {
    val pageFormat = book?.pageFormat ?: BookPageFormat.Page
    var content by remember(note?.id) { mutableStateOf(note?.content.orEmpty()) }
    var pageText by remember(note?.id) { mutableStateOf(note?.page?.toString().orEmpty()) }
    var progressText by remember(note?.id) {
        mutableStateOf(note?.progressPercentage?.formatPercentInput(pageFormat).orEmpty())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    if (content.isNotBlank()) {
                        onSave(
                            BookEvent.SaveNote(
                                noteId = note?.id,
                                content = content.trim(),
                                page = if (pageFormat.usesPages) pageText.toIntOrNull() else null,
                                progressPercentage = if (pageFormat.usesPages) {
                                    null
                                } else {
                                    progressText.toDoubleOrNull()?.coerceIn(0.0, 100.0)
                                },
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("book_save_note"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        title = { Text(if (note == null) "Add note" else "Edit note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier.testTag("book_note_content"),
                    label = { Text("Note") },
                )
                if (pageFormat.usesPages) {
                    OutlinedTextField(
                        value = pageText,
                        onValueChange = { pageText = it.filter(Char::isDigit) },
                        modifier = Modifier.testTag("book_note_page"),
                        label = { Text("Page") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                } else {
                    OutlinedTextField(
                        value = progressText,
                        onValueChange = { progressText = it.asPercentInput() },
                        label = { Text("Progress %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                }
            }
        },
    )
}

@Composable
private fun ProgressLine(
    book: Book,
    animateChanges: Boolean = false,
) {
    val targetProgress = (book.progressPercentageForDisplay() ?: 0.0).coerceIn(0.0, 100.0)
    val animatesPage = book.pageFormat.usesPages && book.currentPage != null
    val targetValue = if (animatesPage) book.currentPage.toFloat() else targetProgress.toFloat()
    val animatedValue = if (animateChanges) {
        val value by animateFloatAsState(
            targetValue = targetValue,
            animationSpec = tween(durationMillis = PROGRESS_ANIMATION_DURATION_MILLIS),
            label = "book_progress",
        )
        value
    } else {
        targetValue
    }
    val displayedPage = animatedValue.roundToInt().takeIf { animatesPage }
    val displayedProgress = if (animatesPage) {
        book.pages
            ?.takeIf { it > 0 }
            ?.let { totalPages -> animatedValue * 100.0 / totalPages }
            ?: targetProgress
    } else {
        animatedValue.toDouble()
    }.coerceIn(0.0, 100.0)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(
            progress = { (displayedProgress / 100.0).toFloat() },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = if (book.pageFormat.usesPages) {
                listOfNotNull(
                    displayedPage?.let { page ->
                        book.pages?.let { "$page / $it pages" } ?: "Page $page"
                    } ?: book.pageProgressLabel(),
                    "${displayedProgress.toInt()}%",
                ).joinToString(" · ")
            } else {
                displayedProgress.formatPercentLabel(book.pageFormat)
            },
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

private const val PROGRESS_ANIMATION_DURATION_MILLIS = 2_000

private fun Book.progressPercentageForDisplay(): Double? =
    if (pageFormat.usesPages) {
        currentPage?.let { page ->
            pages?.takeIf { it > 0 }?.let { totalPages ->
                page * 100.0 / totalPages
            }
        } ?: progressPercentage
    } else {
        progressPercentage
    }

private fun Book.pageProgressLabel(): String? =
    if (pageFormat.usesPages) {
        currentPage?.let { page -> pages?.let { "$page / $it pages" } ?: "Page $page" }
    } else {
        progressPercentage?.let { it.formatPercentLabel(pageFormat) }
    }

private fun Book.createProgressLogDraft(
    page: Int?,
    progress: Double?,
    readingTimeEntries: List<TimeEntry>,
    stopTime: Instant,
): ReadingProgressLogDraft {
    val estimatedPages = estimatedProgressDeltaPages(page = page, progress = progress)
    val pagesPerMinute = readingTimeEntries.estimatedPagesPerMinute(book = this) ?: 1.0
    val minutes = maxOf(1L, ceil(estimatedPages / pagesPerMinute).toLong())
    return ReadingProgressLogDraft(
        startTime = stopTime.minusSeconds(minutes * 60),
        startProgressLabel = readingProgressPointLabel(currentPage, progressPercentage),
    )
}

private fun List<TimeEntry>.estimatedPagesPerMinute(book: Book): Double? {
    var totalPages = 0.0
    var totalMinutes = 0.0
    filter { entry -> entry.title.startsWith(book.title) }
        .forEach { entry ->
            val pages = entry.title.estimatedReadPages(book.pages) ?: return@forEach
            val minutes = Duration.between(entry.start.toInstant(), entry.end.toInstant()).toMinutes()
            if (pages > 0.0 && minutes > 0L) {
                totalPages += pages
                totalMinutes += minutes.toDouble()
            }
        }
    return (totalPages / totalMinutes)
        .takeIf { totalPages > 0.0 && totalMinutes > 0.0 && it > 0.0 }
}

private fun String.estimatedReadPages(totalBookPages: Int?): Double? {
    PAGE_PROGRESS_RANGE_REGEX.find(this)?.let { match ->
        val start = match.groupValues[1].toIntOrNull() ?: return null
        val end = match.groupValues[2].toIntOrNull() ?: return null
        return (end - start).coerceAtLeast(0).toDouble()
    }
    val pages = totalBookPages?.takeIf { it > 0 } ?: return null
    PERCENT_PROGRESS_RANGE_REGEX.find(this)?.let { match ->
        val start = match.groupValues[1].toDoubleOrNull() ?: return null
        val end = match.groupValues[2].toDoubleOrNull() ?: return null
        return ((end - start).coerceAtLeast(0.0) * pages / 100.0)
    }
    return null
}

private fun Book.estimatedProgressDeltaPages(
    page: Int?,
    progress: Double?,
): Double =
    if (pageFormat.usesPages) {
        ((page ?: currentPage ?: 0) - (currentPage ?: 0)).coerceAtLeast(0).toDouble()
    } else {
        val oldProgress = progressPercentage ?: 0.0
        val newProgress = progress ?: oldProgress
        val percentDelta = (newProgress - oldProgress).coerceAtLeast(0.0)
        pages?.takeIf { it > 0 }?.let { totalPages ->
            totalPages * percentDelta / 100.0
        } ?: percentDelta
    }

private fun Book.readingProgressPointLabel(
    page: Int?,
    progress: Double?,
): String =
    if (pageFormat.usesPages) {
        page?.let { "Page $it" } ?: "Page --"
    } else {
        progress?.formatPercentLabel(pageFormat) ?: "--%"
    }

private fun Double.formatPercentInput(format: BookPageFormat): String =
    if (format.precision == 0) {
        roundToInt().toString()
    } else {
        String.format(Locale.US, "%.${format.precision}f", this)
    }

private fun Double.formatPercentLabel(format: BookPageFormat): String =
    "${formatPercentInput(format)}%"

private fun String.asPercentInput(): String {
    var hasDecimal = false
    return buildString {
        this@asPercentInput.forEach { char ->
            when {
                char.isDigit() -> append(char)
                char == '.' && !hasDecimal -> {
                    append(char)
                    hasDecimal = true
                }
            }
        }
    }
}

private const val ZLIB_PACKAGE_NAME = "com.positron_it.zlib"
private val ReadKeeperYellow = Color(0xFFF4B400)
private val ReadKeeperRed = Color(0xFFDB4437)
private val ReadKeeperBlue = Color(0xFF4285F4)
private val ReadKeeperGreen = Color(0xFF0F9D58)
private val ReadKeeperOnYellow = Color(0xFF1F1B16)
private val PAGE_PROGRESS_RANGE_REGEX = Regex("""Page\s+(\d+)\s*-\s*Page\s+(\d+)""")
private val PERCENT_PROGRESS_RANGE_REGEX = Regex("""(\d+(?:\.\d+)?)%\s*-\s*(\d+(?:\.\d+)?)%""")

@Composable
private fun MetadataRow(book: Book) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { AssistChip(onClick = {}, label = { Text(book.state.label) }) }
        if (book.state == BookState.Reading || book.state == BookState.Archived) {
            book.platform?.takeIf { it.isNotBlank() }?.let { platform ->
                item { PlatformChip(platform) }
            }
        }
        if (book.publishYear != null) {
            item { AssistChip(onClick = {}, label = { Text(book.publishYear.toString()) }) }
        }
        if (!book.category.isNullOrBlank()) {
            item { AssistChip(onClick = {}, label = { Text(book.category) }) }
        }
    }
}

@Composable
private fun PlatformChip(
    platform: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            platformIcon(platform),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
            platform,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun platformIcon(platform: String): ImageVector {
    val value = platform.lowercase(Locale.US)
    return when {
        "paper" in value || "book" in value -> Icons.Outlined.AutoStories
        "kindle" in value || "phone" in value || "app" in value -> Icons.Outlined.PhoneAndroid
        else -> Icons.Filled.Book
    }
}

@Composable
private fun PlatformIconBadge(
    platform: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            painter = painterResource(platformIconDrawable(platform)),
            contentDescription = platform,
            modifier = Modifier.size(14.dp),
            tint = Color.Unspecified,
        )
        Text(
            text = platform,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun platformIconDrawable(platform: String): Int {
    val value = platform.lowercase(Locale.US)
    return when {
        "kindle" in value -> R.drawable.ic_kindle
        "pdf" in value -> R.drawable.ic_pdf
        "paper" in value -> R.drawable.ic_paper_book
        "apple" in value -> R.drawable.ic_apple_book
        "wechat" in value || "weread" in value || "we read" in value -> R.drawable.ic_wechat
        else -> R.drawable.ic_other_book
    }
}

@Composable
private fun BookCover(
    url: String?,
    title: String,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cornerRadius = 8.dp
    val rimBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color.White.copy(alpha = 0.28f), Color.Black.copy(alpha = 0.45f))
        } else {
            listOf(Color.White.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.14f))
        },
    )
    Card(
        modifier = modifier
            .aspectRatio(0.68f)
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                drawIntoCanvas { canvas ->
                    // Soft directional key shadow cast onto the card surface below & slightly right
                    val keyPaint = Paint().apply {
                        asFrameworkPaint().apply {
                            isAntiAlias = true
                            color = android.graphics.Color.TRANSPARENT
                            setShadowLayer(
                                12.dp.toPx(),
                                2.dp.toPx(),
                                6.dp.toPx(),
                                Color.Black.copy(alpha = if (isDark) 0.72f else 0.30f).toArgb(),
                            )
                        }
                    }
                    canvas.drawRoundRect(
                        left = 0f,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        radiusX = radiusPx,
                        radiusY = radiusPx,
                        paint = keyPaint,
                    )
                    // Tight ambient contact shadow directly beneath the cover
                    val ambientPaint = Paint().apply {
                        asFrameworkPaint().apply {
                            isAntiAlias = true
                            color = android.graphics.Color.TRANSPARENT
                            setShadowLayer(
                                4.dp.toPx(),
                                0f,
                                2.dp.toPx(),
                                Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f).toArgb(),
                            )
                        }
                    }
                    canvas.drawRoundRect(
                        left = 0f,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        radiusX = radiusPx,
                        radiusY = radiusPx,
                        paint = ambientPaint,
                    )
                }
            },
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(0.75.dp, rimBrush),
    ) {
        if (url.isNullOrBlank()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Book, contentDescription = null, modifier = Modifier.size(28.dp))
            }
        } else {
            AsyncImage(
                model = url,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cornerRadius)),
            )
        }
    }
}

@Preview
@Composable
private fun BookScreenPreview() {
    BookScreen(
        state = BookUiState(
            readingBooks = listOf(
                Book(
                    id = 1,
                    title = "Designing Data-Intensive Applications",
                    publisher = null,
                    author = "Martin Kleppmann",
                    coverUrl = null,
                    isbn = null,
                    description = "A book about data systems.",
                    rating = null,
                    pages = 616,
                    publishYear = 2017,
                    state = BookState.Reading,
                    platform = "Kindle",
                    pageFormat = BookPageFormat.Page,
                    currentPage = 120,
                    progressPercentage = 19.0,
                    archiveStatus = null,
                    archivedDate = null,
                )
            )
        )
    )
}
