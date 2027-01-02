package com.example.safety

import android.text.InputType
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.AgentAction
import com.example.data.AgentActionType
import com.example.data.ScreenElement

data class RiskAssessment(
  val requiresPermission: Boolean,
  val categoryLabelBn: String,
  val reasonBn: String,
)

data class SensitiveCheckResult(
  val isSensitive: Boolean,
  val reasonBn: String? = null,
)

/**
 * Deterministic safety firewall enforced BEFORE calling Gemini and BEFORE executing any action.
 * Never relies solely on the LLM to enforce safety rules.
 */
object SafetyGuard {

  val blockedCategoryLabelsBn: List<String> = listOf(
    "ব্যাংকিং অ্যাপ",
    "পেমেন্ট ও মোবাইল ওয়ালেট (bKash, Nagad, Rocket ইত্যাদি)",
    "ক্রিপ্টো ও ফিন্যান্স ওয়ালেট",
    "অথেনটিকেটর ও পাসওয়ার্ড ম্যানেজার",
    "ফোনের সেটিংস (Settings)",
    "অ্যাপ ইনস্টলার ও পারমিশন কন্ট্রোলার",
  )

  private val blockedExactPackages = setOf(
    "com.android.settings",
    "com.google.android.packageinstaller",
    "com.android.packageinstaller",
    "com.samsung.android.packageinstaller",
    "com.miui.packageinstaller",
    "com.coloros.safecenter",
    "com.miui.securitycenter",
    "com.google.android.permissioncontroller",
    "com.android.permissioncontroller",
    "com.google.android.apps.authenticator2",
    "com.azure.authenticator",
    "com.authy.authy",
    "com.duosecurity.duomobile",
    "com.bKash.customerapp",
    "com.konasl.nagad",
    "com.dbbl.nexus.pay",
    "com.dutchbanglabank.rocket",
    "com.sslwireless.upay",
    "com.ibbl.cellfin",
    "com.pathao.user.pay",
    "com.google.android.apps.walletnfcrel",
    "com.google.android.apps.nbu.paisa.user",
    "com.paypal.android.p2pmobile",
    "net.one97.paytm",
    "com.phonepe.app",
    "com.x8bit.bitwarden",
    "com.onepassword.android",
    "com.lastpass.lpandroid",
    "com.dashlane",
  )

  private val blockedPackageKeywords = listOf(
    "bkash", "nagad", "rocket", "upay", "cellfin", "nexuspay", "surecash", "okwallet",
    "dbbl", "ibbl", "bracbank", "citybank", "ebl", "islamicbank", "sonalibank", "dutchbangla",
    "bank", "banking", "wallet", "payment", "payments", "paytm", "phonepe", "gpay",
    "paypal", "stripe", "wise", "revolut", "binance", "coinbase", "metamask", "trustwallet",
    "crypto", "upi", "paisa", "remit", "mfs", "checkout", "cardpay",
    "authenticator", "totp", "authy", "bitwarden", "1password", "onepassword",
    "keepass", "lastpass", "dashlane", "passwordmanager", "keychain", "passkey",
    "packageinstaller", "permissioncontroller", "securitycenter",
    "com.android.settings", ".settings", "settings.app",
  )

  private val blockedAppNameKeywords = listOf(
    "bkash", "বিকাশ", "nagad", "নগদ", "rocket", "রকেট", "upay", "উপায়",
    "cellfin", "সেলফিন", "nexuspay", "surecash", "ok wallet",
    "bank", "ব্যাংক", "wallet", "ওয়ালেট", "payment", "পেমেন্ট",
    "authenticator", "অথেনটিকেটর", "password", "পাসওয়ার্ড",
    "settings", "সেটিংস", "package installer", "অ্যাপ ইনস্টলার",
  )

  private val sensitiveFieldKeywords = listOf(
    "otp", "one-time", "one time", "verification code", "verify code", "2fa", "mfa",
    "pin", "mpin", "tpin", "passcode", "password", "passwd", "cvv", "cvc",
    "card number", "account number", "routing", "secret key", "seed phrase", "recovery phrase",
    "পাসওয়ার্ড", "পিন", "ওটিপি", "ভেরিফিকেশন", "গোপন কোড", "কার্ড নম্বর", "সিভিভি",
  )

  private val sensitiveScreenKeywords = listOf(
    "enter otp", "your otp", "otp দিন", "otp code", "one-time password", "one time password",
    "enter pin", "enter password", "enter your pin", "enter passcode",
    "verification code", "2fa code", "authenticator code", "card number", "cvv",
    "bkash pin", "nagad pin", "rocket pin", "wallet pin", "confirm payment",
    "বিকাশ পিন", "নগদ পিন", "রকেট পিন", "পাসওয়ার্ড দিন", "পিন দিন", "ওটিপি দিন",
    "ভেরিফিকেশন কোড", "গোপন কোড", "কার্ড নম্বর", "পেমেন্ট নিশ্চিত", "একবার ব্যবহারযোগ্য",
  )

  private val riskyActionRules: List<Pair<String, List<String>>> = listOf(
    "মেসেজ/ডেটা পাঠানো (Send)" to listOf(
      "send", "reply", "forward", "dispatch", "পাঠান", "পাঠাও", "সেন্ড", "প্রেরণ",
    ),
    "ফোন কল করা (Call)" to listOf(
      "call", "dial", "phone call", "audio call", "video call", "কল", "ডায়াল", "ফোন করুন",
    ),
    "মুছে ফেলা (Delete)" to listOf(
      "delete", "remove", "trash", "erase", "clear all", "discard", "uninstall",
      "মুছুন", "মুছে ফেল", "ডিলিট", "বাদ দিন", "রিমুভ", "আনইনস্টল",
    ),
    "পোস্ট বা শেয়ার করা (Post)" to listOf(
      "post", "publish", "tweet", "upload", "share", "comment", "broadcast",
      "পোস্ট", "প্রকাশ", "শেয়ার", "আপলোড", "কমেন্ট",
    ),
    "কেনাকাটা বা পেমেন্ট (Buy)" to listOf(
      "buy", "purchase", "order", "checkout", "pay", "place order", "subscribe",
      "transfer", "donate", "confirm order", "কিনুন", "কেনো", "অর্ডার", "পেমেন্ট",
      "চেকআউট", "টাকা পাঠান", "সাবস্ক্রাইব", "ট্রান্সফার", "কনফার্ম",
    ),
  )

  fun isBlockedPackage(packageName: String?, appLabel: String? = null): Boolean {
    val pkg = packageName?.trim()?.lowercase().orEmpty()
    if (pkg.isEmpty()) return false
    if (pkg in blockedExactPackages) return true
    if (blockedPackageKeywords.any { pkg.contains(it) }) return true
    val label = appLabel?.trim()?.lowercase().orEmpty()
    if (label.isNotEmpty() && blockedAppNameKeywords.any { label.contains(it) }) {
      // Avoid blocking benign apps whose label happens to include generic word "setting" inside something else
      if (label == "settings" || label == "সেটিংস" || blockedAppNameKeywords.any { kw -> kw != "settings" && kw != "সেটিংস" && label.contains(kw) }) {
        return true
      }
    }
    return false
  }

  fun isPasswordOrOtpNode(node: AccessibilityNodeInfo): Boolean {
    if (node.isPassword) return true
    val inputType = node.inputType
    val variation = inputType and InputType.TYPE_MASK_VARIATION
    val clazz = inputType and InputType.TYPE_MASK_CLASS
    val isPasswordVariation =
      (clazz == InputType.TYPE_CLASS_TEXT && (
        variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
          variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
          variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        )) ||
        (clazz == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
    if (isPasswordVariation) return true

    val hint = node.hintText?.toString().orEmpty()
    val desc = node.contentDescription?.toString().orEmpty()
    val viewId = node.viewIdResourceName.orEmpty()
    val combined = "$hint $desc $viewId".lowercase()
    return sensitiveFieldKeywords.any { combined.contains(it) }
  }

  fun isSensitiveScreen(
    packageName: String,
    appLabel: String,
    elements: List<ScreenElement>,
  ): SensitiveCheckResult {
    if (isBlockedPackage(packageName, appLabel)) {
      return SensitiveCheckResult(
        isSensitive = true,
        reasonBn = "এটি সুরক্ষিত বা নিষিদ্ধ অ্যাপ ($appLabel)। এখানে আমি চোখ বন্ধ করে রাখি!",
      )
    }

    val hasProtectedField = elements.any { it.isPassword || it.isSensitiveField }
    if (hasProtectedField) {
      return SensitiveCheckResult(
        isSensitive = true,
        reasonBn = "স্ক্রিনে পাসওয়ার্ড, পিন বা OTP-এর ঘর দেখা যাচ্ছে! আমি পজ করলাম — তুই নিজেই বসা ভাই!",
      )
    }

    val allText = elements.joinToString(" ") {
      "${it.text} ${it.contentDescription}"
    }.lowercase()
    val hitKeyword = sensitiveScreenKeywords.firstOrNull { allText.contains(it) }
      ?: if (Regex("""\botp\b""", RegexOption.IGNORE_CASE).containsMatchIn(allText)) "otp" else null
    if (hitKeyword != null) {
      return SensitiveCheckResult(
        isSensitive = true,
        reasonBn = "এখানে গোপনীয় বা OTP/পেমেন্ট সংক্রান্ত স্ক্রিন আছে। নিরাপত্তার জন্য পজ করলাম — তুই নিজে সামলা!",
      )
    }

    return SensitiveCheckResult(isSensitive = false)
  }

  fun evaluateActionRisk(
    action: AgentAction,
    targetElement: ScreenElement?,
  ): RiskAssessment {
    if (action.type == AgentActionType.DONE || action.type == AgentActionType.BACK ||
      action.type == AgentActionType.SCROLL || action.type == AgentActionType.PAUSE_FOR_USER
    ) {
      return RiskAssessment(false, "", "")
    }

    if (action.type == AgentActionType.OPEN_APP) {
      val pkgBlocked = isBlockedPackage(action.packageName, action.appName)
      return if (pkgBlocked) {
        RiskAssessment(
          requiresPermission = true,
          categoryLabelBn = "নিষিদ্ধ অ্যাপ",
          reasonBn = "নিরাপত্তার নিয়মে ব্যাংকিং, পেমেন্ট, ওয়ালেট, অথেনটিকেটর, সেটিংস বা ইনস্টলার অ্যাপ খোলা যাবে না!",
        )
      } else {
        RiskAssessment(false, "", "")
      }
    }

    if (action.type == AgentActionType.TYPE) {
      if (targetElement != null && (targetElement.isPassword || targetElement.isSensitiveField)) {
        return RiskAssessment(
          requiresPermission = true,
          categoryLabelBn = "সুরক্ষিত ঘর",
          reasonBn = "পাসওয়ার্ড, পিন বা OTP ঘরে আমি কখনো কিছু লিখি না!",
        )
      }
      return RiskAssessment(false, "", "")
    }

    // TAP checks:
    val combinedTarget = buildString {
      append(action.targetLabel)
      append(' ')
      if (targetElement != null) {
        append(targetElement.text)
        append(' ')
        append(targetElement.contentDescription)
        append(' ')
        append(targetElement.viewId.substringAfterLast('/'))
      }
    }.lowercase()

    // 1. Check send/call/delete/post/buy rules
    for ((categoryBn, keywords) in riskyActionRules) {
      val matched = keywords.firstOrNull { kw -> matchesWordOrBengali(combinedTarget, kw) }
      if (matched != null) {
        val labelDisplay = action.targetLabel.ifBlank { targetElement?.displayLabel.orEmpty() }
          .ifBlank { matched }
        return RiskAssessment(
          requiresPermission = true,
          categoryLabelBn = categoryBn,
          reasonBn = "\"$labelDisplay\" বাটনে ট্যাপ করলে $categoryBn হতে পারে। আগে তোর অনুমতি লাগবে!",
        )
      }
    }

    // 2. Check model-flagged confirmation
    if (action.requiresConfirmation) {
      val reason = action.riskReasonBn.ifBlank {
        "এই কাজটা একটু স্পর্শকাতর মনে হচ্ছে — এগিয়ে যাবো?"
      }
      return RiskAssessment(
        requiresPermission = true,
        categoryLabelBn = "অনুমতি প্রয়োজন",
        reasonBn = reason,
      )
    }

    // 3. Check unlabeled button rule
    val noReadableLabel = action.targetLabel.isBlank() && (targetElement == null || targetElement.isUnlabeled)
    val nodeIsUnlabeled = targetElement != null && targetElement.isUnlabeled && action.targetLabel.isBlank()
    val isUnlabeled = action.isUnlabeled || noReadableLabel || nodeIsUnlabeled
    if (isUnlabeled) {
      return RiskAssessment(
        requiresPermission = true,
        categoryLabelBn = "লেবেলবিহীন বাটন",
        reasonBn = "এই বাটনে কোনো লেখা বা লেবেল নেই! ভুল কিছু চাপা পড়ে যেতে পারে — ট্যাপ করব?",
      )
    }

    return RiskAssessment(false, "", "")
  }

  private fun matchesWordOrBengali(haystack: String, keyword: String): Boolean {
    if (keyword.any { it.code > 0x0900 }) {
      // Bengali substring check works reliably with vowel signs
      return haystack.contains(keyword)
    }
    val regex = Regex("""\b${Regex.escape(keyword)}\b""", RegexOption.IGNORE_CASE)
    return regex.containsMatchIn(haystack)
  }

  /**
   * Sanitizes untrusted screen text before putting it into the Gemini prompt so it cannot break
   * out of the UNTRUSTED_SCREEN_DATA boundary or flood the token window.
   */
  fun sanitizeUntrustedText(raw: String, maxLength: Int = 120): String {
    if (raw.isEmpty()) return ""
    val cleaned = raw
      .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
      .replace("UNTRUSTED_SCREEN_DATA", "[filtered]")
      .replace("USER_TASK", "[filtered]")
      .replace("SYSTEM_INSTRUCTION", "[filtered]")
      .replace(Regex("</?[a-zA-Z_]+>"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()
    return if (cleaned.length > maxLength) cleaned.take(maxLength) + "…" else cleaned
  }
}
