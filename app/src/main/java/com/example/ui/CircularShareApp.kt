package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ItemEntity
import com.example.data.local.MessageEntity
import com.example.data.local.RequestEntity
import com.example.data.local.UserEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CircularShareApp(viewModel: CircularShareViewModel) {
    val currentUserIdState by viewModel.currentUserIdFlow.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val showConfetti by viewModel.showConfetti.collectAsStateWithLifecycle()
    val selectedItem by viewModel.selectedItem.collectAsStateWithLifecycle()
    val activeRequest by viewModel.activeRequest.collectAsStateWithLifecycle()

    if (currentUserIdState == null) {
        LoginRegisterScreen(viewModel = viewModel)
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                bottomBar = {
                    CustomNavigationBar(
                        currentTab = currentTab,
                        onTabSelected = { viewModel.setTab(it) }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                        },
                        label = "tab_transition"
                    ) { targetTab ->
                        when (targetTab) {
                            "EXPLORE" -> ExploreScreen(viewModel)
                            "SHARES" -> MySharesScreen(viewModel)
                            "LEND" -> LendItemScreen(viewModel)
                            "PROFILE" -> ProfileDashboardScreen(viewModel)
                        }
                    }
                }
            }

            // Details Sheet / Dialog
            selectedItem?.let { item ->
                ItemDetailsBottomSheet(
                    item = item,
                    onDismiss = { viewModel.selectItem(null) },
                    onBorrowRequest = {
                        viewModel.submitBorrowRequest(item)
                        viewModel.selectItem(null)
                        viewModel.setTab("SHARES")
                    },
                    currentUserId = viewModel.currentUserId
                )
            }

            // Active Chat/QR Screen overlay
            activeRequest?.let { request ->
                TransactionFlowScreen(
                    request = request,
                    viewModel = viewModel,
                    onBack = { viewModel.selectRequest(null) }
                )
            }

            // Animated Sustainability Hero Confetti!
            if (showConfetti) {
                ConfettiExplosion(
                    onFinished = { viewModel.dismissConfetti() }
                )
            }
        }
    }
}

// ==========================================
// CUSTOM NAVIGATION BAR
// ==========================================
@Composable
fun CustomNavigationBar(
    currentTab: String,
    onTabSelected: (String) -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                NavigationItem("EXPLORE", "Keşfet", Icons.Default.Search, Icons.Outlined.Search, "tab_explore"),
                NavigationItem("SHARES", "Paylaşımlarım", Icons.Default.SwapHorizontalCircle, Icons.Outlined.SwapHorizontalCircle, "tab_shares"),
                NavigationItem("LEND", "Eşya Paylaş", Icons.Default.AddCircle, Icons.Outlined.AddCircle, "tab_lend"),
                NavigationItem("PROFILE", "Profilim", Icons.Default.Person, Icons.Outlined.Person, "tab_profile")
            )

            tabs.forEach { item ->
                val isSelected = currentTab == item.id
                val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                val scale by animateFloatAsState(if (isSelected) 1.15f else 1.0f, label = "tab_scale")

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .testTag(item.testTag)
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) { onTabSelected(item.id) }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .graphicsLayer(scaleX = scale, scaleY = scale)
                ) {
                    Icon(
                        imageVector = if (isSelected) item.activeIcon else item.inactiveIcon,
                        contentDescription = item.label,
                        tint = color,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = color
                    )
                    
                    Spacer(modifier = Modifier.height(2.dp))
                    AnimatedVisibility(
                        visible = isSelected,
                        enter = expandHorizontally(expandFrom = Alignment.CenterHorizontally),
                        exit = shrinkHorizontally(shrinkTowards = Alignment.CenterHorizontally)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

data class NavigationItem(
    val id: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
)

// ==========================================
// EXPLORE SCREEN (Keşfet)
// ==========================================
@Composable
fun ExploreScreen(viewModel: CircularShareViewModel) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedMapItem by viewModel.selectedMapItem.collectAsStateWithLifecycle()

    var isMapView by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // App Hero Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF2E7D32).copy(alpha = 0.15f), Color.Transparent)
                        )
                    )
                }
                .padding(top = 24.dp, start = 18.dp, end = 18.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CircularShare",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.SansSerif
                    )
                    Text(
                        text = "Mahalle Paylaşım Ağı 🌳",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Map / List Toggle Switch
                Button(
                    onClick = { isMapView = !isMapView },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("map_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isMapView) Icons.Default.List else Icons.Default.Map,
                        contentDescription = "Görünüm Değiştir",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isMapView) "Liste Görünümü" else "Haritada Gör",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            placeholder = { Text("Matkap, çadır, merdiven ara...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Ara") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Temizle")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .testTag("search_field"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        // Category Horizontal Row
        val categories = listOf("Tümü", "Aletler & DIY", "Kamp & Outdoor", "Bahçe & Ev", "Elektronik")
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                val isSelected = selectedCategory == cat
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable { viewModel.selectCategory(cat) }
                ) {
                    Text(
                        text = cat,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Main Content Area
        Box(modifier = Modifier.weight(1f)) {
            if (isMapView) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Stylized interactive Canvas Map
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        InteractiveNeighborhoodMap(
                            items = items,
                            selectedItem = selectedMapItem,
                            onPinSelected = { viewModel.selectMapItem(it) }
                        )
                    }

                    // Bottom item peek card if a map pin is tapped
                    AnimatedVisibility(
                        visible = selectedMapItem != null,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it }),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        selectedMapItem?.let { item ->
                            ItemSharingCard(
                                item = item,
                                onClick = { viewModel.selectItem(item) },
                                onActionClick = { viewModel.selectItem(item) }
                            )
                        }
                    }
                }
            } else {
                // List View
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Empty",
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Aradığınız kritere uygun eşya bulunamadı",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Lütfen farklı bir kategori seçin veya arama yapın.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items) { item ->
                            ItemSharingCard(
                                item = item,
                                onClick = { viewModel.selectItem(item) },
                                onActionClick = { viewModel.selectItem(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// Custom mapping helper
@Composable
fun Modifier.shadow(elevation: Dp, shape: androidx.compose.ui.graphics.Shape): Modifier {
    return this.graphicsLayer {
        this.shadowElevation = elevation.toPx()
        this.shape = shape
        this.clip = true
    }
}


// ==========================================
// INTERACTIVE NEIGHBORHOOD MAP (Canvas)
// ==========================================
@Composable
fun InteractiveNeighborhoodMap(
    items: List<ItemEntity>,
    selectedItem: ItemEntity?,
    onPinSelected: (ItemEntity?) -> Unit
) {
    // Pan coordinates state
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val mapGridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .background(Color(0xFFE8F0E3)) // Soft organic olive-green backing
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, _, _ ->
                    offsetX += pan.x
                    offsetY += pan.y
                }
            }
    ) {
        // Draw the map grid and features
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val centerX = width / 2f + offsetX
            val centerY = height / 2f + offsetY

            // 1. Draw Streets / Roads (Eco Theme)
            val streetStroke = Stroke(width = 24f, pathEffect = PathEffect.cornerPathEffect(40f))
            
            // Horizontal and Vertical intersecting streets
            drawLine(
                color = Color.White,
                start = Offset(0f, centerY - 80f),
                end = Offset(width, centerY - 80f),
                strokeWidth = 28f
            )
            drawLine(
                color = Color.White,
                start = Offset(centerX + 150f, 0f),
                end = Offset(centerX + 150f, height),
                strokeWidth = 28f
            )
            // Diagonal residential alleys
            drawLine(
                color = Color.White,
                start = Offset(0f, centerY + height / 3f),
                end = Offset(width, centerY - height / 4f),
                strokeWidth = 16f
            )
            
            // 2. Draw Geofence Radius around current user center (concentric green dash rings)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
            drawCircle(
                color = primaryColor.copy(alpha = 0.3f),
                radius = 180f,
                center = Offset(centerX, centerY),
                style = Stroke(width = 3f, pathEffect = dashEffect)
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.15f),
                radius = 350f,
                center = Offset(centerX, centerY),
                style = Stroke(width = 2f, pathEffect = dashEffect)
            )

            // 3. User Current Position Marker (Home icon base)
            drawCircle(
                color = primaryColor,
                radius = 16f,
                center = Offset(centerX, centerY)
            )
            drawCircle(
                color = Color.White,
                radius = 6f,
                center = Offset(centerX, centerY)
            )
        }

        // Draw Pins using compose elements overlaid over the Canvas for perfect clickability
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val width = constraints.maxWidth.toFloat()
            val height = constraints.maxHeight.toFloat()
            val centerX = width / 2f + offsetX
            val centerY = height / 2f + offsetY

            items.forEach { item ->
                // Map the offset to real coordinates
                val itemX = centerX + (item.latitudeOffset * 100000f)
                val itemY = centerY + (item.longitudeOffset * 100000f)

                // Render customized click pin
                Box(
                    modifier = Modifier
                        .offset(
                            x = (itemX / LocalContext.current.resources.displayMetrics.density).dp - 20.dp,
                            y = (itemY / LocalContext.current.resources.displayMetrics.density).dp - 40.dp
                        )
                        .size(40.dp)
                        .clickable { onPinSelected(item) },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        val pinColor = when (item.status) {
                            "AVAILABLE" -> Color(0xFF2E7D32) // Available (Green)
                            "REQUESTED" -> Color(0xFFE65100) // Requested (Orange)
                            else -> Color(0xFF555555) // Borrowed (Gray)
                        }

                        // Floating Mini Icon indicator
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .shadow(6.dp, CircleShape)
                                .background(pinColor, CircleShape)
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            val icon = when (item.imageIndex) {
                                1 -> Icons.Default.Build
                                2 -> Icons.Default.Terrain
                                3 -> Icons.Default.FormatAlignJustify
                                4 -> Icons.Default.HomeRepairService
                                else -> Icons.Default.CameraAlt
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = item.category,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        // Tiny triangular pointer
                        Canvas(modifier = Modifier.size(8.dp, 6.dp)) {
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, 0f)
                                lineTo(size.width / 2f, size.height)
                                close()
                            }
                            drawPath(
                                path = path,
                                color = when (item.status) {
                                    "AVAILABLE" -> Color(0xFF2E7D32)
                                    "REQUESTED" -> Color(0xFFE65100)
                                    else -> Color(0xFF555555)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Clear Map Button overlay
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    offsetX = 0f
                    offsetY = 0f
                    onPinSelected(null)
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Merkezle")
            }
        }
    }
}

// ==========================================
// ITEM SHARING CARD
// ==========================================
@Composable
fun ItemSharingCard(
    item: ItemEntity,
    onClick: () -> Unit,
    onActionClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("item_card_${item.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Category Tag
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = item.category,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Distance/Status Pill
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Distance",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${(100..800).random()} m", // Dynamic proximity feel
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Beautiful dynamic vector placeholder
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            Brush.sweepGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer
                                )
                            ),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val icon = when (item.imageIndex) {
                        1 -> Icons.Default.Build
                        2 -> Icons.Default.Cabin
                        3 -> Icons.Default.FormatAlignJustify
                        4 -> Icons.Default.HomeRepairService
                        else -> Icons.Default.CameraAlt
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = item.title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Title & Details
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.description,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sahibi: ${item.ownerName}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Spacer(modifier = Modifier.height(8.dp))

            // Action section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Deposit type indicator
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val badgeColor = when (item.depositType) {
                        "Ücretsiz" -> Color(0xFF2E7D32)
                        "Sembolik Takas" -> Color(0xFFD84315)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(badgeColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${item.depositType} (${item.depositDetail})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Borrow Button
                val isOwnItem = item.ownerId == "user_yusuf"
                
                Button(
                    onClick = { onActionClick() },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOwnItem) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                        contentColor = if (isOwnItem) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = if (isOwnItem) "Benim Eşyam" else "Ödünç İste",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ==========================================
// ITEM DETAILS SHEET
// ==========================================
@Composable
fun ItemDetailsBottomSheet(
    item: ItemEntity,
    onDismiss: () -> Unit,
    onBorrowRequest: () -> Unit,
    currentUserId: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.85f)
            .background(Color.Transparent),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        // Use a backdrop overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { onDismiss() }
        ) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .clickable(enabled = false) {}, // prevent click-through
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    // Pull handles
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(42.dp)
                            .height(5.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .padding(bottom = 14.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Eşya Detayları",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Kapat")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Hero Banner area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                        MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ),
                                RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when (item.imageIndex) {
                            1 -> Icons.Default.Build
                            2 -> Icons.Default.Terrain
                            3 -> Icons.Default.FormatAlignJustify
                            4 -> Icons.Default.HomeRepairService
                            else -> Icons.Default.CameraAlt
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = item.title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(72.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = item.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ) {
                            Text(
                                text = item.category,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                        ) {
                            Text(
                                text = "Geofence: ${item.geofenceRadius}m",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Açıklama",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.description,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Spacer(modifier = Modifier.height(14.dp))

                    // Owner section
                    Text(
                        text = "Paylaşan Komşu",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.ownerName.first().toString(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 18.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = item.ownerName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = "Puan", tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("4.9 Rating", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Deposit details
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Handshake,
                                contentDescription = "Anlaşma",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Paylaşım Şartı: ${item.depositType}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = item.depositDetail,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Final borrow CTA
                    val isOwnItem = item.ownerId == currentUserId
                    Button(
                        onClick = { if (!isOwnItem) onBorrowRequest() },
                        enabled = !isOwnItem && item.status == "AVAILABLE",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_request_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = if (isOwnItem) "Bu Sizin Eşyanız" else if (item.status != "AVAILABLE") "Şu An Ödünç Verilmiş" else "Ödünç Alma Talebi Gönder",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

// ==========================================
// MY SHARES SCREEN (Paylaşımlarım)
// ==========================================
@Composable
fun MySharesScreen(viewModel: CircularShareViewModel) {
    val myRequests by viewModel.myRequests.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf("BORROWED") } // "BORROWED" or "LENT"

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, start = 18.dp, end = 18.dp, bottom = 12.dp)
        ) {
            Text(
                text = "Paylaşımlarım",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Custom segment header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selectedTab == "BORROWED") MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { selectedTab = "BORROWED" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Ödünç Aldıklarım",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedTab == "BORROWED") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selectedTab == "LENT") MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { selectedTab = "LENT" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Paylaştıklarım",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedTab == "LENT") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter requests list
        val filteredRequests = myRequests.filter {
            if (selectedTab == "BORROWED") {
                it.borrowerId == viewModel.currentUserId
            } else {
                it.lenderId == viewModel.currentUserId
            }
        }

        if (filteredRequests.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SwapCalls,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (selectedTab == "BORROWED") "Ödünç aldığınız bir eşya yok" else "Paylaştığınız bir eşya yok",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (selectedTab == "BORROWED") "Haritayı açıp komşularınızdan matkap, çadır gibi eşyalar talep edebilirsiniz." else "Eşya Paylaş sekmesinden nadir kullandığınız eşyaları ekleyerek komşularınıza yardım edin!",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredRequests) { req ->
                    RequestTransactionCard(
                        request = req,
                        isLender = selectedTab == "LENT",
                        onClick = { viewModel.selectRequest(req) }
                    )
                }
            }
        }
    }
}

@Composable
fun RequestTransactionCard(
    request: RequestEntity,
    isLender: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("request_card_${request.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status tag
                val (statusText, statusBg, statusColor) = when (request.status) {
                    "PENDING" -> Triple("Onay Bekliyor", Color(0xFFFFF3E0), Color(0xFFE65100))
                    "APPROVED" -> Triple("Onaylandı (Kod Bekliyor)", Color(0xFFE8F5E9), Color(0xFF2E7D32))
                    "ACTIVE" -> Triple("Ödünç Alındı", Color(0xFFE3F2FD), Color(0xFF1565C0))
                    "COMPLETED" -> Triple("İade Edildi", Color(0xFFECEFF1), Color(0xFF455A64))
                    else -> Triple("Reddedildi", Color(0xFFFFEBEE), Color(0xFFC62828))
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Date label
                Text(
                    text = "5 dk önce",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (request.status == "ACTIVE") Icons.Default.Timer else Icons.Default.Handshake,
                        contentDescription = "Transaction",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.itemTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isLender) "Alan Komşu: ${request.borrowerName}" else "Veren Komşu: ${request.lenderName}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Message, contentDescription = "Chat", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Mesajlar ve QR Kod",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Icon(
                    imageVector = Icons.Default.ArrowForwardIos,
                    contentDescription = "Detay",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

// ==========================================
// TRANSACTION FLOW SCREEN (Chat, Handover, Return, QR)
// ==========================================
@Composable
fun TransactionFlowScreen(
    request: RequestEntity,
    viewModel: CircularShareViewModel,
    onBack: () -> Unit
) {
    val messages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    var messageText by remember { mutableStateOf("") }
    var showQrDialog by remember { mutableStateOf(false) }

    val isLender = request.lenderId == viewModel.currentUserId
    val neighborName = if (isLender) request.borrowerName else request.lenderName
    val neighborId = if (isLender) request.borrowerId else request.lenderId

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = request.itemTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Konuşma: $neighborName",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    // QR Action Button inside TopBar
                    if (request.status != "COMPLETED") {
                        IconButton(onClick = { showQrDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.QrCode,
                                contentDescription = "QR Kod Göster",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Transaction state guide ribbon
            TransactionStateRibbon(
                request = request,
                isLender = isLender,
                onQrClick = { showQrDialog = true },
                onApproveClick = { viewModel.approveRequest(request) },
                onRejectClick = { viewModel.rejectRequest(request) }
            )

            // Chat logs list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFFF1F5F0)) // custom soft backing for messaging
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    ChatBubble(msg = msg, currentUserId = viewModel.currentUserId)
                }
            }

            // Chat input row
            Surface(
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text("Mesajınızı yazın...") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        )
                    )

                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                viewModel.sendChatMessage(request.itemId, messageText, neighborId)
                                messageText = ""
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Gönder", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // QR Verification Dialog overlay
        if (showQrDialog) {
            QrCodeVerificationOverlay(
                request = request,
                isLender = isLender,
                onDismiss = { showQrDialog = false },
                onScanSuccess = {
                    if (request.status == "APPROVED") {
                        viewModel.confirmHandover(request)
                    } else if (request.status == "ACTIVE") {
                        viewModel.confirmReturn(request)
                    }
                    showQrDialog = false
                }
            )
        }
    }
}

@Composable
fun TransactionStateRibbon(
    request: RequestEntity,
    isLender: Boolean,
    onQrClick: () -> Unit,
    onApproveClick: () -> Unit = {},
    onRejectClick: () -> Unit = {}
) {
    val text = when (request.status) {
        "PENDING" -> if (isLender) "Komşunuz sizden bu eşyayı ödünç almak istiyor. Talebi onaylayın veya reddedin." else "Onay Bekliyor. Komşunuz müsait olduğunda talebi onaylayacaktır."
        "APPROVED" -> if (isLender) "Sizden eşyayı almaya gelecekler. Teslim ederken QR kodunu taratın." else "Talebiniz onaylandı! Eşyayı teslim almak için QR kodunuzu hazırlayın."
        "ACTIVE" -> if (isLender) "Eşya komşunuzda ödünç durumda. İade ederken QR kodu okutabilirsiniz." else "Eşya sizde! Kullanım bittikten sonra iade etmek için QR kodunuzu gösterin."
        else -> "İşlem tamamlandı veya sonlandırıldı. Sürdürülebilir paylaşımlar dileriz! 🌳"
    }

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Bilgi",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )

            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )

            if (request.status == "PENDING" && isLender) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onApproveClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp).testTag("approve_request_button")
                    ) {
                        Text("Onayla", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onRejectClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp).testTag("reject_request_button")
                    ) {
                        Text("Reddet", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (request.status == "APPROVED" || request.status == "ACTIVE") {
                Button(
                    onClick = onQrClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("QR Göster", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ChatBubble(msg: MessageEntity, currentUserId: String) {
    val isSystem = msg.senderId == "system"
    val isMe = msg.senderId == currentUserId

    if (isSystem) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = msg.messageText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Surface(
                color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                contentColor = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isMe) 16.dp else 0.dp,
                    bottomEnd = if (isMe) 0.dp else 16.dp
                ),
                shadowElevation = 1.dp,
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    if (!isMe) {
                        Text(
                            text = msg.senderName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = msg.messageText,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

// ==========================================
// QR CODE DIALOG SIMULATOR
// ==========================================
@Composable
fun QrCodeVerificationOverlay(
    request: RequestEntity,
    isLender: Boolean,
    onDismiss: () -> Unit,
    onScanSuccess: () -> Unit
) {
    // Backdrop
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .width(320.dp)
                .clickable(enabled = false) {} // prevent click-through
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (request.status == "APPROVED") "Teslim QR Kod Doğrulama" else "İade QR Kod Doğrulama",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Beautiful stylized visual QR Code Canvas
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 10f
                        val gap = 12f

                        // Draw QR standard corner frames
                        fun drawCorner(x: Float, y: Float) {
                            drawRect(Color.Black, Offset(x, y), Size(42f, 42f))
                            drawRect(Color.White, Offset(x + 10f, y + 10f), Size(22f, 22f))
                        }

                        drawCorner(0f, 0f)
                        drawCorner(size.width - 42f, 0f)
                        drawCorner(0f, size.height - 42f)

                        // Draw random organic qr dots pattern
                        val rand = java.util.Random(42) // deterministic
                        for (i in 0..12) {
                            for (j in 0..12) {
                                if (i < 4 && j < 4) continue
                                if (i > 8 && j < 4) continue
                                if (i < 4 && j > 8) continue

                                if (rand.nextBoolean()) {
                                    drawRect(
                                        color = if (rand.nextFloat() > 0.3f) Color.Black else Color(0xFF2E7D32),
                                        topLeft = Offset(i * size.width / 13f, j * size.height / 13f),
                                        size = Size(12f, 12f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "QR Kodu: ${request.qrCode}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Action Simulator Button
                Button(
                    onClick = onScanSuccess,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("verify_qr_button")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Doğrula")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (request.status == "APPROVED") "Teslim Almayı Simüle Et" else "İade Almayı Simüle Et",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(onClick = onDismiss) {
                    Text("Kapat")
                }
            }
        }
    }
}

// ==========================================
// LEND ITEM FORM (Eşya Paylaş)
// ==========================================
@Composable
fun LendItemScreen(viewModel: CircularShareViewModel) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Aletler & DIY") }
    var description by remember { mutableStateOf("") }
    var depositType by remember { mutableStateOf("Ücretsiz") }
    var depositDetail by remember { mutableStateOf("") }
    var sharingRadius by remember { mutableStateOf(500f) } // Slider (100m to 2000m)

    val categories = listOf("Aletler & DIY", "Kamp & Outdoor", "Bahçe & Ev", "Elektronik")
    val depositTypes = listOf("Ücretsiz", "Sembolik Takas", "Güvenli Paylaşım")

    var showDropdownCategory by remember { mutableStateOf(false) }
    var showDropdownDeposit by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(18.dp)
    ) {
        Text(
            text = "Eşya Paylaşım Formu",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
        )
        Text(
            text = "Kullanmadığınız eşyaları komşularınızla paylaşarak çevreye katkıda bulunun ve sürdürülebilirlik puanı kazanın!",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 18.dp)
        )

        // 1. Eşya Başlığı
        Text("Eşya Adı", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text("Örn: Bosch Kırıcı Darbeli Matkap") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .testTag("lend_title_input"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Kategori Seçimi (Simulated beautiful Custom selector row)
        Text("Kategori Seçin", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                val isSelected = category == cat
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable { category = cat }
                ) {
                    Text(
                        text = cat,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3. Eşya Açıklaması
        Text("Eşya Açıklaması", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            placeholder = { Text("Eşyanın durumu, varsa eksik parçaları veya özel kullanım ricalarınızı yazın...") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .testTag("lend_desc_input"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 4. Paylaşım Şartı
        Text("Paylaşım Şartı", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            depositTypes.forEach { type ->
                val isSelected = depositType == type
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .border(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { depositType = type }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = type,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text("Şart Detayı", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = depositDetail,
            onValueChange = { depositDetail = it },
            placeholder = {
                when (depositType) {
                    "Ücretsiz" -> Text("Örn: Özenli kullanılması yeterlidir.")
                    "Sembolik Takas" -> Text("Örn: Karşılığında bir paket Türk kahvesi kabul edilir.")
                    else -> Text("Örn: Kimlik fotokopisi veya sisteme kayıtlı olması.")
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .testTag("lend_deposit_detail_input"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 5. Geofence / Sharing Circle Radius Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Paylaşım Çapı / Geofence",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${sharingRadius.toInt()} metre",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Slider(
            value = sharingRadius,
            onValueChange = { sharingRadius = it },
            valueRange = 100f..2000f,
            steps = 19,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("radius_slider")
        )

        // Concentric Geofence Interactive preview inside Lend
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseRadius = 15f + (sharingRadius / 2000f) * 45f

                // Draw home marker
                drawCircle(color = Color(0xFF2E7D32), radius = 10f, center = Offset(cx, cy))

                // Concentric fading Geofence circles representing sharing diameter
                drawCircle(
                    color = Color(0xFF2E7D32).copy(alpha = 0.2f),
                    radius = baseRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
                )
                drawCircle(
                    color = Color(0xFF2E7D32).copy(alpha = 0.1f),
                    radius = baseRadius * 1.5f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f))
                )
            }
            Text(
                text = "Geofence sınırları içinde yaklaşık ${if (sharingRadius < 500f) "12" else if (sharingRadius < 1200f) "45" else "120"} komşu aktif.",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Publish Submit Action Button
        Button(
            onClick = {
                if (title.isNotBlank() && description.isNotBlank()) {
                    viewModel.publishNewItem(
                        title = title,
                        category = category,
                        description = description,
                        depositType = depositType,
                        depositDetail = if (depositDetail.isNotBlank()) depositDetail else "Gerekli detay belirtilmedi.",
                        geofenceRadius = sharingRadius.toInt()
                    )
                    // Reset fields
                    title = ""
                    description = ""
                    depositDetail = ""
                    // Route to Explore to view our newly added item!
                    viewModel.setTab("EXPLORE")
                }
            },
            enabled = title.isNotBlank() && description.isNotBlank(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("publish_item_button")
        ) {
            Icon(Icons.Default.CloudUpload, contentDescription = "Eşya Paylaş")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Uygulama Ağında Yayınla", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}

// ==========================================
// PROFILE DASHBOARD SCREEN (Profilim)
// ==========================================
@Composable
fun ProfileDashboardScreen(viewModel: CircularShareViewModel) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 12.dp)
        ) {
            Text(
                text = "Sürdürülebilirlik Profili",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        user?.let { u ->
            // Avatar and Name Panel
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = u.name.first().toString(),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Column {
                        Text(
                            text = u.name,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = "Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Onaylı Çevre Dostu Komşu", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = u.address,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stat Cards Grid Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    title = "Sürdürülebilirlik Puanı",
                    value = "${u.sustainabilityScore} SP",
                    icon = Icons.Default.Eco,
                    color = Color(0xFF2E7D32),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "CO2 Tasarrufu",
                    value = String.format("%.1f kg", u.co2SavedKg),
                    icon = Icons.Default.CloudQueue,
                    color = Color(0xFF0288D1),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Paylaşılan Eşya",
                    value = "${u.itemsSharedCount} Adet",
                    icon = Icons.Default.Handshake,
                    color = Color(0xFFD84315),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Sustainability Progress Chart (Custom Canvas line graph)
            Text(
                text = "Haftalık CO2 Tasarrufu İlerlemesi (kg)",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                CarbonSavingsLineChart()
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Sustainability Badges (Rozetler)
            Text(
                text = "Kazanılan Rozetler",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            val badges = listOf(
                BadgeItem("Tohum", "İlk eşyanızı başarıyla paylaştınız.", Icons.Default.Eco, Color(0xFF81C784), true),
                BadgeItem("Doğa Dostu", "Ulaşım ve üretime engel olarak 10kg+ CO2 kurtardınız.", Icons.Default.NaturePeople, Color(0xFF4CAF50), true),
                BadgeItem("Yeşil Elçi", "3 farklı komşunuzla etkileşime geçtiniz.", Icons.Default.Share, Color(0xFF2E7D32), true),
                BadgeItem("Kahraman", "Eşyayı tam vaktinde hasarsız iade ettiniz.", Icons.Default.WorkspacePremium, Color(0xFFFFB300), u.sustainabilityScore > 200)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                badges.forEach { badge ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .graphicsLayer(alpha = if (badge.unlocked) 1.0f else 0.45f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(badge.color.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = badge.icon,
                                    contentDescription = badge.title,
                                    tint = badge.color,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = badge.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    if (badge.unlocked) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Unlocked",
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = badge.description,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Logout Action
            Button(
                onClick = { viewModel.logout() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("logout_button")
            ) {
                Icon(Icons.Default.Logout, contentDescription = "Çıkış Yap")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Çıkış Yap", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(30.dp))
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                lineHeight = 11.sp,
                maxLines = 2
            )
        }
    }
}

@Composable
fun CarbonSavingsLineChart() {
    val points = listOf(10f, 18f, 28f, 35f, 42.5f)
    val labels = listOf("1.Hafta", "2.Hafta", "3.Hafta", "4.Hafta", "5.Hafta")
    val primaryColor = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 20.dp, bottom = 15.dp, start = 24.dp, end = 24.dp)
    ) {
        val width = size.width
        val height = size.height
        val sizePoints = points.size

        val spacingX = width / (sizePoints - 1)
        val maxVal = 50f

        // Draw background grid lines
        for (i in 0..4) {
            val gy = height - (i * height / 4f)
            drawLine(
                color = Color.LightGray.copy(alpha = 0.3f),
                start = Offset(0f, gy),
                end = Offset(width, gy),
                strokeWidth = 2f
            )
        }

        // Generate Line Path
        val path = Path()
        val fillPath = Path()

        for (i in 0 until sizePoints) {
            val cx = i * spacingX
            val cy = height - ((points[i] / maxVal) * height)

            if (i == 0) {
                path.moveTo(cx, cy)
                fillPath.moveTo(cx, height)
                fillPath.lineTo(cx, cy)
            } else {
                path.lineTo(cx, cy)
                fillPath.lineTo(cx, cy)
            }

            if (i == sizePoints - 1) {
                fillPath.lineTo(cx, height)
                fillPath.close()
            }

            // Draw individual dots
            drawCircle(
                color = primaryColor,
                radius = 8f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White,
                radius = 4f,
                center = Offset(cx, cy)
            )
        }

        // Draw glowing gradient beneath line
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(primaryColor.copy(alpha = 0.3f), Color.Transparent)
            )
        )

        // Draw main line path
        drawPath(
            path = path,
            color = primaryColor,
            style = Stroke(width = 5f, pathEffect = PathEffect.cornerPathEffect(30f))
        )
    }
}

data class BadgeItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val color: Color,
    val unlocked: Boolean
)

// ==========================================
// CONFETTI PARTY ANIMATION (Sürdürülebilirlik Kahramanı)
// ==========================================
@Composable
fun ConfettiExplosion(onFinished: () -> Unit) {
    val particles = remember {
        List(150) {
            ConfettiParticle(
                x = 0.5f,
                y = 0.4f,
                vx = (Random.nextFloat() - 0.5f) * 0.12f,
                vy = (Random.nextFloat() - 0.7f) * 0.14f,
                color = listOf(Color(0xFF4CAF50), Color(0xFFFFD700), Color(0xFFFF5722), Color(0xFF00BCD4)).random(),
                size = Random.nextInt(8, 20).toFloat()
            )
        }
    }

    var animateTime by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        for (i in 1..90) {
            delay(33) // ~30 fps
            particles.forEach { p ->
                p.x += p.vx
                p.y += p.vy
                p.vy += 0.003f // simulated gravity
                p.vx *= 0.98f // drag
            }
            animateTime = i
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            particles.forEach { p ->
                val px = p.x * w
                val py = p.y * h

                if (px in 0f..w && py in 0f..h) {
                    drawCircle(
                        color = p.color,
                        radius = p.size,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Centered Trophy badge celebration
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .shadow(12.dp, CircleShape)
                    .background(Color(0xFFFFD700), CircleShape)
                    .border(4.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = "Trophy",
                    tint = Color(0xFFD84315),
                    modifier = Modifier.size(54.dp)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Tebrikler Komşu! 🎉",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Sürdürülebilirlik Kahramanı Rozeti Kazandınız!",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFA5D6A7),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Eşyayı güvenle iade ettiniz.\n+50 Sürdürülebilirlik Puanı ve +12.4kg CO2 Tasarrufu eklendi.",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}

class ConfettiParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val size: Float
)
