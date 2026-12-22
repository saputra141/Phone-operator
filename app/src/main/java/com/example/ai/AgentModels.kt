package com.example.ai

enum class AgentPhase(val label: String) {
    IDLE("IDLE"),
    OBSERVE("OBSERVE"),
    ANALYZE("ANALYZE"),
    PLAN("PLAN"),
    EXECUTE("EXECUTE"),
    VERIFY("VERIFY"),
    CONTINUE("CONTINUE"),
    AWAITING_CONFIRM("CONFIRM"),
    PAUSED("PAUSED"),
    COMPLETED("COMPLETED"),
    STOPPED("STOPPED"),
    ERROR("ERROR")
}

enum class OperatorActionType {
    OPEN_APP,
    WEB_SEARCH,
    OPEN_URL,
    YOUTUBE_SEARCH,
    OPEN_SETTINGS,
    COMPOSE_WHATSAPP,
    COMPOSE_SMS,
    OPEN_DIALER,
    COPY_CLIPBOARD,
    SAVE_DOCUMENT,
    RUN_OCR,
    NAVIGATE_SCREEN,
    PHOTO_EDITOR,
    USER_GUIDANCE
}

enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH
}

enum class StepStatus {
    PENDING,
    RUNNING,
    AWAITING_CONFIRM,
    VERIFIED,
    UNVERIFIED,
    NEEDS_USER,
    FAILED,
    SKIPPED
}

data class AgentStep(
    val stepNumber: Int,
    val title: String,
    val rationale: String,
    val actionType: OperatorActionType,
    val target: String,
    val payload: String,
    val riskLevel: RiskLevel,
    val verifyHint: String,
    val status: StepStatus = StepStatus.PENDING,
    val resultMessage: String = ""
)

data class AgentPlan(
    val goal: String,
    val language: String,
    val summary: String,
    val steps: List<AgentStep>,
    val safetyNote: String
)

data class ScreenAnalysis(
    val activeContext: String,
    val summary: String,
    val suggestedAction: String,
    val keyElements: List<String>,
    val confidence: Double,
    val targetX: Int?,
    val targetY: Int?,
    val targetLabel: String?
)

data class StepVerification(
    val verified: Boolean,
    val observation: String,
    val nextActionAdvice: String
)

sealed interface AiCallResult<out T> {
    data class Success<T>(val data: T, val usedFallback: Boolean = false) : AiCallResult<T>
    data class Error(val message: String) : AiCallResult<Nothing>
}
