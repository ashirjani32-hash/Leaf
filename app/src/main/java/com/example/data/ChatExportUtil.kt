package com.example.data

import android.content.Context
import android.content.Intent
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ChatExportUtil {
    private val dateTimeFormat = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault())

    fun buildTranscript(chatTitle: String, messages: List<ChatMessage>): String {
        val sb = StringBuilder()
        sb.appendLine("LeafChat Conversation Export")
        sb.appendLine("Chat: $chatTitle")
        sb.appendLine("Exported: ${dateTimeFormat.format(Date())}")
        sb.appendLine("Messages: ${messages.size}")
        sb.appendLine("----------------------------------------")
        messages.sortedBy { it.createdAt?.seconds ?: 0L }.forEach { msg ->
            val time = (msg.createdAt ?: Timestamp.now()).toDate()
            val formatted = dateTimeFormat.format(time)
            val content = when {
                msg.deleted -> "[Message deleted]"
                msg.resolvedType() == MessageType.VOICE -> "[Voice message ${msg.durationSec}s]"
                msg.resolvedType() == MessageType.IMAGE -> "[Image] ${msg.body.ifBlank { msg.mediaLabel }}"
                msg.resolvedType() == MessageType.VIDEO -> "[Video] ${msg.body.ifBlank { msg.mediaLabel }}"
                msg.resolvedType() == MessageType.DOCUMENT -> "[Document] ${msg.mediaLabel.ifBlank { msg.body }}"
                msg.resolvedType() == MessageType.AUDIO -> "[Audio] ${msg.mediaLabel.ifBlank { msg.body }}"
                else -> msg.body
            }
            sb.appendLine("[$formatted] ${msg.senderName}: $content")
        }
        return sb.toString()
    }

    fun shareTranscript(context: Context, chatTitle: String, messages: List<ChatMessage>) {
        val text = buildTranscript(chatTitle, messages)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "LeafChat export - $chatTitle")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Export chat"))
    }
}
