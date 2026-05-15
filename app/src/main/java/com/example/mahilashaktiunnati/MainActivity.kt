package com.example.mahilashaktiunnati

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.mahilashaktiunnati.data.LOAN_ACTIVE
import com.example.mahilashaktiunnati.data.LoanWithRepayments
import com.example.mahilashaktiunnati.data.MemberEntity
import com.example.mahilashaktiunnati.data.MemberWithSavings
import com.example.mahilashaktiunnati.data.SAVINGS_PAID
import com.example.mahilashaktiunnati.data.ShgRepository
import com.example.mahilashaktiunnati.data.simpleInterest
import com.example.mahilashaktiunnati.data.totalDue
import com.example.mahilashaktiunnati.data.totalRepaid
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MahilaTheme {
                MahilaApp()
            }
        }
    }
}

class MainViewModel(application: android.app.Application) : AndroidViewModel(application) {
    private val repository: ShgRepository =
        (application as MahilaShaktiApp).repository

    val membersWithSavings = repository.observeMembersWithSavings()
    val members = repository.observeMembers()
    val loans = repository.observeLoans()

    fun totalSavings(items: List<MemberWithSavings>) = repository.paidSavingsTotal(items)

    fun exportSummary(members: List<MemberWithSavings>, loans: List<LoanWithRepayments>): String {
        return repository.exportSummary(members, loans)
    }

    fun addMember(name: String, phone: String, village: String, photoUri: String?, onResult: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.addMember(name, phone, village, photoUri) }
                .onSuccess { onResult("Member added") }
                .onFailure { onResult(it.message ?: "Could not add member") }
        }
    }

    fun addSavings(memberId: Long, weekLabel: String, amount: String, paid: Boolean, onResult: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.addSavings(memberId, weekLabel, amount.toDoubleOrNull() ?: 0.0, paid) }
                .onSuccess { onResult("Savings recorded") }
                .onFailure { onResult(it.message ?: "Could not record savings") }
        }
    }

    fun createLoan(memberId: Long, principal: String, rate: String, purpose: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.createLoan(
                    memberId,
                    principal.toDoubleOrNull() ?: 0.0,
                    rate.toDoubleOrNull() ?: 0.0,
                    purpose
                )
            }
                .onSuccess { onResult("Loan recorded") }
                .onFailure { onResult(it.message ?: "Could not record loan") }
        }
    }

    fun addRepayment(loanId: Long, amount: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.addRepayment(loanId, amount.toDoubleOrNull() ?: 0.0) }
                .onSuccess { onResult("Repayment saved") }
                .onFailure { onResult(it.message ?: "Could not save repayment") }
        }
    }
}

@Composable
fun MahilaTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Color(0xFFB8324B),
        onPrimary = Color.White,
        secondary = Color(0xFF276749),
        tertiary = Color(0xFF2F6690),
        background = Color(0xFFFFF8F2),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF4E6DA)
    )
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
fun MahilaApp(viewModel: MainViewModel = viewModel()) {
    val membersWithSavings by viewModel.membersWithSavings.collectAsState(initial = emptyList())
    val members by viewModel.members.collectAsState(initial = emptyList())
    val loans by viewModel.loans.collectAsState(initial = emptyList())
    var selectedTab by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    val context = LocalContext.current
    val tabs = listOf("Members", "Savings", "Loans", "Export")

    Scaffold(
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                Text(
                    text = "Mahila-Shakti Unnati",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 18.dp, end = 16.dp)
                )
                Text(
                    text = "Digital ledger for self-help groups",
                    color = Color(0xFF5E5147),
                    modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 12.dp)
                )
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (message.isNotBlank()) {
                Surface(color = MaterialTheme.colorScheme.primary) {
                    Text(
                        text = message,
                        color = Color.White,
                        modifier = Modifier.padding(14.dp).fillMaxWidth()
                    )
                }
            }
        }
    ) { padding ->
        val screenModifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(padding)

        when (selectedTab) {
            0 -> MembersScreen(screenModifier, membersWithSavings, loans, viewModel::addMember) { message = it }
            1 -> SavingsScreen(screenModifier, members, membersWithSavings, viewModel::addSavings) { message = it }
            2 -> LoansScreen(screenModifier, members, loans, viewModel::createLoan, viewModel::addRepayment) { message = it }
            3 -> ExportScreen(
                modifier = screenModifier,
                members = membersWithSavings,
                loans = loans,
                totalSavings = viewModel.totalSavings(membersWithSavings),
                exportText = viewModel.exportSummary(membersWithSavings, loans),
                onShare = { text ->
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share SHG summary"))
                }
            )
        }
    }

    LaunchedEffect(message) {
        if (message.isNotBlank()) {
            kotlinx.coroutines.delay(2800)
            message = ""
        }
    }
}

@Composable
fun MembersScreen(
    modifier: Modifier,
    membersWithSavings: List<MemberWithSavings>,
    loans: List<LoanWithRepayments>,
    addMember: (String, String, String, String?, (String) -> Unit) -> Unit,
    showMessage: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        photoUri = it
    }

    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            StatRow(
                firstLabel = "Members",
                firstValue = membersWithSavings.size.toString(),
                secondLabel = "Group capital",
                secondValue = currency(membersWithSavings.sumOf { item ->
                    item.savings.filter { it.status == SAVINGS_PAID }.sumOf { it.amount }
                })
            )
        }
        item {
            EntryCard(title = "Add member") {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(village, { village = it }, label = { Text("Village") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { photoPicker.launch("image/*") }) {
                        Text(if (photoUri == null) "Choose photo" else "Photo selected")
                    }
                    Button(onClick = {
                        addMember(name, phone, village, photoUri?.toString()) { result ->
                            showMessage(result)
                            if (result == "Member added") {
                                name = ""
                                phone = ""
                                village = ""
                                photoUri = null
                            }
                        }
                    }) {
                        Text("Save")
                    }
                }
            }
        }
        items(membersWithSavings, key = { it.member.id }) { item ->
            val activeLoan = loans.any { it.loan.memberId == item.member.id && it.loan.status == LOAN_ACTIVE }
            MemberCard(item, activeLoan)
        }
    }
}

@Composable
fun SavingsScreen(
    modifier: Modifier,
    members: List<MemberEntity>,
    membersWithSavings: List<MemberWithSavings>,
    addSavings: (Long, String, String, Boolean, (String) -> Unit) -> Unit,
    showMessage: (String) -> Unit
) {
    var selectedMemberId by remember(members) { mutableStateOf(members.firstOrNull()?.id ?: 0L) }
    var weekLabel by remember { mutableStateOf("Week 1") }
    var amount by remember { mutableStateOf("100") }
    var paid by remember { mutableStateOf(true) }

    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            EntryCard(title = "Weekly savings entry") {
                MemberChooser(members, selectedMemberId) { selectedMemberId = it }
                OutlinedTextField(weekLabel, { weekLabel = it }, label = { Text("Week") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    amount,
                    { amount = it },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = paid, onClick = { paid = true }, label = { Text("Paid") })
                    FilterChip(selected = !paid, onClick = { paid = false }, label = { Text("Pending") })
                }
                Button(onClick = {
                    addSavings(selectedMemberId, weekLabel, amount, paid) { showMessage(it) }
                }) {
                    Text("Record savings")
                }
            }
        }
        items(membersWithSavings, key = { it.member.id }) { item ->
            SavingsMemberCard(item)
        }
    }
}

@Composable
fun LoansScreen(
    modifier: Modifier,
    members: List<MemberEntity>,
    loans: List<LoanWithRepayments>,
    createLoan: (Long, String, String, String, (String) -> Unit) -> Unit,
    addRepayment: (Long, String, (String) -> Unit) -> Unit,
    showMessage: (String) -> Unit
) {
    var selectedMemberId by remember(members) { mutableStateOf(members.firstOrNull()?.id ?: 0L) }
    var principal by remember { mutableStateOf("5000") }
    var rate by remember { mutableStateOf("12") }
    var purpose by remember { mutableStateOf("") }
    var repaymentLoanId by remember(loans) { mutableStateOf(loans.firstOrNull { it.loan.status == LOAN_ACTIVE }?.loan?.id ?: 0L) }
    var repayment by remember { mutableStateOf("500") }
    val memberNames = members.associate { it.id to it.name }

    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            EntryCard(title = "New loan") {
                MemberChooser(members, selectedMemberId) { selectedMemberId = it }
                OutlinedTextField(principal, { principal = it }, label = { Text("Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(rate, { rate = it }, label = { Text("Annual interest %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(purpose, { purpose = it }, label = { Text("Purpose") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    createLoan(selectedMemberId, principal, rate, purpose) { showMessage(it) }
                }) {
                    Text("Create loan")
                }
            }
        }
        item {
            EntryCard(title = "Repayment") {
                LoanChooser(loans.filter { it.loan.status == LOAN_ACTIVE }, memberNames, repaymentLoanId) {
                    repaymentLoanId = it
                }
                OutlinedTextField(repayment, { repayment = it }, label = { Text("Paid amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    addRepayment(repaymentLoanId, repayment) { showMessage(it) }
                }) {
                    Text("Save repayment")
                }
            }
        }
        items(loans, key = { it.loan.id }) { loan ->
            LoanCard(loan, memberNames[loan.loan.memberId].orEmpty())
        }
    }
}

@Composable
fun ExportScreen(
    modifier: Modifier,
    members: List<MemberWithSavings>,
    loans: List<LoanWithRepayments>,
    totalSavings: Double,
    exportText: String,
    onShare: (String) -> Unit
) {
    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            StatRow(
                firstLabel = "Savings",
                firstValue = currency(totalSavings),
                secondLabel = "Outstanding",
                secondValue = currency(loans.filter { it.loan.status == LOAN_ACTIVE }.sumOf { it.totalDue() - it.totalRepaid() })
            )
        }
        item {
            EntryCard(title = "Clean export text") {
                Text(exportText, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { onShare(exportText) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Share summary")
                }
            }
        }
        item {
            Text(
                text = "Records included: ${members.size} members and ${loans.size} loans",
                color = Color(0xFF665C53)
            )
        }
    }
}

@Composable
fun EntryCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
fun MemberChooser(members: List<MemberEntity>, selectedId: Long, onSelect: (Long) -> Unit) {
    if (members.isEmpty()) {
        Text("Add a member first", color = MaterialTheme.colorScheme.primary)
        return
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(members, key = { it.id }) { member ->
            FilterChip(
                selected = selectedId == member.id,
                onClick = { onSelect(member.id) },
                label = { Text(member.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
        }
    }
}

@Composable
fun LoanChooser(loans: List<LoanWithRepayments>, memberNames: Map<Long, String>, selectedId: Long, onSelect: (Long) -> Unit) {
    if (loans.isEmpty()) {
        Text("No active loans", color = MaterialTheme.colorScheme.primary)
        return
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(loans, key = { it.loan.id }) { loan ->
            FilterChip(
                selected = selectedId == loan.loan.id,
                onClick = { onSelect(loan.loan.id) },
                label = { Text("${memberNames[loan.loan.memberId]} ${currency(loan.loan.principal)}") }
            )
        }
    }
}

@Composable
fun MemberCard(item: MemberWithSavings, hasActiveLoan: Boolean) {
    val paidAmount = item.savings.filter { it.status == SAVINGS_PAID }.sumOf { it.amount }
    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            MemberPhoto(item.member)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.member.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("${item.member.village}  ${item.member.phone}", color = Color(0xFF665C53), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Savings ${currency(paidAmount)}", color = MaterialTheme.colorScheme.secondary)
            }
            Text(if (hasActiveLoan) "Loan active" else "Eligible", color = if (hasActiveLoan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
fun SavingsMemberCard(item: MemberWithSavings) {
    val paid = item.savings.count { it.status == SAVINGS_PAID }
    val pending = item.savings.size - paid
    val paidAmount = item.savings.filter { it.status == SAVINGS_PAID }.sumOf { it.amount }
    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(item.member.name, fontWeight = FontWeight.Bold)
            Text("Paid weeks: $paid   Pending weeks: $pending")
            Text("Total paid savings: ${currency(paidAmount)}", color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
fun LoanCard(loan: LoanWithRepayments, memberName: String) {
    val due = loan.totalDue()
    val repaid = loan.totalRepaid()
    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(memberName.ifBlank { "Member" }, fontWeight = FontWeight.Bold)
                Text(loan.loan.status, color = if (loan.loan.status == LOAN_ACTIVE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
            }
            Text("Purpose: ${loan.loan.purpose}")
            Text("Principal ${currency(loan.loan.principal)}  Interest ${currency(loan.simpleInterest())}")
            Text("Repaid ${currency(repaid)}  Balance ${currency((due - repaid).coerceAtLeast(0.0))}")
        }
    }
}

@Composable
fun MemberPhoto(member: MemberEntity) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (member.photoUri != null) {
            AsyncImage(
                model = member.photoUri,
                contentDescription = "${member.name} photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(member.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun StatRow(firstLabel: String, firstValue: String, secondLabel: String, secondValue: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatBox(firstLabel, firstValue, Modifier.weight(1f))
        StatBox(secondLabel, secondValue, Modifier.weight(1f))
    }
}

@Composable
fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(14.dp)) {
            Text(label, color = Color(0xFF665C53))
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

fun currency(value: Double): String {
    return NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)
}
