package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ListingStatus
import com.example.data.model.MarketplaceListing
import com.example.data.model.Post
import com.example.data.model.PostMediaType
import com.example.data.model.PostVisibility
import com.example.data.model.PublicProfile
import com.example.data.model.SocialGroup
import com.example.data.model.UiState
import com.example.ui.components.CreatePostDialog
import com.example.ui.components.PostCard
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SocialBlue
import com.example.ui.viewmodel.SocialController
import com.example.util.ImageUtils
import com.example.util.SmartImage
import com.example.util.UserAvatar
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val marketCategories = listOf("All", "Vehicles", "Electronics", "Home & Garden", "Apparel", "Sports", "Hobbies")
private val groupCategories = listOf("Community", "Tech", "Photography", "Fitness", "Food", "Gaming")

@Composable
fun MarketplaceScreen(
    viewModel: SocialController,
    onMessageSeller: (PublicProfile, String) -> Unit
) {
    val state by viewModel.marketplaceListings.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedListing by remember { mutableStateOf<MarketplaceListing?>(null) }

    val listings = (state as? UiState.Success)?.data.orEmpty().filter { item ->
        val catOk = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
        val searchOk = search.isBlank() ||
            item.title.contains(search, ignoreCase = true) ||
            item.location.contains(search, ignoreCase = true)
        catOk && searchOk
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 165.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "market_header") {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Marketplace",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("sell_item_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sell")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search Marketplace...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        marketCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }
        }

        if (state is UiState.Loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(40.dp)) {
                    CircularProgressIndicator(color = SocialBlue)
                }
            }
        } else if (listings.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptySocialState(
                    icon = Icons.Default.Storefront,
                    title = "No listings yet",
                    subtitle = "List an item with a photo and price to sell locally on CircleBook Marketplace.",
                    actionLabel = "Create Listing",
                    onAction = { showCreateDialog = true }
                )
            }
        } else {
            items(listings, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .animateItem()
                        .clickable { selectedListing = item }
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        ) {
                            SmartImage(
                                imageRef = item.imageRef ?: "drawable:img_market_showcase",
                                contentDescription = item.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            androidx.compose.animation.AnimatedVisibility(
                                visible = item.parsedStatus() == ListingStatus.SOLD,
                                enter = scaleIn() + fadeIn(),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "SOLD",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = formatUsd(item.priceUsd),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = item.location,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateListingDialog(
            onDismiss = { showCreateDialog = false },
            onSubmit = { title, desc, price, cat, cond, loc, img ->
                viewModel.createListing(title, desc, price, cat, cond, loc, img)
                showCreateDialog = false
            }
        )
    }

    selectedListing?.let { listing ->
        ListingDetailDialog(
            listing = listing,
            isMine = listing.sellerId == viewModel.currentUserId,
            onDismiss = { selectedListing = null },
            onMessageSeller = {
                val seller = PublicProfile(
                    userId = listing.sellerId,
                    displayName = listing.sellerName,
                    avatarRef = listing.sellerAvatarRef
                )
                selectedListing = null
                onMessageSeller(seller, "Hi, is \"${listing.title}\" still available?")
            },
            onMarkSold = {
                viewModel.markListingSold(listing.id)
                selectedListing = null
            },
            onDelete = {
                viewModel.deleteListing(listing.id)
                selectedListing = null
            }
        )
    }
}

@Composable
private fun CreateListingDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, Double, String, String, String, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Electronics") }
    var condition by remember { mutableStateOf("Like New") }
    var imageRef by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch { imageRef = ImageUtils.encodeUriToDataUri(context, uri) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Marketplace Listing", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Item title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("listing_title_input")
                )
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text("Price (USD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("listing_price_input")
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (e.g. Austin, TX)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    marketCategories.drop(1).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf("New", "Like New", "Good", "Fair").forEach { cond ->
                        FilterChip(
                            selected = condition == cond,
                            onClick = { condition = cond },
                            label = { Text(cond) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (imageRef == null) "Select Photo" else "Photo Attached ✓")
                }
            }
        },
        confirmButton = {
            val parsedPrice = priceStr.toDoubleOrNull()
            Button(
                onClick = {
                    onSubmit(title, description, parsedPrice ?: 0.0, category, condition, location, imageRef)
                },
                enabled = title.trim().length >= 2 && parsedPrice != null && parsedPrice >= 0.0 && location.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                modifier = Modifier.testTag("publish_listing_button")
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ListingDetailDialog(
    listing: MarketplaceListing,
    isMine: Boolean,
    onDismiss: () -> Unit,
    onMessageSeller: () -> Unit,
    onMarkSold: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(listing.title, fontWeight = FontWeight.Bold)
                Text(
                    text = "${formatUsd(listing.priceUsd)} • ${listing.parsedStatus().label}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SocialBlue
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                SmartImage(
                    imageRef = listing.imageRef ?: "drawable:img_market_showcase",
                    contentDescription = listing.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Text("${listing.category} • ${listing.condition} • ${listing.location}", style = MaterialTheme.typography.labelMedium)
                if (listing.description.isNotBlank()) {
                    Text(listing.description, style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(
                        name = listing.sellerName,
                        avatarRef = listing.sellerAvatarRef,
                        modifier = Modifier.size(32.dp).clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Listed by ${listing.sellerName}", style = MaterialTheme.typography.labelLarge)
                }
            }
        },
        confirmButton = {
            if (isMine) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (listing.parsedStatus() != ListingStatus.SOLD) {
                        Button(
                            onClick = onMarkSold,
                            colors = ButtonDefaults.buttonColors(containerColor = OnlineGreen)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark Sold")
                        }
                    }
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            } else {
                Button(
                    onClick = onMessageSeller,
                    colors = ButtonDefaults.buttonColors(containerColor = SocialBlue)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Message Seller")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun GroupsScreen(
    viewModel: SocialController,
    onOpenGroup: (SocialGroup) -> Unit
) {
    val state by viewModel.groups.collectAsStateWithLifecycle()
    var showCreateGroup by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item(key = "groups_header") {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            text = "Groups",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Communities built around your interests",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateGroup = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("create_group_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create")
                    }
                }
            }
        }

        when (val s = state) {
            is UiState.Loading -> {
                item {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)) {
                        CircularProgressIndicator(color = SocialBlue)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptySocialState(
                        icon = Icons.Default.Group,
                        title = "Couldn't load groups",
                        subtitle = s.message
                    )
                }
            }
            is UiState.Success -> {
                if (s.data.isEmpty()) {
                    item {
                        EmptySocialState(
                            icon = Icons.Default.Group,
                            title = "Start a community",
                            subtitle = "Create a group for your hobby, neighborhood, or club and invite members.",
                            actionLabel = "Create Group",
                            onAction = { showCreateGroup = true }
                        )
                    }
                } else {
                    items(s.data, key = { it.id }) { group ->
                        GroupCard(
                            group = group,
                            viewModel = viewModel,
                            onClick = { onOpenGroup(group) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    if (showCreateGroup) {
        CreateGroupDialog(
            onDismiss = { showCreateGroup = false },
            onSubmit = { name, desc, cat ->
                viewModel.createGroup(name, desc, cat, null)
                showCreateGroup = false
            }
        )
    }
}

@Composable
private fun GroupCard(
    group: SocialGroup,
    viewModel: SocialController,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val members by viewModel.observeGroupMembers(group.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val isMember = members.any { it.userId == viewModel.currentUserId }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { onClick() }
    ) {
        Column {
            SmartImage(
                imageRef = group.coverRef.ifBlank { "drawable:img_default_cover" },
                contentDescription = group.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                contentScale = ContentScale.Crop
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(group.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${group.category} • ${group.membersCount} members",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (group.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = group.description,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                AnimatedContent(
                    targetState = isMember,
                    transitionSpec = { (scaleIn() + fadeIn()) togetherWith androidx.compose.animation.fadeOut() },
                    label = "group_membership_btn"
                ) { joined ->
                    if (joined) {
                        OutlinedButton(
                            onClick = { viewModel.leaveGroup(group) },
                            enabled = group.ownerId != viewModel.currentUserId
                        ) {
                            Text(if (group.ownerId == viewModel.currentUserId) "Admin" else "Joined")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.joinGroup(group) },
                            colors = ButtonDefaults.buttonColors(containerColor = SocialBlue)
                        ) {
                            Text("Join")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroupDetailScreen(
    groupId: String,
    viewModel: SocialController,
    onBack: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onOpenComments: (Post) -> Unit
) {
    val groupsState by viewModel.groups.collectAsStateWithLifecycle()
    val postsState by viewModel.feedPosts.collectAsStateWithLifecycle()
    val savedState by viewModel.savedPosts.collectAsStateWithLifecycle()
    val members by viewModel.observeGroupMembers(groupId).collectAsStateWithLifecycle(initialValue = emptyList())

    val group = (groupsState as? UiState.Success)?.data?.firstOrNull { it.id == groupId }
    val groupPosts = (postsState as? UiState.Success)?.data?.filter { it.groupId == groupId }.orEmpty()
    val savedIds = (savedState as? UiState.Success)?.data?.map { it.postId }?.toSet().orEmpty()
    val isMember = members.any { it.userId == viewModel.currentUserId }
    var showGroupPostDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item(key = "group_detail_header") {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(180.dp)) {
                        SmartImage(
                            imageRef = group?.coverRef?.ifBlank { "drawable:img_default_cover" } ?: "drawable:img_default_cover",
                            contentDescription = group?.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .padding(12.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                .align(Alignment.TopStart)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = group?.name ?: "Group",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${group?.category ?: "Community"} • ${group?.membersCount ?: members.size} members",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!group?.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(group?.description ?: "", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (group != null) {
                                Button(
                                    onClick = { if (isMember) viewModel.leaveGroup(group) else viewModel.joinGroup(group) },
                                    enabled = !isMember || group.ownerId != viewModel.currentUserId,
                                    colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        when {
                                            group.ownerId == viewModel.currentUserId -> "Group Admin"
                                            isMember -> "Leave Group"
                                            else -> "Join Group"
                                        }
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showGroupPostDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Write Post")
                            }
                        }
                    }
                }
            }
        }

        if (groupPosts.isEmpty()) {
            item {
                EmptySocialState(
                    icon = Icons.Default.Group,
                    title = "No posts in this group yet",
                    subtitle = "Start a conversation with members of ${group?.name ?: "this group"}.",
                    actionLabel = "Write First Post",
                    onAction = { showGroupPostDialog = true }
                )
            }
        } else {
            items(groupPosts, key = { it.id }) { post ->
                PostCard(
                    post = post,
                    currentUserId = viewModel.currentUserId,
                    isSaved = post.id in savedIds,
                    viewModel = viewModel,
                    onAuthorClick = onAuthorClick,
                    onGroupClick = {},
                    onOpenComments = onOpenComments,
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    if (showGroupPostDialog && group != null) {
        CreatePostDialog(
            initialPhotoMode = false,
            initialReelMode = false,
            initialFeelingMode = false,
            groupId = group.id,
            groupName = group.name,
            onDismiss = { showGroupPostDialog = false },
            onSubmit = { content, mediaRef, mediaType, bgKey, feeling, loc, _ ->
                viewModel.createPost(
                    content = content,
                    mediaRef = mediaRef,
                    mediaType = mediaType,
                    bgGradientKey = bgKey,
                    feeling = feeling,
                    locationTag = loc,
                    groupId = group.id,
                    groupName = group.name,
                    visibility = PostVisibility.PUBLIC
                )
                showGroupPostDialog = false
            }
        )
    }
}

@Composable
private fun CreateGroupDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Community") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Group", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("What is this group about?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    groupCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name, description, category) },
                enabled = name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = SocialBlue),
                modifier = Modifier.testTag("confirm_create_group_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatUsd(amount: Double): String =
    NumberFormat.getCurrencyInstance(Locale.US).format(amount)
