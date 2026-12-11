package com.example.model

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T {
  if (raw.isNullOrBlank()) return default
  return enumValues<T>().firstOrNull { it.name == raw } ?: default
}

enum class UserRole(val arLabel: String, val enLabel: String) {
  GENERAL_MANAGER("المدير العام", "General Manager"),
  FINANCIAL_ADMIN("المسؤول المالي", "Financial Admin"),
  ACADEMY_ADMIN("إداري الأكاديمية", "Academy Admin"),
  COACH("مدرب", "Coach"),
  ATHLETE("رياضي / عضو", "Athlete / Member"),
  PARENT("ولي الأمر", "Parent / Guardian");

  val isStaff: Boolean
    get() = this == GENERAL_MANAGER || this == FINANCIAL_ADMIN || this == ACADEMY_ADMIN || this == COACH

  val isAdminLevel: Boolean
    get() = this == GENERAL_MANAGER || this == ACADEMY_ADMIN

  val isFinancialLevel: Boolean
    get() = this == GENERAL_MANAGER || this == FINANCIAL_ADMIN
}

enum class AccountStatus(val arLabel: String, val enLabel: String) {
  ACTIVE("نشط", "Active"),
  SUSPENDED("موقوف", "Suspended"),
  PENDING("قيد المراجعة", "Pending"),
}

enum class MembershipStatus(val arLabel: String, val enLabel: String) {
  PENDING("قيد المراجعة", "Pending"),
  ACTIVE("نشطة", "Active"),
  EXPIRED("منتهية", "Expired"),
  SUSPENDED("معلقة", "Suspended"),
  INACTIVE("غير نشطة", "Inactive"),
}

enum class NfcCardStatus(val arLabel: String, val enLabel: String) {
  UNISSUED("غير مصدرة", "Unissued"),
  ACTIVE("مفعلة", "Active"),
  SUSPENDED("معلقة", "Suspended"),
  REVOKED("ملغاة", "Revoked"),
}

enum class CredentialStatus(val arLabel: String, val enLabel: String) {
  ACTIVE("مفعلة", "Active"),
  SUSPENDED("معلقة", "Suspended"),
  REVOKED("ملغاة", "Revoked"),
  LOST("مفقودة", "Lost"),
}

enum class FacialStatus(val arLabel: String, val enLabel: String) {
  CONSENT_PENDING("بانتظار الموافقة", "Consent Pending"),
  ENROLLED("مسجل", "Enrolled"),
  REVOKED("ملغى", "Revoked"),
  DELETED("محذوف", "Deleted"),
}

enum class AccessMethod(val arLabel: String, val enLabel: String) {
  NFC_CARD("بطاقة NFC ذكية", "NFC Smart Card"),
  MOBILE_QR("رمز QR ديناميكي", "Dynamic Mobile QR"),
  MOBILE_NFC("تقنية NFC الهاتف", "Mobile NFC"),
  FACIAL_TERMINAL("بوابة التعرف على الوجه", "Facial Terminal"),
  ADMIN_OVERRIDE("تجاوز إداري يدوي", "Admin Manual Override"),
}

enum class AccessDecision(val arLabel: String, val enLabel: String) {
  GRANTED("مسموح بالدخول", "Granted"),
  DENIED("مرفوض", "Denied"),
}

enum class PaymentCategory(val arLabel: String, val enLabel: String) {
  ANNUAL_MEMBERSHIP("الانخراط السنوي", "Annual Membership"),
  MONTHLY_TRAINING("واجب التدريب الشهري", "Monthly Training"),
  SPECIAL_TRAINING("تدريب خاص / معسكر", "Special Training"),
  EQUIPMENT_GEAR("معدات القتال", "Gear & Uniform"),
  OTHER("رسوم أخرى", "Other Fees"),
}

enum class PaymentMethod(val arLabel: String, val enLabel: String) {
  CASH("نقداً", "Cash"),
  CARD_POS("بطاقة بنكية (POS)", "POS Card"),
  BANK_TRANSFER("تحويل بنكي", "Bank Transfer"),
  ONLINE_GATEWAY("بوابة الدفع الإلكتروني", "Online Gateway"),
}

enum class PaymentStatus(val arLabel: String, val enLabel: String) {
  PENDING("قيد الانتظار", "Pending"),
  PAID("مؤدى", "Paid"),
  FAILED("فشل", "Failed"),
  REFUNDED("مسترجع", "Refunded"),
}

enum class Discipline(val arLabel: String, val enLabel: String) {
  WUSHU_SANDA("ووشو ساندا", "Wushu Sanda"),
  TAOLU("تاولو الاستعراضي", "Taolu Forms"),
  SELF_DEFENSE("الدفاع عن النفس", "Self-Defense"),
  YOUTH_WARRIORS("براعم الذئب الأسود", "Youth Warriors"),
}

enum class SessionStatus(val arLabel: String, val enLabel: String) {
  SCHEDULED("مبرمجة", "Scheduled"),
  CANCELLED("ملغاة", "Cancelled"),
  COMPLETED("منتهية", "Completed"),
}

enum class AttendanceStatus(val arLabel: String, val enLabel: String) {
  PRESENT("حاضر", "Present"),
  ABSENT("غائب", "Absent"),
  EXCUSED("مبرر", "Excused"),
  LATE("متأخر", "Late"),
}

enum class CheckInMethod(val arLabel: String, val enLabel: String) {
  MANUAL_COACH("تسجيل المدرب", "Coach Manual"),
  QR_SESSION("QR الحصة", "Session QR"),
  NFC_SESSION("NFC الحصة", "Session NFC"),
  FACIAL_CONFIRMED("تحقق الوجه", "Facial Verified"),
}

enum class GroupChatType(val arLabel: String, val enLabel: String) {
  TRAINING_CLASS("فوج تدريبي", "Training Class"),
  LEVEL("المستوى والأحزمة", "Belt Level"),
  COACHES("هيئة المدربين", "Coaches"),
  ACTIVITIES("أنشطة وبطولات", "Activities"),
}

enum class AnnouncementCategory(val arLabel: String, val enLabel: String) {
  SCHEDULE("تغيير البرنامج", "Schedule"),
  COMPETITION("بطولة ومنافسة", "Competition"),
  PAYMENT("تذكير مالي", "Payment"),
  GENERAL("إعلان عام", "General"),
}

enum class DocumentType(val arLabel: String, val enLabel: String) {
  MEMBERSHIP_CERT("شهادة الانخراط", "Membership Certificate"),
  PAYMENT_RECEIPT("وصل الأداء", "Payment Receipt"),
  OFFICIAL_LETTER("رسالة رسمية", "Official Letter"),
  TRAINING_CERT("شهادة المشاركة التدريبية", "Training Certificate"),
}

enum class DocStatus(val arLabel: String, val enLabel: String) {
  APPROVED("مصادق عليها", "Approved"),
  REVOKED("ملغاة", "Revoked"),
  ARCHIVED("مؤرشفة", "Archived"),
}

enum class DeviceType(val arLabel: String, val enLabel: String) {
  NFC_READER("قارئ NFC/RFID", "NFC/RFID Reader"),
  FACIAL_TERMINAL("جهاز التعرف على الوجه", "Facial Terminal"),
  DOOR_CONTROLLER("متحكم القفل الإلكتروني", "Door Lock Controller"),
}

enum class HardwareStatus(val arLabel: String, val enLabel: String) {
  ONLINE("متصل", "Online"),
  OFFLINE_CACHE("وضع محلي (بدون إنترنت)", "Offline Cache"),
  MAINTENANCE("صيانة", "Maintenance"),
  EMERGENCY_OPEN("فتح طارئ", "Emergency Open"),
}

enum class AppThemeMode(val arLabel: String, val enLabel: String) {
  BLACK("الثيم الأسود", "Black Theme"),
  DARK_NAVY("ثيم كحلي داكن", "Dark Navy Theme"),
  LIGHT("الثيم الفاتح", "Light Theme"),
}

