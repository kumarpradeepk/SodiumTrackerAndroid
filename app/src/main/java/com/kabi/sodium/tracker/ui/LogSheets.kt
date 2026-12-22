package com.kabi.sodium.tracker.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.kabi.sodium.tracker.ui.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.billing.BillingManager
import com.kabi.sodium.tracker.data.CustomFood
import com.kabi.sodium.tracker.data.FatSecretService
import com.kabi.sodium.tracker.data.FoodItem
import com.kabi.sodium.tracker.data.Meal
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.data.PinchRepository
import com.kabi.sodium.tracker.data.PremiumAccessPolicy
import com.kabi.sodium.tracker.data.PremiumFeature
import com.kabi.sodium.tracker.data.RemoteFood
import com.kabi.sodium.tracker.data.SodiumConverter
import com.kabi.sodium.tracker.data.SodiumInputUnit
import com.kabi.sodium.tracker.data.toastLine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogSheet(repository: PinchRepository, billing: BillingManager, ui: UiState) {
    val p = LocalPinchPalette.current
    var query by remember { mutableStateOf("") }
    var remote by remember { mutableStateOf<List<RemoteFood>>(emptyList()) }
    var remoteLoading by remember { mutableStateOf(false) }
    var remoteError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(query, billing.isPremium) {
        remote = emptyList(); remoteError = false
        remoteLoading = false
        if (!billing.isPremium) return@LaunchedEffect
        val searchedQuery = query.trim()
        if (searchedQuery.length < 2) {
            Log.d(FatSecretService.LOG_TAG, "search skipped: query too short (${searchedQuery.length} character(s))")
            return@LaunchedEffect
        }
        if (!FatSecretService.isEnabled) {
            Log.w(FatSecretService.LOG_TAG, FatSecretService.configurationSummary("search skipped"))
            return@LaunchedEffect
        }
        delay(350)
        remoteLoading = true
        try {
            val results = FatSecretService.search(searchedQuery)
            if (query.trim() == searchedQuery) remote = results
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (query.trim() == searchedQuery) {
                Log.e(FatSecretService.LOG_TAG, "showing online-search error for current query", error)
                remoteError = true
            }
        } finally {
            if (query.trim() == searchedQuery) remoteLoading = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = { ui.overlay = null },
        sheetState = sheetState,
        containerColor = p.card,
        contentColor = p.ink,
        scrimColor = p.scrim,
        dragHandle = { Box(Modifier.padding(top = 10.dp).size(44.dp, 5.dp).background(p.grain, RoundedCornerShape(50))) },
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 760.dp).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            SheetHeader("Log a food") { ui.overlay = null }
            if (!billing.isPremium) {
                androidx.compose.material3.TextButton(onClick = { ui.requirePlus(PlusReason.SEARCH) }) {
                    Text("Search foods with Plus", color = p.brand)
                }
                Text("One free food per day · Enter sodium or browse below", color = p.ink2, fontSize = 12.sp)
            } else PinchField(
                query,
                { query = it },
                "SEARCH",
                "Soup, pizza, yogurt…",
                Modifier.fillMaxWidth().padding(top = 12.dp),
                onFocus = { scope.launch { sheetState.expand() } },
            )

            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionCard("Quick log", "Enter sodium", Icons.Rounded.AutoAwesome, Modifier.weight(1f)) {
                    ui.overlay = PinchOverlay.QuickLog(query)
                }
                ActionCard("New food", if (billing.isPremium) "Unlimited shelf" else "${(PremiumAccessPolicy.FREE_CUSTOM_FOOD_LIMIT - repository.customFoods.size).coerceAtLeast(0)} free slots left", Icons.Rounded.Add, Modifier.weight(1f)) {
                    if (PremiumAccessPolicy.allows(PremiumFeature.UNLIMITED_CUSTOM_FOODS, billing.isPremium, repository.customFoods.size)) ui.overlay = PinchOverlay.CreateFood
                    else ui.requirePlus(PlusReason.SHELF)
                }
            }

            Column(Modifier.padding(top = 10.dp).verticalScroll(rememberScrollState())) {
                if (!billing.isPremium || query.isBlank()) {
                    val favorites = repository.favoriteFoods()
                    if (favorites.isNotEmpty()) FoodSection("FAVORITES", favorites) { food -> repository.recordLookup(); ui.overlay = PinchOverlay.Portion(food) }
                    if (repository.customFoods.isNotEmpty()) FoodSection("YOUR SHELF", repository.customFoods.map { it.asFoodItem() }) { food -> repository.recordLookup(); ui.overlay = PinchOverlay.Portion(food) }
                    repository.shelfBands().forEach { (label, foods) -> FoodSection(label, foods) { food -> repository.recordLookup(); ui.overlay = PinchOverlay.Portion(food) } }
                } else {
                    val local = repository.search(query)
                    if (local.isNotEmpty()) FoodSection("PINCH SHELF", local) { food -> repository.recordLookup(); ui.overlay = PinchOverlay.Portion(food) }
                    if (FatSecretService.isEnabled) {
                        SectionKicker("NUTRITION DATABASE", Modifier.padding(top = 18.dp, bottom = 7.dp))
                        when {
                            remoteLoading -> Text("Searching verified servings…", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp, modifier = Modifier.padding(16.dp))
                            remoteError -> Text("Online search is taking a break. Local results still work.", color = p.coral, fontFamily = PinchBodyFont, fontSize = 12.5.sp, modifier = Modifier.padding(16.dp))
                            else -> remote.forEach { food ->
                                RemoteFoodRow(food, billing.isPremium) {
                                    if (!PremiumAccessPolicy.allows(PremiumFeature.REMOTE_FOOD_LOGGING, billing.isPremium)) {
                                        ui.requirePlus(PlusReason.SEARCH)
                                        return@RemoteFoodRow
                                    }
                                    scope.launch {
                                        remoteLoading = true
                                        runCatching { FatSecretService.details(food.id) }
                                            .onSuccess { detail -> repository.recordLookup(); ui.overlay = PinchOverlay.Portion(detail) }
                                            .onFailure { ui.showToast("Couldn’t open that serving", "Try another result or quick-log the label.") }
                                        remoteLoading = false
                                    }
                                }
                            }
                        }
                    }
                    if (local.isEmpty() && remote.isEmpty() && !remoteLoading) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Search, null, tint = p.ink3, modifier = Modifier.size(34.dp))
                            Text("No match for “${query.trim()}”", color = p.ink2, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                            Text("Try soup, pizza or ramen — or enter the mg yourself.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                            Text("Quick log instead", color = p.brand, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.padding(top = 14.dp).clickable { ui.overlay = PinchOverlay.QuickLog(query) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPinchPalette.current
    PinchCard(modifier.clickable(onClick = onClick), androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Icon(icon, null, tint = p.brand, modifier = Modifier.size(28.dp).background(p.brandSoft, RoundedCornerShape(9.dp)).padding(5.dp))
        Text(title, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.padding(top = 8.dp))
        Text(subtitle, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun FoodSection(title: String, foods: List<FoodItem>, onPick: (FoodItem) -> Unit) {
    SectionKicker(title, Modifier.padding(top = 15.dp, bottom = 7.dp))
    PinchCard(Modifier.fillMaxWidth()) {
        foods.forEach { food -> FoodRow(food) { onPick(food) } }
    }
}

@Composable
private fun FoodRow(food: FoodItem, onClick: () -> Unit) {
    val p = LocalPinchPalette.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        FoodIconTile(food.category)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(food.name, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(food.serving, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp)
        }
        Text("${PinchFormat.mg(food.mg)} mg", color = p.tone(food.mg), fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
    }
}

@Composable
private fun RemoteFoodRow(food: RemoteFood, isPremium: Boolean, onClick: () -> Unit) {
    val p = LocalPinchPalette.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Search, null, tint = p.brand, modifier = Modifier.size(34.dp).background(p.brandSoft, RoundedCornerShape(10.dp)).padding(8.dp))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(food.name, color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(food.subtitle, color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp, maxLines = 1)
        }
        Text(if (isPremium) "Open" else "PLUS", color = p.brand, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortionSheet(repository: PinchRepository, billing: BillingManager, ui: UiState, overlay: PinchOverlay.Portion) {
    val p = LocalPinchPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val food = overlay.food
    var servings by remember(food.id) { mutableStateOf(1.0) }
    var meal by remember(food.id) { mutableStateOf(Meal.auto()) }
    val total = (food.mg * servings).toInt()
    val favorite = repository.favoriteIds.contains(food.id)

    ModalBottomSheet(
        onDismissRequest = { ui.overlay = if (overlay.returnToLog) PinchOverlay.Log else null },
        sheetState = sheetState,
        containerColor = p.card, contentColor = p.ink, scrimColor = p.scrim,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(food.name, color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text("Per ${food.serving}, ${PinchFormat.mg(food.mg)} mg sodium", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp)
                }
                IconButton(onClick = {
                    if (!repository.toggleFavorite(food, billing.isPremium)) ui.requirePlus(PlusReason.SHELF)
                }, modifier = Modifier.background(p.chip, CircleShape)) {
                    Icon(if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, PinchLocalization.resolve("Favorite"), tint = p.coral)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                StepButton("−") { servings = (servings - .5).coerceAtLeast(.5) }
                Column(Modifier.width(120.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${PinchFormat.servings(servings)}×", color = p.ink, fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp)
                    Text("${food.serving} each", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp)
                }
                StepButton("+") { servings = (servings + .5).coerceAtMost(4.0) }
            }
            Column(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "${PinchFormat.mg(total)} mg",
                    color = p.tone(total), fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                )
                Text(
                    "${(total.toDouble() / repository.goal * 100).toInt()}% of daily budget",
                    color = p.ink3, fontFamily = PinchBodyFont, fontSize = 11.5.sp,
                )
            }
            PinchSegmented(Meal.entries.map { it to it.label }, meal, { meal = it })
            val remoteLocked = food.id.startsWith(FatSecretService.ID_PREFIX) &&
                !PremiumAccessPolicy.allows(PremiumFeature.REMOTE_FOOD_LOGGING, billing.isPremium)
            PinchPrimaryButton(if (remoteLocked) "Unlock FatSecret logging" else "Add ${PinchFormat.mg(total)} mg", {
                if (!repository.logFood(food, servings, meal, ui.selectedDay(), billing.isPremium)) {
                    ui.requirePlus(if (remoteLocked) PlusReason.SEARCH else PlusReason.DAILY)
                    return@PinchPrimaryButton
                }
                ui.overlay = null
                ui.showToast("${food.name}, ${PinchFormat.mg(total)} mg", toastLine(total))
            }, Modifier.padding(top = 16.dp), height = 52.dp)
        }
    }
}

@Composable
private fun StepButton(symbol: String, onClick: () -> Unit) {
    val p = LocalPinchPalette.current
    Text(
        symbol, color = p.ink2, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 22.sp,
        modifier = Modifier.background(p.sunk, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogSheet(repository: PinchRepository, billing: BillingManager, ui: UiState, prefillName: String) {
    val p = LocalPinchPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(prefillName) }
    var amount by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(SodiumInputUnit.SODIUM_MILLIGRAMS) }
    var meal by remember { mutableStateOf(Meal.auto()) }
    var favorite by remember { mutableStateOf(false) }
    val mg = SodiumConverter.sodiumMilligrams(amount, unit) ?: 0
    val valid = name.trim().isNotEmpty() && mg > 0

    ModalBottomSheet(onDismissRequest = { ui.overlay = null }, sheetState = sheetState, containerColor = p.card, contentColor = p.ink, scrimColor = p.scrim) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
            SheetHeader("Quick log") { ui.overlay = null }
            Text("Know the number? Skip the search.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp)
            PinchSegmented(
                listOf(SodiumInputUnit.SODIUM_MILLIGRAMS to "Sodium mg", SodiumInputUnit.SALT_GRAMS to "Salt g"),
                unit, { unit = it }, Modifier.padding(top = 14.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PinchField(name, { name = it }, "WHAT", "Diner omelette", Modifier.weight(1f))
                PinchField(amount, { amount = it.filter { char -> char.isDigit() || char == '.' || char == ',' } }, if (unit == SodiumInputUnit.SALT_GRAMS) "SALT G" else "SODIUM MG", "0", Modifier.width(130.dp), numeric = true, decimal = unit == SodiumInputUnit.SALT_GRAMS)
            }
            if (unit == SodiumInputUnit.SALT_GRAMS && mg > 0) Text("That is about ${PinchFormat.mg(mg)} mg sodium.", color = p.brand, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, modifier = Modifier.padding(top = 7.dp))
            PinchSegmented(Meal.entries.map { it to it.label }, meal, { meal = it }, Modifier.padding(top = 12.dp))
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FavoriteBorder, null, tint = p.coral, modifier = Modifier.size(18.dp))
                Text("Pin to favorites too", color = p.ink, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
                PinchSwitch(favorite) { desired ->
                    if (desired && !PremiumAccessPolicy.allows(PremiumFeature.UNLIMITED_CUSTOM_FOODS, billing.isPremium, repository.customFoods.size)) ui.requirePlus(PlusReason.SHELF)
                    else favorite = desired
                }
            }
            PinchPrimaryButton("Log it", {
                if (!repository.quickLog(name, mg, meal, ui.selectedDay(), favorite, billing.isPremium)) ui.requirePlus(if (repository.canLog(ui.selectedDay(), billing.isPremium)) PlusReason.SHELF else PlusReason.DAILY)
                else {
                    ui.overlay = null
                    ui.showToast("${name.trim()}, ${PinchFormat.mg(mg)} mg", if (favorite) "Logged and pinned to favorites." else toastLine(mg))
                }
            }, Modifier.padding(top = 16.dp), enabled = valid, height = 52.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateFoodSheet(repository: PinchRepository, billing: BillingManager, ui: UiState) {
    val p = LocalPinchPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var serving by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(SodiumInputUnit.SODIUM_MILLIGRAMS) }
    var showMacros by remember { mutableStateOf(false) }
    var calories by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    val mg = SodiumConverter.sodiumMilligrams(amount, unit) ?: 0

    ModalBottomSheet(onDismissRequest = { ui.overlay = null }, sheetState = sheetState, containerColor = p.card, contentColor = p.ink, scrimColor = p.scrim) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp)) {
            SheetHeader("New food") { ui.overlay = null }
            Text("Goes on your shelf — searchable forever.", color = p.ink3, fontFamily = PinchBodyFont, fontSize = 12.5.sp)
            PinchField(name, { name = it }, "NAME", "Mom’s marinara", Modifier.fillMaxWidth().padding(top = 14.dp))
            PinchSegmented(listOf(SodiumInputUnit.SODIUM_MILLIGRAMS to "Sodium mg", SodiumInputUnit.SALT_GRAMS to "Salt g"), unit, { unit = it }, Modifier.padding(top = 12.dp))
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PinchField(serving, { serving = it }, "SERVING", "1 cup", Modifier.weight(1f))
                PinchField(amount, { amount = it.filter { char -> char.isDigit() || char == '.' || char == ',' } }, if (unit == SodiumInputUnit.SALT_GRAMS) "SALT G" else "SODIUM MG", "0", Modifier.weight(1f), numeric = true, decimal = unit == SodiumInputUnit.SALT_GRAMS, highlighted = true)
            }
            if (unit == SodiumInputUnit.SALT_GRAMS && mg > 0) Text("Stored as ${PinchFormat.mg(mg)} mg sodium per serving.", color = p.brand, fontFamily = PinchBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, modifier = Modifier.padding(top = 7.dp))
            Text(if (showMacros) "Hide calories & macros" else "Add calories & macros (optional)", color = p.brand, fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.padding(top = 12.dp).clickable { showMacros = !showMacros })
            if (showMacros) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("KCAL" to calories, "CARBS" to carbs, "PROTEIN" to protein, "FAT" to fat).forEachIndexed { index, pair ->
                    PinchField(pair.second, { value -> when (index) { 0 -> calories = value.filter(Char::isDigit); 1 -> carbs = value.filter(Char::isDigit); 2 -> protein = value.filter(Char::isDigit); else -> fat = value.filter(Char::isDigit) } }, pair.first, "0", Modifier.weight(1f), numeric = true)
                }
            }
            PinchPrimaryButton("Add to my shelf", {
                val food = CustomFood(name = name.trim(), serving = serving.trim().ifBlank { "1 serving" }, mg = mg, calories = calories.toIntOrNull(), carbs = carbs.toIntOrNull(), protein = protein.toIntOrNull(), fat = fat.toIntOrNull())
                if (!repository.createFood(food, billing.isPremium)) ui.requirePlus(PlusReason.SHELF)
                else { ui.overlay = null; ui.showToast("${food.name} is on your shelf", "Search finds it anytime — tap to log it.") }
            }, Modifier.padding(top = 16.dp), enabled = name.trim().isNotEmpty() && mg > 0, height = 52.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageShelfSheet(repository: PinchRepository, billing: BillingManager, ui: UiState) {
    var name by remember { mutableStateOf("") }
    var ingredientMenu by remember { mutableStateOf(false) }
    var ingredients by remember { mutableStateOf(emptyList<FoodItem>()) }
    var removal by remember { mutableStateOf<CustomFood?>(null) }
    var message by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = { ui.overlay = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetHeader("Food shelf") { ui.overlay = null }
            if (repository.customFoods.isEmpty()) Text("No saved foods yet.")
            repository.customFoods.forEachIndexed { index, food ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(food.name, modifier = Modifier.weight(1f))
                    androidx.compose.material3.TextButton(enabled = index > 0, onClick = { repository.moveShelfFood(index, -1) }) { Text("Up") }
                    androidx.compose.material3.TextButton(enabled = index < repository.customFoods.lastIndex, onClick = { repository.moveShelfFood(index, 1) }) { Text("Down") }
                    androidx.compose.material3.TextButton(onClick = { removal = food }) { Text("Remove") }
                }
            }
            SectionKicker("BUILD A FAVORITE MEAL")
            androidx.compose.material3.OutlinedTextField(name, { name = it }, label = { Text("Meal name") }, singleLine = true)
            Box {
                androidx.compose.material3.TextButton(onClick = { ingredientMenu = true }) { Text("Add one serving of an ingredient") }
                androidx.compose.material3.DropdownMenu(expanded = ingredientMenu, onDismissRequest = { ingredientMenu = false }) {
                    (com.kabi.sodium.tracker.data.FoodCatalog.items + repository.customFoods.map { it.asFoodItem() }).forEach { food ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(food.name) },
                            onClick = { ingredients = ingredients + food; ingredientMenu = false },
                        )
                    }
                }
            }
            ingredients.forEachIndexed { index, food ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(food.name, modifier = Modifier.weight(1f))
                    androidx.compose.material3.TextButton(onClick = { ingredients = ingredients.filterIndexed { i, _ -> i != index } }) { Text("Remove") }
                }
            }
            Text("${ingredients.sumOf { it.mg }} mg sodium per meal")
            PinchPrimaryButton("Save to favorites", {
                if (repository.saveFavoriteMeal(name, ingredients, billing.isPremium)) {
                    name = ""; ingredients = emptyList(); message = "Meal saved to favorites."
                } else {
                    message = "Your free shelf is full. Pinch Plus includes unlimited saved foods."
                }
            }, enabled = name.isNotBlank() && ingredients.size >= 2)
            if (message.isNotEmpty()) Text(message)
        }
    }
    removal?.let { food ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { removal = null },
            title = { Text("Remove ${food.name}?") },
            text = { Text("Existing logs will keep this food and its sodium amount.") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { repository.removeShelfFood(food); removal = null }) { Text("Remove") } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { removal = null }) { Text("Cancel") } },
        )
    }
}
