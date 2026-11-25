package com.example.hotelapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hotelapp.R
import com.example.hotelapp.data.local.entity.HotelServiceEntity
import com.example.hotelapp.domain.model.MoneyFormat

private val serviceScreenPadding = 18.dp
private val serviceSpacing = 10.dp

@Composable
fun ServicesScreen(viewModel: HotelViewModel) {
    val services by viewModel.services.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(EMPTY_SERVICE_QUERY) }
    var editingService by remember { mutableStateOf<HotelServiceEntity?>(null) }
    var formVisible by rememberSaveable { mutableStateOf(false) }
    val visibleServices = services.filter { it.name.contains(query, ignoreCase = true) }

    Column(
        Modifier.fillMaxSize().padding(serviceScreenPadding),
        verticalArrangement = Arrangement.spacedBy(serviceSpacing),
    ) {
        Text(stringResource(R.string.services_title), style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.services_search)) },
            singleLine = true,
        )
        message?.let { Text(stringResource(hotelUiMessageResource(it))) }
        if (visibleServices.isEmpty()) {
            Text(stringResource(R.string.services_empty), modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = serviceScreenPadding),
                verticalArrangement = Arrangement.spacedBy(serviceSpacing),
            ) {
                items(visibleServices, key = HotelServiceEntity::id) { service ->
                    ServiceCard(
                        service = service,
                        onEdit = { editingService = service; formVisible = true },
                        onToggleActive = {
                            viewModel.saveService(service.copy(isActive = !service.isActive))
                        },
                    )
                }
            }
        }
        Button(
            onClick = { editingService = null; formVisible = true },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.service_add)) }
    }

    if (formVisible) {
        ServiceFormDialog(
            service = editingService,
            onDismiss = { formVisible = false },
            onSave = { service -> viewModel.saveService(service); formVisible = false },
        )
    }
}

@Composable
private fun ServiceCard(
    service: HotelServiceEntity,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(service.name, style = MaterialTheme.typography.titleMedium)
            Text(service.description.ifBlank { stringResource(R.string.service_no_description) })
            Text(stringResource(R.string.service_price, MoneyFormat.formatCents(service.priceCents)))
            Text(stringResource(if (service.isActive) R.string.service_active else R.string.service_inactive))
            Row(horizontalArrangement = Arrangement.spacedBy(serviceSpacing)) {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.common_edit)) }
                TextButton(onClick = onToggleActive) {
                    Text(stringResource(if (service.isActive) R.string.service_disable else R.string.service_enable))
                }
            }
        }
    }
}

@Composable
private fun ServiceFormDialog(
    service: HotelServiceEntity?,
    onDismiss: () -> Unit,
    onSave: (HotelServiceEntity) -> Unit,
) {
    var name by rememberSaveable(service?.id) { mutableStateOf(service?.name.orEmpty()) }
    var description by rememberSaveable(service?.id) { mutableStateOf(service?.description.orEmpty()) }
    var priceText by rememberSaveable(service?.id) {
        mutableStateOf(service?.priceCents?.let { MoneyFormat.toRublesInput(it) } ?: EMPTY_SERVICE_PRICE)
    }
    val priceCents = MoneyFormat.parseRublesToCents(priceText)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (service == null) R.string.service_add_title else R.string.service_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(serviceSpacing)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.service_name)) }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text(stringResource(R.string.service_description)) })
                OutlinedTextField(priceText, { priceText = it }, label = { Text(stringResource(R.string.service_price_label)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && priceCents != null && priceCents >= 0,
                onClick = {
                    onSave(HotelServiceEntity(
                        id = service?.id ?: NEW_SERVICE_ID,
                        name = name.trim(), description = description.trim(),
                        priceCents = priceCents ?: 0,
                        isActive = service?.isActive ?: true,
                    ))
                },
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

private const val EMPTY_SERVICE_QUERY = ""
private const val EMPTY_SERVICE_PRICE = "0.00"
private const val NEW_SERVICE_ID = 0L
