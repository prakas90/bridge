package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class GeminiUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class GeminiChatRole(val wireValue: String) {
    USER("user"),
    ASSISTANT("assistant"),
    ;

    companion object {
        fun fromWire(raw: String?): GeminiChatRole =
            entries.firstOrNull { it.wireValue == raw } ?: ASSISTANT
    }
}

@Keep
@IgnoreExtraProperties
data class GeminiChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = GeminiChatRole.USER.wireValue,
    val text: String = "",
    val topic: String? = null,
    val modelUsed: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
