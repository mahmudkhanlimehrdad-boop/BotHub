package com.example.model

enum class AppLanguage(val code: String) {
    EN("en"),
    FA("fa")
}

enum class PortfolioCategory {
    TELEGRAM_BOTS,
    WEBSITES
}

data class PortfolioItem(
    val title: String,
    val subtitleEn: String,
    val subtitleFa: String,
    val url: String,
    val category: PortfolioCategory
)

object BotFormContent {
    const val RESUME_URL = "https://mehrdad-mahmoudkhanli.ai.studio/"
    const val ORDER_URL = "https://t.me/CustomerrServiceBot"

    val portfolioItems = listOf(
        PortfolioItem(
            title = "@Appfinderrbot",
            subtitleEn = "App finder",
            subtitleFa = "اپ‌یاب",
            url = "https://t.me/Appfinderrbot",
            category = PortfolioCategory.TELEGRAM_BOTS
        ),
        PortfolioItem(
            title = "@Musicdownloadfindebot",
            subtitleEn = "Music search & download",
            subtitleFa = "جستجو و دانلود موسیقی",
            url = "https://t.me/Musicdownloadfindebot",
            category = PortfolioCategory.TELEGRAM_BOTS
        ),
        PortfolioItem(
            title = "@Drhair_barberbot",
            subtitleEn = "Barber booking",
            subtitleFa = "نوبت‌دهی آرایشگاه",
            url = "https://t.me/Drhair_barberbot",
            category = PortfolioCategory.TELEGRAM_BOTS
        ),
        PortfolioItem(
            title = "@Filesavebox_bot",
            subtitleEn = "File storage",
            subtitleFa = "ذخیرهٔ فایل",
            url = "https://t.me/Filesavebox_bot",
            category = PortfolioCategory.TELEGRAM_BOTS
        ),
        PortfolioItem(
            title = "QuotePro",
            subtitleEn = "Proforma & official invoice issuance",
            subtitleFa = "صدور پیش‌فاکتور و فاکتور رسمی",
            url = "https://quotepro.ir/",
            category = PortfolioCategory.WEBSITES
        ),
        PortfolioItem(
            title = "NerkhNama",
            subtitleEn = "Live Iran gold market prices",
            subtitleFa = "نمایش لحظه‌ای قیمت طلا در بازار ایران",
            url = "https://nerkhnama.ai.studio/",
            category = PortfolioCategory.WEBSITES
        ),
        PortfolioItem(
            title = "AurumAI",
            subtitleEn = "AI market analysis & signals",
            subtitleFa = "تحلیل بازار و سیگنال با هوش مصنوعی",
            url = "https://aurumai.ai.studio/",
            category = PortfolioCategory.WEBSITES
        ),
        PortfolioItem(
            title = "Mehrdad Mahmoudkhanli",
            subtitleEn = "Resume site",
            subtitleFa = "سایت رزومه",
            url = "https://mehrdad-mahmoudkhanli.ai.studio/",
            category = PortfolioCategory.WEBSITES
        )
    )

    data class Strings(
        val navPortfolio: String,
        val navResume: String,
        val navOrder: String,
        val panelATitle: String,
        val panelABody: String,
        val panelBTitle: String,
        val panelCTitle: String,
        val panelCBody: String,
        val panelDTitle: String,
        val panelDLabel1: String,
        val panelDBody: String,
        val panelDLabel2: String,
        val panelDCta: String,
        val panelDNote: String,
        val portfolioTitle: String,
        val portfolioBotsLabel: String,
        val portfolioWebsitesLabel: String,
        val portfolioNote: String,
        val portfolioCta: String
    )

    val en = Strings(
        navPortfolio = "PORTFOLIO",
        navResume = "RESUME",
        navOrder = "SUBMIT ORDER",
        panelATitle = "Websites\nThat Wow",
        panelABody = "BotForm designs custom, cinematic websites that turn visitors into customers. Fast, responsive, and built around your brand.",
        panelBTitle = "Your Business\nNever Sleeps",
        panelCTitle = "Telegram Bots\nBuilt To Order",
        panelCBody = "Bots for orders, bookings, file storage, and customer support. From app finders to barber booking, each one solves a real business need.",
        panelDTitle = "One Brand\nOne Ecosystem",
        panelDLabel1 = "CUSTOM DIGITAL BUILDS",
        panelDBody = "A website to tell your story and a Telegram bot to handle orders and customers. Together they make a complete digital presence, built by BotForm.",
        panelDLabel2 = "WEBSITE + TELEGRAM BOT",
        panelDCta = "Order your website + bot →",
        panelDNote = "Pricing is set per project after you submit a request and we have a short consultation.",
        portfolioTitle = "Portfolio",
        portfolioBotsLabel = "TELEGRAM BOTS",
        portfolioWebsitesLabel = "WEBSITES",
        portfolioNote = "Pricing depends on the project and is quoted after you submit a request and we have a consultation.",
        portfolioCta = "Submit an order →"
    )

    val fa = Strings(
        navPortfolio = "نمونه‌کارها",
        navResume = "رزومه",
        navOrder = "ثبت سفارش",
        panelATitle = "سایت‌هایی\nکه دیده می‌شوند",
        panelABody = "BotForm وب‌سایت‌های اختصاصی و سینمایی طراحی می‌کند که بازدیدکننده را به مشتری تبدیل می‌کنند؛ سریع، واکنش‌گرا و ساخته‌شده بر اساس برند شما.",
        panelBTitle = "کسب‌وکار شما\nهرگز نمی‌خوابد",
        panelCTitle = "ربات‌های تلگرام\nبه سفارش شما",
        panelCBody = "ربات برای ثبت سفارش، نوبت‌دهی، ذخیرهٔ فایل و پشتیبانی مشتری؛ از اپ‌یاب تا نوبت‌دهی آرایشگاه، هر ربات پاسخی به یک نیاز واقعی کسب‌وکار است.",
        panelDTitle = "یک برند\nیک اکوسیستم",
        panelDLabel1 = "ساخت دیجیتال اختصاصی",
        panelDBody = "یک وب‌سایت برای روایت داستان شما و یک ربات تلگرام برای مدیریت سفارش‌ها و مشتری‌ها. با هم یک حضور دیجیتال کامل می‌سازند؛ ساخته‌شده توسط BotForm.",
        panelDLabel2 = "وب‌سایت + ربات تلگرام",
        panelDCta = "سایت و ربات خود را سفارش دهید ←",
        panelDNote = "قیمت بعد از ثبت درخواست و مشاوره کوتاه، بر اساس نوع پروژه تعیین می‌شود.",
        portfolioTitle = "نمونه‌کارها",
        portfolioBotsLabel = "ربات‌های تلگرام",
        portfolioWebsitesLabel = "وب‌سایت‌ها",
        portfolioNote = "قیمت بسته به پروژه است و بعد از ثبت درخواست و مشاوره اعلام می‌شود.",
        portfolioCta = "ثبت سفارش ←"
    )
}
