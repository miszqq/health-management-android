package com.health.monitor.ui.screens.community

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.health.monitor.HealthApp
import kotlinx.coroutines.launch

// region Data Models

data class Article(
    val id: Long,
    val title: String,
    val summary: String,
    val content: String,
    val category: String,
    val source: String,
    val isBookmarked: Boolean,
    val isRead: Boolean
)

// endregion

// region Constants

private val Pink = Color(0xFFE91E63)
private val LightPink = Color(0xFFFFF0F5)

private val Categories = listOf(
    "全部", "孕期", "产后", "育儿", "备孕", "健康", "营养"
)

private fun categoryColor(category: String): Color = when (category) {
    "孕期" -> Color(0xFFE91E63)
    "产后" -> Color(0xFF9C27B0)
    "育儿" -> Color(0xFFFF9800)
    "备孕" -> Color(0xFF4CAF50)
    "健康" -> Color(0xFF2196F3)
    "营养" -> Color(0xFFFF5722)
    else -> Color(0xFF607D8B)
}

// endregion

// region Main Screen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CommunityScreen(app: HealthApp, userId: Long) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var articles by remember { mutableStateOf<List<Article>>(emptyList()) }
    var bookmarks by remember { mutableStateOf<List<Article>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf("全部") }
    var browseQuery by remember { mutableStateOf("") }
    var bookmarkQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var detailArticle by remember { mutableStateOf<Article?>(null) }
    var showDetailSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Load data
    LaunchedEffect(userId) {
        isLoading = true
        try {
            articles = app.communityRepository.getAllArticles().map { a ->
                Article(
                    id = a.id, title = a.title, summary = a.summary,
                    content = a.content, category = a.category,
                    source = a.source ?: "", isBookmarked = false, isRead = false
                )
            }
            bookmarks = app.communityRepository.getSavedArticles(userId).map { a ->
                Article(
                    id = a.id, title = a.title, summary = a.summary,
                    content = a.content, category = a.category,
                    source = a.source ?: "", isBookmarked = true, isRead = false
                )
            }
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    // Filtered articles
    val filteredArticles = articles.filter { article ->
        val matchesCategory = selectedCategory == "全部" || article.category == selectedCategory
        val matchesQuery = browseQuery.isEmpty() ||
                article.title.contains(browseQuery, ignoreCase = true) ||
                article.summary.contains(browseQuery, ignoreCase = true)
        matchesCategory && matchesQuery
    }

    // Filtered bookmarks
    val filteredBookmarks = bookmarks.filter { article ->
        bookmarkQuery.isEmpty() ||
                article.title.contains(bookmarkQuery, ignoreCase = true) ||
                article.summary.contains(bookmarkQuery, ignoreCase = true)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text("健康社区", fontWeight = FontWeight.Bold)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = Pink
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("浏览") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("收藏") }
                )
            }

            when (selectedTab) {
                0 -> BrowseTab(
                    articles = filteredArticles,
                    isLoading = isLoading,
                    selectedCategory = selectedCategory,
                    query = browseQuery,
                    onCategoryChange = { selectedCategory = it },
                    onQueryChange = { browseQuery = it },
                    onArticleClick = { article ->
                        detailArticle = article
                        showDetailSheet = true
                    }
                )

                1 -> BookmarksTab(
                    bookmarks = filteredBookmarks,
                    isLoading = isLoading,
                    query = bookmarkQuery,
                    onQueryChange = { bookmarkQuery = it },
                    onArticleClick = { article ->
                        detailArticle = article
                        showDetailSheet = true
                    },
                    onMarkRead = { id ->
                        scope.launch {
                            try {
                                app.communityRepository.markArticleRead(userId, id)
                                bookmarks = bookmarks.map {
                                    if (it.id == id) it.copy(isRead = true) else it
                                }
                            } catch (_: Exception) {
                            }
                        }
                    },
                    onMarkUnread = { id ->
                        scope.launch {
                            try {
                                // markArticleUnread not exposed via articleId in CommunityRepository
                            } catch (_: Exception) {
                            }
                        }
                    },
                    onDelete = { id ->
                        scope.launch {
                            try {
                                app.communityRepository.toggleSave(userId, id)
                                bookmarks = bookmarks.filter { it.id != id }
                                articles = articles.map {
                                    if (it.id == id) it.copy(isBookmarked = false) else it
                                }
                                snackbarHostState.showSnackbar("已取消收藏")
                            } catch (_: Exception) {
                            }
                        }
                    }
                )
            }
        }
    }

    // Article detail bottom sheet
    if (showDetailSheet && detailArticle != null) {
        ArticleDetailSheet(
            article = detailArticle!!,
            onDismiss = { showDetailSheet = false },
            onToggleBookmark = { articleId ->
                scope.launch {
                    try {
                        val current = detailArticle!!
                        app.communityRepository.toggleSave(userId, articleId)
                        val newBookmarked = !current.isBookmarked
                        detailArticle = current.copy(isBookmarked = newBookmarked)
                        // Update lists
                        articles = articles.map {
                            if (it.id == articleId) it.copy(isBookmarked = newBookmarked) else it
                        }
                        if (newBookmarked) {
                            bookmarks = bookmarks + current.copy(isBookmarked = true)
                            snackbarHostState.showSnackbar("已收藏")
                        } else {
                            bookmarks = bookmarks.filter { it.id != articleId }
                            snackbarHostState.showSnackbar("已取消收藏")
                        }
                    } catch (_: Exception) {
                        snackbarHostState.showSnackbar("操作失败")
                    }
                }
            }
        )
    }
}

// endregion

// region Browse Tab

@Composable
private fun BrowseTab(
    articles: List<Article>,
    isLoading: Boolean,
    selectedCategory: String,
    query: String,
    onCategoryChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onArticleClick: (Article) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Search bar
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("搜索文章...", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = "清除",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Pink,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
        )

        // Category filter chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(Categories) { category ->
                FilterChip(
                    selected = category == selectedCategory,
                    onClick = { onCategoryChange(category) },
                    label = { Text(category, fontSize = 13.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Pink,
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        selectedBorderColor = Pink,
                        enabled = true,
                        selected = category == selectedCategory
                    )
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Article list
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Pink)
                }
            }

            articles.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = Pink.copy(alpha = 0.4f)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            if (query.isNotEmpty() || selectedCategory != "全部") "未找到相关文章"
                            else "暂无文章",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (query.isNotEmpty()) "尝试使用其他关键词搜索"
                            else "敬请期待更多健康内容",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(articles, key = { it.id }) { article ->
                        ArticleCard(
                            article = article,
                            onClick = { onArticleClick(article) }
                        )
                    }
                }
            }
        }
    }
}

// endregion

// region Bookmarks Tab

@Composable
private fun BookmarksTab(
    bookmarks: List<Article>,
    isLoading: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onArticleClick: (Article) -> Unit,
    onMarkRead: (Long) -> Unit,
    onMarkUnread: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Search bar for bookmarks
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("搜索收藏...", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            Icons.Default.Clear,
                            contentDescription = "清除",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Pink,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
        )

        Spacer(Modifier.height(4.dp))

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Pink)
                }
            }

            bookmarks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = Pink.copy(alpha = 0.4f)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            if (query.isNotEmpty()) "未找到匹配的收藏" else "暂无收藏",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (query.isNotEmpty()) "尝试使用其他关键词搜索"
                            else "在浏览页面收藏感兴趣的文章",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bookmarks, key = { it.id }) { article ->
                        BookmarkCard(
                            article = article,
                            onClick = { onArticleClick(article) },
                            onMarkRead = { onMarkRead(article.id) },
                            onMarkUnread = { onMarkUnread(article.id) },
                            onDelete = { onDelete(article.id) }
                        )
                    }
                }
            }
        }
    }
}

// endregion

// region Article Card

@Composable
private fun ArticleCard(
    article: Article,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Category badge
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = categoryColor(article.category).copy(alpha = 0.12f)
            ) {
                Text(
                    text = article.category,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    color = categoryColor(article.category),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(8.dp))

            // Title
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            // Summary
            Text(
                text = article.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            // Source and bookmark indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = article.source,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }

                if (article.isBookmarked) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = "已收藏",
                        modifier = Modifier.size(18.dp),
                        tint = Pink
                    )
                }
            }
        }
    }
}

// endregion

// region Bookmark Card

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookmarkCard(
    article: Article,
    onClick: () -> Unit,
    onMarkRead: () -> Unit,
    onMarkUnread: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showMenu = true }
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (article.isRead)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (article.isRead) 0.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Read/Unread indicator
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (article.isRead) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        else Pink
                    )
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (article.isRead) FontWeight.Normal else FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = categoryColor(article.category).copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = article.category,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            color = categoryColor(article.category),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (article.isRead) "已读" else "未读",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            // Context menu
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "更多操作",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    offset = DpOffset(0.dp, 0.dp)
                ) {
                    if (article.isRead) {
                        DropdownMenuItem(
                            text = { Text("标记为未读") },
                            onClick = {
                                showMenu = false
                                onMarkUnread()
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Markunread,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("标记为已读") },
                            onClick = {
                                showMenu = false
                                onMarkRead()
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("删除收藏", color = Color(0xFFF44336)) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = Color(0xFFF44336)
                            )
                        }
                    )
                }
            }
        }
    }
}

// endregion

// region Article Detail Bottom Sheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArticleDetailSheet(
    article: Article,
    onDismiss: () -> Unit,
    onToggleBookmark: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            // Category badge
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = categoryColor(article.category).copy(alpha = 0.12f)
            ) {
                Text(
                    text = article.category,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    color = categoryColor(article.category),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(12.dp))

            // Title
            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            // Source
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = article.source,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(20.dp))

            // Full content
            Text(
                text = article.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 24.sp
            )

            Spacer(Modifier.height(24.dp))

            // Bookmark/Unbookmark button
            Button(
                onClick = { onToggleBookmark(article.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (article.isBookmarked) Pink.copy(alpha = 0.15f) else Pink,
                    contentColor = if (article.isBookmarked) Pink else Color.White
                )
            ) {
                Icon(
                    if (article.isBookmarked) Icons.Default.Bookmark
                    else Icons.Default.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (article.isBookmarked) "取消收藏"
                    else "收藏文章"
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

// endregion
