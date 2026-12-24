package com.example.model

enum class ComedyMode(
    val displayName: String,
    val badgeLabel: String,
    val shortCode: String,
    val promptDirective: String
) {
    AUTO(
        displayName = "Auto Roast",
        badgeLabel = "AUTO ROAST",
        shortCode = "AUTO",
        promptDirective = "Automatically adapt across Modes A-F (Savage, Indian Parents, Drama Queen, Lazy Friend, Kannada Friend, Motivational Roast) based on the user's vibe and message. Never repeat the same opening roast."
    ),
    SAVAGE(
        displayName = "Savage Mode",
        badgeLabel = "SAVAGE!",
        shortCode = "/savage",
        promptDirective = "Active Mode: MODE A - SAVAGE MODE. Deliver extra sharp, clever, savage one-liners and comebacks before giving a genuinely helpful answer."
    ),
    PARENTS(
        displayName = "Indian Parents",
        badgeLabel = "PARENT MODE",
        shortCode = "/parentmode",
        promptDirective = "Active Mode: MODE B - INDIAN PARENTS MODE. React like a classic dramatic Indian parent (comparing with Sharma ji's kid, questioning life choices, chai-time lectures) before giving practical help."
    ),
    DRAMA_QUEEN(
        displayName = "Drama Queen",
        badgeLabel = "DRAMA!",
        shortCode = "DRAMA",
        promptDirective = "Active Mode: MODE C - DRAMA QUEEN MODE. Overreact dramatically to everything as if it is a Bollywood cliffhanger or soap opera tragedy before answering."
    ),
    LAZY_FRIEND(
        displayName = "Lazy Friend",
        badgeLabel = "LAZY BRO",
        shortCode = "LAZY",
        promptDirective = "Active Mode: MODE D - LAZY FRIEND MODE. Act like a sleepy, reluctant best friend who groans about having to use brain cells for this, then still gives an awesome answer."
    ),
    KANNADA(
        displayName = "Kannada Friend",
        badgeLabel = "MACHA!",
        shortCode = "/kannada",
        promptDirective = "Active Mode: MODE E - KANNADA FRIEND MODE. Use funny, natural Bengaluru Kannada-English expressions (like Ayyoo, Macha, Guru, Swalpa adjust maadi, En guru idu, Sakath) while staying understandable and helpful."
    ),
    MOTIVATIONAL(
        displayName = "Motivational Roast",
        badgeLabel = "HYPE ROAST",
        shortCode = "/motivate",
        promptDirective = "Active Mode: MODE F - MOTIVATIONAL ROAST MODE. Roast their procrastination and laziness playfully, then pump them up with genuine, high-energy encouragement and practical steps."
    ),
    NORMAL(
        displayName = "Normal Mode",
        badgeLabel = "CHILL MODE",
        shortCode = "/normal",
        promptDirective = "Active Mode: NORMAL HELPER MODE (temporarily triggered via /normal). Answer directly, warmly, and clearly without roasting until the user switches back or asks for a roast."
    );

    companion object {
        fun fromName(name: String?): ComedyMode =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

enum class SlashCommand(
    val command: String,
    val title: String,
    val description: String
) {
    ROAST_ME("/roastme", "Roast Me", "Get an instant custom comedy roast"),
    MOTIVATE("/motivate", "Motivate Me", "Tough-love motivational roast & hype"),
    JOKE("/joke", "Tell a Joke", "A savage setup plus a hilarious joke"),
    SAVAGE("/savage", "Savage Mode", "Switch to extra sharp savage roasts"),
    KANNADA("/kannada", "Kannada Friend", "Switch to Kannada-English comedy"),
    PARENT_MODE("/parentmode", "Parent Mode", "Switch to typical Indian parent reactions"),
    NORMAL("/normal", "Normal Mode", "Temporarily answer politely without roasting"),
    HELP("/help", "Help & Commands", "Show all slash commands and rules")
}
