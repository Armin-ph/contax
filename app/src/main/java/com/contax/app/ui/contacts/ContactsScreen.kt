package com.contax.app.ui.contacts

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.MoveUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.contax.app.R
import com.contax.app.data.model.Contact
import com.contax.app.data.model.ContactSource
import com.contax.app.ui.common.ConfirmDialog
import com.contax.app.ui.common.ContactAvatar
import com.contax.app.ui.common.EmptyState
import com.contax.app.ui.common.GlassIconButton
import com.contax.app.ui.common.GradientFab
import com.contax.app.ui.common.PillChip
import com.contax.app.ui.common.RadioRow
import com.contax.app.ui.common.SoftHeader
import com.contax.app.ui.common.SourceBadge
import com.contax.app.ui.common.showToast
import com.contax.app.ui.common.sourceLabel
import com.contax.app.ui.theme.headerGradient
import com.contax.app.ui.theme.isAppDark
import com.contax.app.ui.theme.softTopGradient
import com.contax.app.util.Fa
import com.contax.app.util.PhoneNormalizer
import com.contax.app.util.formatPhone

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    vm: ContactsViewModel = viewModel()
) {
    val ui by vm.ui.collectAsState()
    val context = LocalContext.current

    val toastMsg = vm.toast.collectAsState().value
    if (toastMsg != null) {
        LaunchedEffect(toastMsg) {
            showToast(context, toastMsg)
            vm.consumeToast()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { vm.refresh() }

    LaunchedEffect(Unit) { vm.refresh() }

    // ── صفحهٔ درخواست مجوز ──
    if (!ui.hasPermission && !ui.loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(softTopGradient())
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier.size(96.dp).background(headerGradient(), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.perm_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.perm_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        permLauncher.launch(
                            arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
                        )
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Text(stringResource(R.string.perm_grant), fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    var showSearch by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var moveDialog by remember { mutableStateOf(false) }
    var copyDialog by remember { mutableStateOf(false) }

    val filtered = remember(ui.contacts, ui.query, ui.filter, ui.favoritesOnly) {
        val q = ui.query.trim()
        val qNorm = PhoneNormalizer.normalize(q)
        ui.contacts.filter { c ->
            val srcOk = ui.filter == null || c.source == ui.filter
            val favOk = !ui.favoritesOnly || c.isFavorite
            val qOk = q.isBlank() ||
                c.displayName.contains(q, ignoreCase = true) ||
                c.phones.any { it.number.contains(q) || (qNorm.isNotBlank() && PhoneNormalizer.normalize(it.number).contains(qNorm)) } ||
                c.emails.any { it.email.contains(q, ignoreCase = true) } ||
                (c.organization?.contains(q, ignoreCase = true) == true)
            srcOk && favOk && qOk
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // insetها داخل سربرگ اعمال می‌شوند تا گرادیان نرم پشت نوار وضعیت برود
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(Modifier.fillMaxWidth().background(softTopGradient())) {
                if (ui.selectionMode) {
                    SoftHeader(title = Fa.str(stringResource(R.string.selected_count, ui.selected.size))) {
                        GlassIconButton(
                            onClick = { vm.selectAllVisible(filtered.map { it.id }) },
                            icon = Icons.Rounded.SelectAll,
                            contentDescription = stringResource(R.string.action_select_all)
                        )
                        Spacer(Modifier.width(8.dp))
                        GlassIconButton(
                            onClick = { vm.clearSelection() },
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_cancel)
                        )
                    }
                } else {
                    SoftHeader(
                        title = stringResource(R.string.contacts_title),
                        subtitle = stringResource(R.string.contacts_subtitle)
                    ) {
                        GlassIconButton(
                            onClick = { showSearch = !showSearch },
                            icon = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.search_hint)
                        )
                        Spacer(Modifier.width(8.dp))
                        GlassIconButton(
                            onClick = { vm.refresh() },
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_refresh)
                        )
                    }
                }

                // ── تب‌های شناور منبع (دستگاه / سیم‌کارت / حساب‌ها) ──
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        PillChip(
                            selected = ui.filter == null,
                            onClick = { vm.setFilter(null) },
                            label = stringResource(R.string.filter_all),
                            leadingIcon = Icons.Rounded.FilterList
                        )
                    }
                    // فیلتر علاقه‌مندی‌ها (با فیلتر منبع ترکیب می‌شود)
                    item {
                        PillChip(
                            selected = ui.favoritesOnly,
                            onClick = { vm.setFavoritesOnly(!ui.favoritesOnly) },
                            label = stringResource(R.string.favorite),
                            leadingIcon = Icons.Rounded.Star
                        )
                    }
                    items(ui.sources) { src ->
                        PillChip(
                            selected = ui.filter == src,
                            onClick = { vm.setFilter(if (ui.filter == src) null else src) },
                            label = sourceLabel(src)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        },
        bottomBar = {
            if (ui.selectionMode) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                        }
                        TextButton(onClick = { moveDialog = true }) {
                            Icon(Icons.Rounded.MoveUp, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_move))
                        }
                        TextButton(onClick = { copyDialog = true }) {
                            Text(stringResource(R.string.action_copy))
                        }
                        TextButton(onClick = { vm.backupSelected() }) {
                            Text(stringResource(R.string.action_backup))
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!ui.selectionMode) {
                GradientFab(onClick = onAdd, contentDescription = stringResource(R.string.new_contact))
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (showSearch && !ui.selectionMode) {
                OutlinedTextField(
                    value = ui.query,
                    onValueChange = { vm.setQuery(it) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
            }

            Row(
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    Fa.num(filtered.size) + " " + stringResource(R.string.contacts_count_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (ui.loading) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) { CircularProgressIndicator() }
            } else if (filtered.isEmpty()) {
                if (ui.favoritesOnly) {
                    EmptyState(
                        title = stringResource(R.string.empty_favorites),
                        subtitle = stringResource(R.string.empty_favorites_sub)
                    )
                } else {
                    EmptyState(
                        title = stringResource(R.string.empty_contacts),
                        subtitle = stringResource(R.string.empty_contacts_sub)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        ContactCard(
                            contact = contact,
                            selectionMode = ui.selectionMode,
                            selected = ui.selected.contains(contact.id),
                            onClick = {
                                if (ui.selectionMode) vm.toggleSelect(contact.id) else onOpen(contact.id)
                            },
                            onLongClick = { vm.enterSelection(contact.id) }
                        )
                    }
                    item { Spacer(Modifier.height(84.dp)) }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.confirm_delete_title),
            text = stringResource(R.string.confirm_delete_text, ui.selected.size),
            confirmText = stringResource(R.string.action_delete),
            onConfirm = {
                showDeleteConfirm = false
                vm.deleteSelected()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
    if (moveDialog) {
        TargetPickerDialog(
            title = stringResource(R.string.move_to),
            sources = ui.sources,
            onPick = { src ->
                moveDialog = false
                vm.transferSelected(src, move = true)
            },
            onDismiss = { moveDialog = false }
        )
    }
    if (copyDialog) {
        TargetPickerDialog(
            title = stringResource(R.string.copy_to),
            sources = ui.sources,
            onPick = { src ->
                copyDialog = false
                vm.transferSelected(src, move = false)
            },
            onDismiss = { copyDialog = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactCard(
    contact: Contact,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val dark = isAppDark()
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (dark) 0.dp else 3.dp),
        border = if (dark) BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { onClick() })
                Spacer(Modifier.width(4.dp))
            }
            ContactAvatar(contact.displayName, contact.avatarColor, size = 48.dp, photoBytes = contact.photoBytes)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    contact.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                contact.primaryPhone?.let {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Call,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            formatPhone(it),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SourceBadge(contact.source)
                if (contact.phones.size > 1) {
                    Text(
                        "+" + Fa.num(contact.phones.size - 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (contact.isFavorite) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = stringResource(R.string.favorite),
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun TargetPickerDialog(
    title: String,
    sources: List<ContactSource>,
    onPick: (ContactSource) -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                sources.forEach { src ->
                    RadioRow(
                        selected = false,
                        label = sourceLabel(src),
                        onClick = { onPick(src) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
