package com.edumind.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.edumind.app.R
import com.edumind.app.data.model.response.CourseSummary
import com.edumind.app.ui.common.CourseCard
import com.edumind.app.ui.common.ErrorView
import com.edumind.app.ui.explore.ExploreFilter
import com.edumind.app.ui.explore.SortOption
import com.edumind.app.ui.explore.components.FilterBottomSheet
import com.edumind.app.ui.theme.EduMindFontFamily
import com.edumind.app.ui.theme.NebulaBrush
import com.edumind.app.ui.theme.Primary500
import com.edumind.app.ui.theme.Primary600

@Composable
fun SearchScreen(
    onNavigateBack: () -> Unit,
    onCourseClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToExplore: () -> Unit = onNavigateBack,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val colors = MaterialTheme.colorScheme
    val keywordInput by viewModel.keywordInput.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val filter by viewModel.filter.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(460.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x668B5CF6),
                        0.30f to Color(0x47EC4899),
                        0.65f to Color(0x1F8B5CF6),
                        1.0f to Color.Transparent
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = colors.onSurface
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.surface)
                        .border(
                            width = 1.dp,
                            color = if (keywordInput.isNotEmpty()) colors.primary.copy(alpha = 0.3f) else colors.outlineVariant,
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = Primary600,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    BasicTextField(
                        value = keywordInput,
                        onValueChange = viewModel::onKeywordChange,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        textStyle = TextStyle(
                            fontFamily = EduMindFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface
                        ),
                        cursorBrush = SolidColor(colors.primary),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                viewModel.onSearchSubmit()
                            }
                        ),
                        decorationBox = { innerTextField ->
                            if (keywordInput.isEmpty()) {
                                Text(
                                    text = "Tìm kiếm khóa học...",
                                    fontFamily = EduMindFontFamily,
                                    fontSize = 14.sp,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                            innerTextField()
                        }
                    )

                    if (keywordInput.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(colors.outlineVariant)
                                .clickable { viewModel.onClearKeyword() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Xóa",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                if (uiState is SearchUiState.Success || uiState is SearchUiState.Empty) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val isFilterActive = filter.activeCount > 0
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isFilterActive) colors.primaryContainer else colors.primaryContainer.copy(alpha = 0.5f))
                                .border(
                                    width = 1.dp,
                                    color = if (isFilterActive) Primary500 else colors.primary.copy(alpha = 0.3f),
                                    shape = CircleShape
                                )
                                .clickable { showFilterSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_filter),
                                contentDescription = "Bộ lọc nâng cao",
                                tint = if (isFilterActive) colors.onPrimaryContainer else colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (isFilterActive) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(NebulaBrush)
                                    .border(1.5.dp, colors.surface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.activeCount.toString(),
                                    fontSize = 10.sp,
                                    fontFamily = EduMindFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            when (val state = uiState) {
                is SearchUiState.Idle -> {
                    SearchIdleContent(
                        keyword = state.keyword,
                        suggestions = state.suggestions,
                        recentSearches = state.recentSearches,
                        trendingKeywords = state.trendingKeywords,
                        onRecentKeywordClick = viewModel::onSelectSuggestedKeyword,
                        onSuggestionClick = { course ->
                            viewModel.onSearchSubmit(course.title)
                        },
                        onTrendingKeywordClick = viewModel::onSelectSuggestedKeyword,
                        onClearRecent = viewModel::onClearRecentSearches
                    )
                }

                is SearchUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = colors.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                is SearchUiState.Success -> {
                    SearchSuccessContent(
                        keyword = state.keyword,
                        courses = state.courses,
                        filter = filter,
                        onSortOptionSelected = viewModel::onSortOptionSelected,
                        onCourseClick = onCourseClick
                    )
                }

                is SearchUiState.Empty -> {
                    SearchEmptyContent(
                        keyword = state.keyword,
                        suggestedKeywords = state.suggestedKeywords,
                        activeFilterCount = filter.activeCount,
                        onKeywordClick = viewModel::onSelectSuggestedKeyword,
                        onResetFilter = viewModel::onResetFilter,
                        onExploreAllClick = onNavigateToExplore
                    )
                }

                is SearchUiState.Error -> {
                    ErrorView(
                        message = state.message,
                        onRetry = viewModel::retry
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterBottomSheet(
            currentFilter = filter,
            onDismiss = { showFilterSheet = false },
            onApply = { newFilter ->
                viewModel.onApplyFilter(newFilter)
                showFilterSheet = false
            },
            onReset = {
                viewModel.onResetFilter()
                showFilterSheet = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchIdleContent(
    keyword: String,
    suggestions: List<CourseSummary>,
    recentSearches: List<String>,
    trendingKeywords: List<String>,
    onRecentKeywordClick: (String) -> Unit,
    onSuggestionClick: (CourseSummary) -> Unit,
    onTrendingKeywordClick: (String) -> Unit,
    onClearRecent: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp + navBarBottom)
    ) {
        if (recentSearches.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TÌM KIẾM GẦN ĐÂY",
                        fontFamily = EduMindFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurfaceVariant.copy(alpha = 0.5f),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Xóa tất cả",
                        fontFamily = EduMindFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier.clickable(onClick = onClearRecent)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            items(recentSearches, key = { it }) { itemKeyword ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRecentKeywordClick(itemKeyword) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = itemKeyword,
                            fontFamily = EduMindFontFamily,
                            fontSize = 14.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.NorthWest,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.surfaceVariant)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        if (keyword.isNotEmpty() && suggestions.isNotEmpty()) {
            item {
                Text(
                    text = "KHÓA HỌC GỢI Ý KHỚP TỪ KHÓA",
                    fontFamily = EduMindFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurfaceVariant.copy(alpha = 0.5f),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            items(suggestions, key = { it.id }) { course ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSuggestionClick(course) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        HighlightedText(
                            fullText = course.title,
                            highlight = keyword
                        )
                        val instructor = course.instructorName
                        if (!instructor.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = instructor,
                                fontFamily = EduMindFontFamily,
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.surfaceVariant)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        if (trendingKeywords.isNotEmpty()) {
            item {
                Text(
                    text = "DANH MỤC GỢI Ý",
                    fontFamily = EduMindFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurfaceVariant.copy(alpha = 0.5f),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    trendingKeywords.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.primaryContainer.copy(alpha = 0.65f))
                                .border(1.dp, colors.primary.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                .clickable { onTrendingKeywordClick(tag) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tag,
                                fontFamily = EduMindFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.onPrimaryContainer
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        } else if (recentSearches.isEmpty() && keyword.isBlank()) {
            item {
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = "Nhập tên khóa học hoặc kỹ năng để bắt đầu tìm kiếm.",
                    fontFamily = EduMindFontFamily,
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HighlightedText(
    fullText: String,
    highlight: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val annotatedString = remember(fullText, highlight, colors.primary) {
        buildAnnotatedString {
            if (highlight.isBlank()) {
                append(fullText)
                return@buildAnnotatedString
            }
            val index = fullText.indexOf(highlight, ignoreCase = true)
            if (index == -1) {
                append(fullText)
            } else {
                append(fullText.substring(0, index))
                withStyle(
                    SpanStyle(
                        color = colors.primary,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(fullText.substring(index, index + highlight.length))
                }
                append(fullText.substring(index + highlight.length))
            }
        }
    }

    Text(
        text = annotatedString,
        fontFamily = EduMindFontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = colors.onSurface,
        modifier = modifier
    )
}

@Composable
private fun SearchSuccessContent(
    keyword: String,
    courses: List<CourseSummary>,
    filter: ExploreFilter,
    onSortOptionSelected: (SortOption) -> Unit,
    onCourseClick: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showSortDropdown by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildAnnotatedString {
                    append("Tìm thấy ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.onSurface)) {
                        append("${courses.size} kết quả")
                    }
                    append(" cho \"")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.primary)) {
                        append(keyword)
                    }
                    append("\"")
                },
                fontFamily = EduMindFontFamily,
                fontSize = 12.sp,
                color = colors.onSurfaceVariant
            )

            val sortLabel = when (filter.sortOption) {
                SortOption.NEWEST -> "Mới nhất"
                SortOption.POPULAR -> "Phổ biến"
                SortOption.PRICE_ASC -> "Giá tăng"
                SortOption.PRICE_DESC -> "Giá giảm"
            }

            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showSortDropdown = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Sắp xếp: $sortLabel",
                        fontFamily = EduMindFontFamily,
                        fontSize = 11.sp,
                        color = colors.primary,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Chọn sắp xếp",
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }

                DropdownMenu(
                    expanded = showSortDropdown,
                    onDismissRequest = { showSortDropdown = false },
                    modifier = Modifier.background(colors.surface)
                ) {
                    SortOption.entries.forEach { option ->
                        val isSelected = option == filter.sortOption
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    fontFamily = EduMindFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) colors.primary else colors.onSurface
                                )
                            },
                            onClick = {
                                onSortOptionSelected(option)
                                showSortDropdown = false
                            }
                        )
                    }
                }
            }
        }

        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp + navBarBottom),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surfaceVariant)
        ) {
            items(courses, key = { it.id }) { course ->
                CourseCard(
                    course = course,
                    onClick = { onCourseClick(course.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchEmptyContent(
    keyword: String,
    suggestedKeywords: List<String>,
    activeFilterCount: Int,
    onKeywordClick: (String) -> Unit,
    onResetFilter: () -> Unit,
    onExploreAllClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFEFF6FF), Color(0xFFF5F3FF), Color(0xFFFDF2F8))
                    )
                )
                .border(8.dp, Color(0xFFEDE9FE).copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = Primary600,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Không tìm thấy kết quả",
            fontFamily = EduMindFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = buildAnnotatedString {
                append("Rất tiếc, chúng tôi không tìm thấy khóa học nào phù hợp với từ khóa ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.onSurface)) {
                    append("\"$keyword\"")
                }
                append(".")
            },
            fontFamily = EduMindFontFamily,
            fontSize = 13.sp,
            color = colors.onSurfaceVariant.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        if (activeFilterCount > 0) {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.primaryContainer.copy(alpha = 0.7f))
                    .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onResetFilter)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Đặt lại bộ lọc ($activeFilterCount)",
                    fontFamily = EduMindFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimaryContainer
                )
            }
        }

        if (suggestedKeywords.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Danh mục gợi ý:",
                    fontFamily = EduMindFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestedKeywords.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                                .clickable { onKeywordClick(tag) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tag,
                                fontFamily = EduMindFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFEC4899))
                    )
                )
                .clickable { onExploreAllClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Khám phá tất cả khóa học",
                fontFamily = EduMindFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}
