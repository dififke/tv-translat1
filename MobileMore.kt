package com.gametranslate.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gametranslate.shared.core.TextUtils
import com.gametranslate.shared.model.APP_VERSION
import com.gametranslate.shared.model.ProviderType
import com.gametranslate.shared.ps5.Ps5Registration
import com.gametranslate.shared.ui.*

private val ltr = TextStyle(textDirection = TextDirection.Ltr)

@Composable
private fun PageTitle(text: String) =
    Text(text, color = GameColors.PurpleLight, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

/**
 * تبويب PlayStation. يعرض الحالة الحقيقية فقط:
 * - الحساب «غير مرتبط» دائماً لأن تبادل رمز التفويض مع Sony غير منفذ.
 * - أجهزة PS5 تُحفظ محلياً (اسم وIP) وحالتها «غير مسجّل»؛ الاقتران والبث غير منفذين.
 */
@Composable
internal fun PlayStationTab(vm: MobileViewModel) {
    val devices by vm.ps5.collectAsState()
    val check by vm.psnCheck.collectAsState()
    var link by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageTitle("PlayStation")

        GameCard(title = "حساب PlayStation Network") {
            StatusChip("غير مرتبط", GameColors.Muted)
            Text("الربط الكامل (فتح صفحة Sony ثم تبادل رمز التفويض) غير منفذ في هذه النسخة، لأن عناوين Sony الخاصة بذلك غير موثّقة ولم يُتحقق منها. لا تُطلب كلمة مرور PSN داخل التطبيق إطلاقاً.", color = GameColors.Muted, fontSize = 13.sp)
            Text("يمكنك الآن فحص شكل رابط إعادة التوجيه فقط:", color = GameColors.Text, fontSize = 14.sp)
            OutlinedTextField(
                link, { link = it; vm.clearPsnCheck() }, label = { Text("ألصق رابط تسجيل الدخول من PlayStation هنا") },
                minLines = 2, textStyle = ltr, modifier = Modifier.fillMaxWidth()
            )
            GameButton("فحص الرابط", { vm.checkPsnLink(link); link = "" }, Modifier.fillMaxWidth(), enabled = link.isNotBlank())
            check?.let {
                Text(
                    (if (it.formatValid) "ℹ " else "⚠ ") + it.message,
                    color = if (it.formatValid) GameColors.Warning else GameColors.Error, fontSize = 13.sp
                )
            }
        }

        GameCard(title = "أجهزة PS5") {
            if (devices.isEmpty()) Text("لا توجد أجهزة مضافة.", color = GameColors.Muted, fontSize = 14.sp)
            devices.forEach { d ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${d.name} — ${d.host}", color = GameColors.Text, fontWeight = FontWeight.Bold)
                    StatusChip(
                        if (d.registration == Ps5Registration.REGISTERED) "مسجّل" else "غير مسجّل",
                        if (d.registration == Ps5Registration.REGISTERED) GameColors.Success else GameColors.Warning
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GameButton("اتصال (غير متاح)", {}, Modifier.weight(1f), primary = false, enabled = false)
                        GameButton("حذف", { vm.removePs5(d.id) }, Modifier.weight(1f), primary = false)
                    }
                }
            }
            Text("الاتصال والاقتران غير متاحين لأن محرك Remote Play غير مدمج بعد.", color = GameColors.Muted, fontSize = 12.sp)
        }

        GameCard(title = "إضافة جهاز يدوياً") {
            OutlinedTextField(name, { name = it }, label = { Text("اسم الجهاز (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                host, { host = it; error = null }, label = { Text("عنوان IP لجهاز PS5") }, singleLine = true, textStyle = ltr,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.fillMaxWidth()
            )
            error?.let { Text("⚠ $it", color = GameColors.Error, fontSize = 13.sp) }
            GameButton("إضافة", {
                error = vm.addPs5(name, host)
                if (error == null) { name = ""; host = "" }
            }, Modifier.fillMaxWidth(), enabled = host.isNotBlank())
            Text("تجد العنوان في PS5: الإعدادات ← الشبكة ← عرض حالة الاتصال.", color = GameColors.Muted, fontSize = 12.sp)
        }

        GameCard(title = "كيف تُلتقط اللعبة حالياً؟") {
            Text("عبر PS Remote Play على كمبيوتر Windows مع السكربت scripts/pc_bridge.py الذي يرسل لقطات الشاشة إلى التلفاز للترجمة. التفاصيل في documentation/PS5_AR.md.", color = GameColors.Text, fontSize = 13.sp)
        }
    }
}

/** تبويب «المزيد»: قائمة الصفحات الفرعية. page = -1 يعرض القائمة. */
@Composable
internal fun MoreTab(vm: MobileViewModel, page: Int, open: (Int) -> Unit) {
    when (page) {
        0 -> ConnectionTab(vm)
        1 -> AiTab(vm)
        2 -> DictionaryTab(vm)
        3 -> AboutTab()
        else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PageTitle("المزيد")
            GameButton("📡  الاتصال بالتلفاز", { open(0) }, Modifier.fillMaxWidth(), primary = false)
            GameButton("🤖  الذكاء الاصطناعي ومفاتيح API", { open(1) }, Modifier.fillMaxWidth(), primary = false)
            GameButton("📖  قاموس المصطلحات", { open(2) }, Modifier.fillMaxWidth(), primary = false)
            GameButton("ℹ️  عن التطبيق", { open(3) }, Modifier.fillMaxWidth(), primary = false)
        }
    }
}

@Composable
private fun AiTab(vm: MobileViewModel) {
    val settings by vm.settings.collectAsState()
    val status by vm.status.collectAsState()
    var gKey by remember { mutableStateOf("") }
    var oKey by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageTitle("الذكاء الاصطناعي")
        val s = settings
        if (s == null) {
            GameCard { Text("اتصل بالتلفاز أولاً (المزيد ← الاتصال).", color = GameColors.Muted) }
            return@Column
        }
        ChoiceRow(
            S.provider,
            listOf("تجريبي (بدون مفتاح)" to ProviderType.DEMO, "Google Gemini" to ProviderType.GEMINI, "OpenAI-compatible" to ProviderType.OPENAI),
            s.provider
        ) { p -> vm.updateSettings { it.copy(provider = p) } }
        GameCard(title = "مفاتيح API (تُخزَّن مشفّرة على التلفاز)") {
            val has = status?.hasApiKey == true
            Text(
                if (has) "✔ يوجد مفتاح محفوظ للمحرك المختار" else "لا يوجد مفتاح للمحرك المختار — يعمل الوضع التجريبي",
                color = if (has) GameColors.Success else GameColors.Warning, fontSize = 14.sp
            )
            OutlinedTextField(
                gKey, { gKey = it }, label = { Text("Gemini API Key") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                textStyle = ltr, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                oKey, { oKey = it }, label = { Text("OpenAI-compatible API Key") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                textStyle = ltr, modifier = Modifier.fillMaxWidth()
            )
            GameButton("إرسال المفتاح إلى التلفاز", { vm.sendKeys(gKey, oKey); gKey = ""; oKey = "" }, Modifier.fillMaxWidth(), enabled = gKey.isNotBlank() || oKey.isNotBlank())
            Text("المفتاح لا يُحفظ على الهاتف. يُرسل عبر شبكتك المحلية بـ HTTP غير مشفّر، فاستخدم شبكة منزلية موثوقة.", color = GameColors.Muted, fontSize = 12.sp)
        }
        GameCard(title = "ملاحظة") {
            Text("عند انقطاع الشبكة أو تجاوز حد الطلبات يعيد التطبيق المحاولة تلقائياً حتى 3 مرات بتأخير متزايد.", color = GameColors.Muted, fontSize = 13.sp)
            Text("أسماء النماذج وعنوان OpenAI تُعدَّل من تبويب «الترجمة».", color = GameColors.Muted, fontSize = 13.sp)
        }
    }
}

/** محرر القاموس: يقرأ ويكتب نفس حقل المعجم الموجود في الإعدادات (Term=الترجمة). قاموس عام لكل الألعاب. */
@Composable
private fun DictionaryTab(vm: MobileViewModel) {
    val settings by vm.settings.collectAsState()
    var term by remember { mutableStateOf("") }
    var translation by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageTitle("قاموس المصطلحات")
        val s = settings
        if (s == null) {
            GameCard { Text("اتصل بالتلفاز أولاً (المزيد ← الاتصال).", color = GameColors.Muted) }
            return@Column
        }
        val entries = TextUtils.parseGlossary(s.glossary).toList()
        GameCard(title = "إضافة مصطلح أو اسم شخصية") {
            OutlinedTextField(term, { term = it.replace("=", "") }, label = { Text("الكلمة الأصلية (مثل Kratos)") }, singleLine = true, textStyle = ltr, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(translation, { translation = it }, label = { Text("الترجمة المطلوبة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            GameButton("إضافة", {
                val k = term.trim()
                val v = translation.trim()
                vm.updateSettings { cur -> cur.copy(glossary = TextUtils.formatGlossary(TextUtils.parseGlossary(cur.glossary) + (k to v))) }
                term = ""; translation = ""
            }, Modifier.fillMaxWidth(), enabled = term.isNotBlank() && translation.isNotBlank())
            Text("القاموس عام لكل الألعاب. قاموس مستقل لكل لعبة غير منفذ بعد.", color = GameColors.Muted, fontSize = 12.sp)
        }
        GameCard(title = "المصطلحات الحالية (${entries.size})") {
            if (entries.isEmpty()) Text("لا توجد مصطلحات.", color = GameColors.Muted, fontSize = 14.sp)
            entries.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$k  ←  $v", color = GameColors.Text, modifier = Modifier.weight(1f))
                    GameButton("حذف", {
                        vm.updateSettings { cur -> cur.copy(glossary = TextUtils.formatGlossary(TextUtils.parseGlossary(cur.glossary) - k)) }
                    }, primary = false)
                }
            }
        }
    }
}

@Composable
private fun AboutTab() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageTitle("عن التطبيق")
        GameCard(title = S.app) {
            Text("الإصدار $APP_VERSION", color = GameColors.Text)
            Text(S.tagline, color = GameColors.Muted, fontSize = 14.sp)
        }
        GameCard(title = "ما يعمل في الكود") {
            Text("• التحكم بالترجمة على التلفاز، الإعدادات، السجل، المصطلحات، مفاتيح Gemini/OpenAI، إرسال نص أو صورة.", color = GameColors.Text, fontSize = 13.sp)
            Text("• إعادة المحاولة عند فشل الشبكة، وحظر مؤقت لتخمين رمز الاقتران.", color = GameColors.Text, fontSize = 13.sp)
        }
        GameCard(title = "غير منفذ بعد") {
            Text("• ربط حساب PSN الفعلي، واقتران PS5، وبث Remote Play داخل التطبيق.", color = GameColors.Warning, fontSize = 13.sp)
            Text("• OCR لغير الحروف اللاتينية، ومناطق OCR مخصصة، وقاموس لكل لعبة.", color = GameColors.Warning, fontSize = 13.sp)
        }
    }
}
