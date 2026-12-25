package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountListing
import com.example.data.ArtTheme
import com.example.data.BindMethod
import com.example.data.CurrencyCode
import com.example.data.ListingDraft
import com.example.ui.components.ArtThemeBanner
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.GoldSecondary

@Composable
fun SellListingScreen(
    existingListing: AccountListing?,
    isAdmin: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (ListingDraft) -> Unit,
) {
    BackHandler(onBack = onBack)

    var title by remember { mutableStateOf(existingListing?.title.orEmpty()) }
    var ffUid by remember { mutableStateOf(existingListing?.ffUid.orEmpty()) }
    var levelText by remember { mutableStateOf(existingListing?.level?.toString() ?: "65") }
    var evoGunsText by remember { mutableStateOf(existingListing?.evoGunsCount?.toString() ?: "2") }
    var bundlesText by remember { mutableStateOf(existingListing?.bundlesCount?.toString() ?: "50") }
    var diamondsText by remember { mutableStateOf(existingListing?.diamondsCount?.toString() ?: "0") }
    var likesText by remember { mutableStateOf(existingListing?.likesCount?.toString() ?: "5000") }
    var kdText by remember { mutableStateOf(existingListing?.kdRatio?.toString() ?: "3.5") }
    var highlightsText by remember { mutableStateOf(existingListing?.primeHighlights?.joinToString(", ").orEmpty()) }
    var bindMethod by remember { mutableStateOf(existingListing?.parsedBind ?: BindMethod.GOOGLE) }
    var priceText by remember {
        mutableStateOf(
            existingListing?.priceAmount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
        )
    }
    var currency by remember { mutableStateOf(existingListing?.parsedCurrency ?: CurrencyCode.USD) }
    var description by remember { mutableStateOf(existingListing?.description.orEmpty()) }
    var artTheme by remember { mutableStateOf(existingListing?.parsedArt ?: ArtTheme.GRANDMASTER) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("sell_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (existingListing == null) "List Free Fire ID" else "Edit Listing",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Button(
                        onClick = {
                            val cleanTitle = title.trim()
                            val cleanUid = ffUid.trim()
                            val level = levelText.trim().toLongOrNull()
                            val evoGuns = evoGunsText.trim().toLongOrNull() ?: 0L
                            val bundles = bundlesText.trim().toLongOrNull() ?: 0L
                            val diamonds = diamondsText.trim().toLongOrNull() ?: 0L
                            val likes = likesText.trim().toLongOrNull() ?: 0L
                            val kd = kdText.trim().toDoubleOrNull()
                            val price = priceText.trim().toDoubleOrNull()
                            val highlights = highlightsText
                                .split(",")
                                .map { it.trim().take(40) }
                                .filter { it.isNotEmpty() }
                                .take(8)

                            validationError = when {
                                cleanTitle.length !in 3..80 -> "Title must be 3 to 80 characters."
                                !cleanUid.matches(Regex("^[a-zA-Z0-9]{5,16}$")) -> "FF UID must be 5 to 16 letters or digits."
                                level == null || level !in 1L..100L -> "Level must be between 1 and 100."
                                evoGuns !in 0L..100L -> "Evo guns must be 0 to 100."
                                bundles !in 0L..1000L -> "Bundles must be 0 to 1,000."
                                diamonds !in 0L..1_000_000L -> "Diamonds must be 0 to 1,000,000."
                                likes !in 0L..10_000_000L -> "Likes must be 0 to 10,000,000."
                                kd == null || kd !in 0.0..50.0 -> "Enter a valid K/D ratio (0–50)."
                                price == null || price <= 0.0 || price > 1_000_000.0 -> "Enter a valid asking price."
                                description.trim().length > 600 -> "Description must be 600 characters or less."
                                else -> null
                            }

                            if (validationError == null && level != null && kd != null && price != null) {
                                onSubmit(
                                    ListingDraft(
                                        title = cleanTitle,
                                        ffUid = cleanUid,
                                        level = level,
                                        evoGunsCount = evoGuns,
                                        bundlesCount = bundles,
                                        diamondsCount = diamonds,
                                        likesCount = likes,
                                        kdRatio = kd,
                                        primeHighlights = highlights,
                                        bindMethod = bindMethod,
                                        priceAmount = price,
                                        currency = currency,
                                        description = description.trim(),
                                        artTheme = artTheme,
                                    )
                                )
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FlamePrimary, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("publish_listing_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = when {
                                existingListing != null -> "Save Changes"
                                isAdmin -> "Publish Live"
                                else -> "Submit for Approval"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Card cover selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "COVER ARTWORK",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArtTheme.entries.forEach { theme ->
                        val selected = theme == artTheme
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) FlamePrimary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(4f / 3f)
                                .clickable { artTheme = theme }
                                .testTag("art_theme_${theme.name.lowercase()}"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ArtThemeBanner(
                                    artTheme = theme,
                                    contentDescription = theme.label,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = FlamePrimary,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 80) title = it
                    validationError = null
                },
                label = { Text("Listing Title *") },
                placeholder = { Text("e.g. S2 Sakura + Max Draco AK") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sell_title_input"),
            )

            OutlinedTextField(
                value = ffUid,
                onValueChange = {
                    if (it.length <= 16) ffUid = it.filter { c -> c.isLetterOrDigit() }
                    validationError = null
                },
                label = { Text("Free Fire UID *") },
                placeholder = { Text("1948275631") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sell_uid_input"),
            )

            // Price & Currency
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        validationError = null
                    },
                    label = { Text("Asking Price *") },
                    prefix = { Text("${currency.symbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sell_price_input"),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CurrencyCode.entries.forEach { code ->
                    FilterChip(
                        selected = currency == code,
                        onClick = { currency = code },
                        label = { Text("${code.symbol} ${code.name}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = GoldSecondary,
                        ),
                    )
                }
            }

            // Numeric stats rows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = levelText,
                    onValueChange = { levelText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Level") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = kdText,
                    onValueChange = { kdText = it.take(5) },
                    label = { Text("BR K/D") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = evoGunsText,
                    onValueChange = { evoGunsText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Evo Guns") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = bundlesText,
                    onValueChange = { bundlesText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Bundles") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = diamondsText,
                    onValueChange = { diamondsText = it.filter(Char::isDigit).take(7) },
                    label = { Text("Diamonds") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = likesText,
                    onValueChange = { likesText = it.filter(Char::isDigit).take(8) },
                    label = { Text("Likes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Bind Method
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "PRIMARY BIND METHOD",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BindMethod.entries.forEach { method ->
                        FilterChip(
                            selected = bindMethod == method,
                            onClick = { bindMethod = method },
                            label = { Text(method.label) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = highlightsText,
                onValueChange = { highlightsText = it },
                label = { Text("Rare Highlights (comma separated)") },
                placeholder = { Text("Draco AK Max, Red Criminal, Cobra MP40") },
                supportingText = { Text("Up to 8 tags") },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 600) description = it },
                label = { Text("Vault Notes & Transfer Info") },
                placeholder = { Text("Describe elite passes, gun skins, clean bind status…") },
                supportingText = { Text("${description.length}/600") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.safety_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
