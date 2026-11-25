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
import com.example.hotelapp.data.local.entity.EmployeeEntity

private val employeePadding = 18.dp
private val employeeSpacing = 10.dp

@Composable
fun EmployeesScreen(viewModel: HotelViewModel) {
    val employees by viewModel.employees.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf(EMPTY_EMPLOYEE_QUERY) }
    var editingEmployee by remember { mutableStateOf<EmployeeEntity?>(null) }
    var formVisible by rememberSaveable { mutableStateOf(false) }
    val visibleEmployees = employees.filter {
        it.fullName.contains(query, ignoreCase = true) || it.jobTitle.contains(query, ignoreCase = true)
    }

    Column(
        Modifier.fillMaxSize().padding(employeePadding),
        verticalArrangement = Arrangement.spacedBy(employeeSpacing),
    ) {
        Text(stringResource(R.string.employees_title), style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.employees_search)) },
            singleLine = true,
        )
        message?.let { Text(stringResource(hotelUiMessageResource(it))) }
        if (visibleEmployees.isEmpty()) {
            Text(stringResource(R.string.employees_empty), modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = employeePadding),
                verticalArrangement = Arrangement.spacedBy(employeeSpacing),
            ) {
                items(visibleEmployees, key = EmployeeEntity::id) { employee ->
                    EmployeeCard(
                        employee = employee,
                        onEdit = { editingEmployee = employee; formVisible = true },
                        onToggle = { viewModel.saveEmployee(employee.copy(isActive = !employee.isActive)) },
                    )
                }
            }
        }
        Button(
            onClick = { editingEmployee = null; formVisible = true },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.employee_add)) }
    }

    if (formVisible) {
        EmployeeFormDialog(
            employee = editingEmployee,
            onDismiss = { formVisible = false },
            onSave = { employee -> viewModel.saveEmployee(employee); formVisible = false },
        )
    }
}

@Composable
private fun EmployeeCard(employee: EmployeeEntity, onEdit: () -> Unit, onToggle: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(employee.fullName, style = MaterialTheme.typography.titleMedium)
            Text(employee.jobTitle)
            Text(stringResource(if (employee.isActive) R.string.employee_active else R.string.employee_inactive))
            Row(horizontalArrangement = Arrangement.spacedBy(employeeSpacing)) {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.common_edit)) }
                TextButton(onClick = onToggle) {
                    Text(stringResource(if (employee.isActive) R.string.employee_disable else R.string.employee_enable))
                }
            }
        }
    }
}

@Composable
private fun EmployeeFormDialog(
    employee: EmployeeEntity?,
    onDismiss: () -> Unit,
    onSave: (EmployeeEntity) -> Unit,
) {
    var fullName by rememberSaveable(employee?.id) { mutableStateOf(employee?.fullName.orEmpty()) }
    var jobTitle by rememberSaveable(employee?.id) { mutableStateOf(employee?.jobTitle.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (employee == null) R.string.employee_add_title else R.string.employee_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(employeeSpacing)) {
                OutlinedTextField(fullName, { fullName = it }, label = { Text(stringResource(R.string.employee_name)) }, singleLine = true)
                OutlinedTextField(jobTitle, { jobTitle = it }, label = { Text(stringResource(R.string.employee_job_title)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                enabled = fullName.isNotBlank() && jobTitle.isNotBlank(),
                onClick = {
                    onSave(EmployeeEntity(
                        id = employee?.id ?: NEW_EMPLOYEE_ID,
                        fullName = fullName.trim(),
                        jobTitle = jobTitle.trim(),
                        isActive = employee?.isActive ?: true,
                    ))
                },
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

private const val EMPTY_EMPLOYEE_QUERY = ""
private const val NEW_EMPLOYEE_ID = 0L
