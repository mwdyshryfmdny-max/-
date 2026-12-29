package com.example.data.model

enum class GlobalRole(val arabicLabel: String) {
    USER("مستخدم"),
    SUPER_ADMIN("مدير عام"),
}

enum class RoomRole(val arabicLabel: String) {
    OWNER("مالك الغرفة"),
    ADMIN("مشرف الغرفة"),
    MEMBER("عضو"),
}

enum class AccountStatus(val arabicLabel: String) {
    ACTIVE("نشط"),
    SUSPENDED("موقوف"),
    DELETED("محذوف"),
}

enum class RoomStatus(val arabicLabel: String) {
    ACTIVE("نشطة"),
    SUSPENDED("موقوفة"),
    CLOSED("مغلقة"),
}

enum class CompetitionType(val arabicLabel: String, val maxSuggested: Int) {
    DUO("منافسة ثنائية", 2),
    GROUP("منافسة جماعية", 50),
    TEAM("منافسة فرق", 60),
}

enum class RoomPrivacy(val arabicLabel: String, val description: String) {
    AUTO_JOIN("انضمام مباشر بالكود", "يدخل العضو فور التحقق من صلاحية كود الدعوة"),
    APPROVAL_REQUIRED("يتطلب موافقة المالك", "يُرسل طلب انضمام للمالك أو المشرفين أولاً"),
    INVITE_ONLY("دعوات خاصة فقط", "يسمح فقط برموز الدعوة النشطة وغير الملغاة"),
}

enum class TaskDifficulty(val arabicLabel: String, val defaultPoints: Int) {
    SIMPLE("بسيطة", 5),
    MEDIUM("متوسطة", 10),
    DIFFICULT("صعبة", 20),
    MAJOR("كبرى", 30),
    WEEKLY_CHALLENGE("تحدٍ أسبوعي", 40),
}

enum class TaskStatus(val arabicLabel: String) {
    NOT_STARTED("لم تبدأ"),
    IN_PROGRESS("قيد التنفيذ"),
    COMPLETED("مكتملة"),
    OVERDUE("متأخرة"),
    CANCELLED("ملغاة"),
}

enum class TaskRecurrence(val arabicLabel: String) {
    NONE("مرة واحدة"),
    DAILY("يومية"),
    WEEKLY("أسبوعية"),
}

enum class UserLevel(val arabicLabel: String, val minPoints: Int, val nextPoints: Int) {
    BEGINNER("مبتدئ", 0, 50),
    HARD_WORKER("مجتهد", 50, 150),
    PROFESSIONAL("محترف", 150, 350),
    LEGEND("أسطورة", 350, 700),
    CHAMPION("بطل المراكمين", 700, 1500);

    companion object {
        fun fromPoints(points: Int): UserLevel = entries.lastOrNull { points >= it.minPoints } ?: BEGINNER
    }
}

enum class ProfileTitle(val arabicLabel: String, val unlockPoints: Int) {
    NEWCOMER("مراكم صاعد", 0),
    CONSISTENT("صاحب الهمة", 30),
    TEAM_STAR("نجم الغرفة", 100),
    IRON_WILL("إرادة من حديد", 250),
    CHAMPION("سيد التحديات", 500),
}

enum class ProfileFrame(val arabicLabel: String) {
    GOLD("الإطار الذهبي"),
    EMERALD("الإطار الزمردي"),
    NAVY("الإطار الكحلي الملكي"),
    CLASSIC("الإطار الكلاسيكي"),
}

enum class ReportStatus(val arabicLabel: String) {
    OPEN("قيد المراجعة"),
    RESOLVED("تم الحل"),
    DISMISSED("مرفوض"),
}

enum class JoinRequestStatus(val arabicLabel: String) {
    PENDING("بانتظار الموافقة"),
    APPROVED("مقبول"),
    REJECTED("مرفوض"),
}

enum class ChallengeType(val arabicLabel: String) {
    DAILY("يومي"),
    WEEKLY("أسبوعي"),
    HEAD_TO_HEAD("مواجهة ودية"),
    TEAM("فريق"),
}

enum class LeaderboardPeriod(val arabicLabel: String) {
    WEEKLY("الأسبوع"),
    MONTHLY("الشهر"),
    ALL_TIME("الكل"),
}

val MOTIVATIONAL_MESSAGES = listOf(
    "راكمنا كتير... بس هنخلّصها سوا!",
    "خطوة صغيرة اليوم أفضل من انتظار الغد 💪",
    "استمر بهدوء، التقدم الثابت يصنع الفارق ✨",
    "فخورين بالتزامك يا بطل! كمل بنفس الروح 🌟",
    "الراحة جزء من الإنجاز — خد نفسك وكمل بتركيز ☕",
    "كل مهمة تخلصها تقرّبنا كلنا من الهدف 🏆",
    "مافيش عقاب هنا، فيه بداية جديدة في كل لحظة 🌱",
)
