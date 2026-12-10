package app.mkontech.dearly.features.settings.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import app.mkontech.dearly.core.billing.InvoiceBranding
import app.mkontech.dearly.core.billing.InvoiceBrandingRepository
import app.mkontech.dearly.core.billing.pdf.PdfInvoiceEngine
import app.mkontech.dearly.core.domain.model.*
import app.mkontech.dearly.core.ui.components.DearlyTopAppBar
import app.mkontech.dearly.core.ui.form.*
import app.mkontech.dearly.core.ui.formatMoney
import app.mkontech.dearly.ui.theme.*
import java.io.File
import javax.inject.Inject

@HiltViewModel
class InvoiceDesignViewModel @Inject constructor(
    private val repository: InvoiceBrandingRepository,
    private val pdfEngine: PdfInvoiceEngine
) : ViewModel() {

    var branding by mutableStateOf(InvoiceBranding())
        private set
    var loaded by mutableStateOf(false)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var saved by mutableStateOf(false)
        private set
    var showErrors by mutableStateOf(false)
        private set

    val emailError get() = if (showErrors) Validators.email(branding.email) else null
    val phoneError get() = if (showErrors) Validators.phone(branding.phone) else null
    val nameError get() = if (showErrors) Validators.required(branding.businessName, "Business name") else null

    init {
        viewModelScope.launch {
            branding = repository.current()
            loaded = true
        }
    }

    fun update(transform: (InvoiceBranding) -> InvoiceBranding) { branding = transform(branding) }

    fun pickLogo(uri: android.net.Uri, onFail: () -> Unit) {
        viewModelScope.launch {
            val path = repository.importLogo(uri)
            if (path != null) branding = branding.copy(logoPath = path) else onFail()
        }
    }

    fun removeLogo() { branding = branding.copy(logoPath = null) }

    fun save() {
        showErrors = true
        if (nameError != null || emailError != null || phoneError != null) return
        isSaving = true
        viewModelScope.launch {
            if (branding.logoPath == null) repository.deleteLogoFiles()
            repository.save(branding)
            isSaving = false
            saved = true
        }
    }

    /** Builds a sample invoice with the current (unsaved) design. */
    fun previewPdf(onReady: (File?) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val sampleClient = Client(id = 0, name = "Sample Client Ltd", email = "accounts@client.co.ke", contactPhone = "+254700000000")
            val tasks = listOf(
                Task(id = 1, title = "Website redesign — home and about pages", description = "Wireframes, visual design and two rounds of changes", fixedPriceAmount = 45000.0, amount = 45000.0, createdAt = now),
                Task(id = 2, title = "Logo refresh", description = "Three concepts and final files", fixedPriceAmount = 15000.0, amount = 15000.0, createdAt = now),
                Task(id = 3, title = "Monthly maintenance", fixedPriceAmount = 8000.0, amount = 8000.0, createdAt = now)
            )
            val invoice = Invoice(id = 42, clientId = 0, amount = 68000.0, status = InvoiceStatus.SENT, issuedDate = now, dueDate = now + branding.dueDays * 86_400_000L)
            onReady(pdfEngine.generateInvoicePdf(invoice, sampleClient, tasks, branding))
        }
    }
}

@Composable
fun InvoiceDesignScreen(
    onNavigateBack: () -> Unit,
    viewModel: InvoiceDesignViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val b = viewModel.branding

    LaunchedEffect(viewModel.saved) { if (viewModel.saved) onNavigateBack() }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.pickLogo(it) { Toast.makeText(context, "Couldn't use that image", Toast.LENGTH_SHORT).show() } }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            DearlyTopAppBar(
                title = "Invoice design",
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    TextButton(onClick = {
                        viewModel.previewPdf { file ->
                            if (file == null) {
                                Toast.makeText(context, "Couldn't build the preview", Toast.LENGTH_SHORT).show()
                            } else {
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf")
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    context.startActivity(Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Open preview"))
                                }
                            }
                        }
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = ElectricCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("Preview PDF", color = ElectricCyan)
                    }
                }
            )
        }
    ) { padding ->
        if (!viewModel.loaded) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = ElectricCyan) }
            return@Scaffold
        }
        FormScaffoldContent(
            padding = padding,
            saveLabel = "Save design",
            onSave = viewModel::save,
            isSaving = viewModel.isSaving,
            errorSummary = if (viewModel.showErrors && (viewModel.nameError ?: viewModel.emailError ?: viewModel.phoneError) != null) "Fix the highlighted fields" else null
        ) {
            InvoicePreviewCard(b)

            FormSection("Logo") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LogoBox(b.logoPath, size = 72.dp) { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (b.logoPath == null) "No logo yet" else "Logo set", color = PureWhite, fontWeight = FontWeight.SemiBold)
                        Text("PNG with a transparent background looks best", color = TechGray, style = MaterialTheme.typography.bodySmall)
                        Row {
                            TextButton(onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                                Text(if (b.logoPath == null) "Choose image" else "Change", color = ElectricCyan)
                            }
                            if (b.logoPath != null) TextButton(onClick = viewModel::removeLogo) { Text("Remove", color = MkonDanger) }
                        }
                    }
                }
            }

            FormSection("Business") {
                DearlyTextField(b.businessName, { v -> viewModel.update { it.copy(businessName = v) } }, "Business name", required = true,
                    leadingIcon = Icons.Default.Storefront, capitalization = KeyboardCapitalization.Words, error = viewModel.nameError)
                DearlyTextField(b.tagline, { v -> viewModel.update { it.copy(tagline = v) } }, "Tagline", leadingIcon = Icons.Default.AutoAwesome,
                    helper = "e.g. Design & Digital Solutions")
                DearlyTextField(b.taxId, { v -> viewModel.update { it.copy(taxId = v) } }, "KRA PIN / tax number", leadingIcon = Icons.Default.Badge,
                    capitalization = KeyboardCapitalization.Characters)
            }

            FormSection("Contact on invoice") {
                DearlyTextField(b.phone, { v -> viewModel.update { it.copy(phone = v) } }, "Phone", leadingIcon = Icons.Default.Phone,
                    keyboardType = KeyboardType.Phone, error = viewModel.phoneError)
                DearlyTextField(b.email, { v -> viewModel.update { it.copy(email = v.trim()) } }, "Email", leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email, capitalization = KeyboardCapitalization.None, error = viewModel.emailError)
                DearlyTextField(b.address, { v -> viewModel.update { it.copy(address = v) } }, "Address", leadingIcon = Icons.Default.Place,
                    singleLine = false, minLines = 2, imeAction = ImeAction.Default)
            }

            FormSection("Payment") {
                DearlyTextField(b.paymentDetails, { v -> viewModel.update { it.copy(paymentDetails = v) } }, "How to pay",
                    leadingIcon = Icons.Default.AccountBalance, singleLine = false, minLines = 3, imeAction = ImeAction.Default,
                    helper = "e.g. M-Pesa Till 123456 or Paybill 247247, Acc 0712…, bank details")
                SelectField(
                    label = "Payment due",
                    selected = b.dueDays,
                    options = InvoiceBranding.DUE_DAY_OPTIONS,
                    optionLabel = { if (it == 0) "On receipt" else "$it days after issue" },
                    onSelect = { v -> viewModel.update { it.copy(dueDays = v) } },
                    icon = Icons.Default.Schedule
                )
                DearlyTextField(b.numberPrefix, { v -> viewModel.update { it.copy(numberPrefix = v.take(8)) } }, "Number prefix",
                    leadingIcon = Icons.Default.Tag, capitalization = KeyboardCapitalization.Characters,
                    helper = "Invoices are numbered like ${b.number(7)}")
            }

            FormSection("Look") {
                Text("Accent colour", color = TechGray, style = MaterialTheme.typography.bodySmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InvoiceBranding.ACCENTS.forEach { argb ->
                        val sel = argb == b.accentColor
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(Color(argb))
                                .border(if (sel) 3.dp else 0.dp, if (sel) PureWhite else Color.Transparent, CircleShape)
                                .clickable { viewModel.update { it.copy(accentColor = argb) } },
                            contentAlignment = Alignment.Center
                        ) { if (sel) Icon(Icons.Default.Check, contentDescription = "Selected", tint = PureWhite) }
                    }
                }
                SwitchRow(
                    title = "Show task details",
                    subtitle = "Print each task's description under its name",
                    checked = b.showTaskDescriptions,
                    onCheckedChange = { v -> viewModel.update { it.copy(showTaskDescriptions = v) } },
                    icon = Icons.Default.Notes
                )
                DearlyTextField(b.footerNote, { v -> viewModel.update { it.copy(footerNote = v) } }, "Footer note", leadingIcon = Icons.Default.Favorite)
            }
        }
    }
}

/** Logo square: shows the image, or a placeholder to tap. */
@Composable
fun LogoBox(path: String?, size: androidx.compose.ui.unit.Dp, onClick: (() -> Unit)? = null) {
    val bitmap = remember(path) { path?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(16.dp)).background(if (bitmap != null) Color.White else SurfaceVariantDark)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) Image(bitmap, contentDescription = "Logo", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
        else Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add logo", tint = TechGray)
    }
}

/** Paper-style miniature of the invoice, updating as the user types. */
@Composable
private fun InvoicePreviewCard(b: InvoiceBranding) {
    val accent = Color(b.accentColor)
    val ink = Color(0xFF1A1A1A)
    val muted = Color(0xFF6B7280)
    Surface(shape = RoundedCornerShape(18.dp), color = Color.White, border = BorderStroke(1.dp, SurfaceVariantDark), modifier = Modifier.fillMaxWidth()) {
        Column {
            Box(Modifier.fillMaxWidth().height(6.dp).background(accent))
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    if (b.logoPath != null) {
                        LogoBox(b.logoPath, 44.dp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(b.displayName, color = ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                        if (b.tagline.isNotBlank()) Text(b.tagline, color = muted, fontSize = 10.sp, maxLines = 1)
                        listOf(b.phone, b.email).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotBlank() }?.let {
                            Text(it, color = muted, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("INVOICE", color = accent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(b.number(42), color = ink, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(accent).padding(horizontal = 8.dp, vertical = 5.dp)) {
                    Text("DESCRIPTION", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("AMOUNT", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                listOf("Website redesign" to 45000.0, "Logo refresh" to 15000.0).forEachIndexed { i, (t, a) ->
                    Row(Modifier.fillMaxWidth().background(if (i == 1) Color(0xFFF7F8FA) else Color.White).padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text(t, color = ink, fontSize = 10.sp, modifier = Modifier.weight(1f))
                        Text(formatMoney(a), color = ink, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.align(Alignment.End).clip(RoundedCornerShape(6.dp)).background(accent).padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text("TOTAL  ${formatMoney(60000.0)}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                if (b.paymentDetails.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("HOW TO PAY", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text(b.paymentDetails, color = ink, fontSize = 9.sp, maxLines = 3)
                }
                if (b.footerNote.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(b.footerNote, color = muted, fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}
