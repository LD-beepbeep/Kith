package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.ui.CircleSpaceData
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Exports a readable JSON archive of the active circle's memories, plans, expenses,
 * polls, places, shared list, and countdowns so members always retain their data.
 */
object KithDataExporter {

    fun buildCircleExportJson(
        space: CircleSpaceData,
        exportedAtMs: Long = System.currentTimeMillis()
    ): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val sb = StringBuilder(4096)
        sb.append("{\n")
        sb.append("  \"format\": \"kith-circle-export-v1\",\n")
        sb.append("  \"exportedAt\": ${q(iso.format(Date(exportedAtMs)))},\n")

        // Circle info
        sb.append("  \"circle\": {\n")
        sb.append("    \"id\": ${q(space.circle.id)},\n")
        sb.append("    \"name\": ${q(space.circle.name)},\n")
        sb.append("    \"description\": ${q(space.circle.description)},\n")
        sb.append("    \"type\": ${q(space.circle.circleType)},\n")
        sb.append("    \"memberCount\": ${space.members.size}\n")
        sb.append("  },\n")

        // Members (names/handles/interests only — no raw photos or private location tokens)
        sb.append("  \"members\": [\n")
        space.members.forEachIndexed { idx, m ->
            sb.append("    {\n")
            sb.append("      \"displayName\": ${q(m.displayName)},\n")
            sb.append("      \"handle\": ${q(m.handle)},\n")
            sb.append("      \"bio\": ${q(m.bio)},\n")
            sb.append("      \"interests\": ${qList(m.interests)},\n")
            sb.append("      \"topArtists\": ${qList(m.topArtists)}\n")
            sb.append("    }${comma(idx, space.members.size)}\n")
        }
        sb.append("  ],\n")

        // Posts
        sb.append("  \"posts\": [\n")
        space.posts.forEachIndexed { idx, p ->
            val created = p.createdAt?.toDate()?.time?.let { iso.format(Date(it)) }.orEmpty()
            sb.append("    {\n")
            sb.append("      \"author\": ${q(p.authorName)},\n")
            sb.append("      \"type\": ${q(p.mediaType)},\n")
            sb.append("      \"caption\": ${q(p.caption)},\n")
            sb.append("      \"location\": ${q(p.locationLabel.orEmpty())},\n")
            sb.append("      \"trackTitle\": ${q(p.trackTitle.orEmpty())},\n")
            sb.append("      \"trackArtist\": ${q(p.trackArtist.orEmpty())},\n")
            sb.append("      \"likes\": ${p.likedByUids.size},\n")
            sb.append("      \"reactionCount\": ${p.reactionEntries.size},\n")
            sb.append("      \"commentCount\": ${p.commentCount},\n")
            sb.append("      \"createdAt\": ${q(created)}\n")
            sb.append("    }${comma(idx, space.posts.size)}\n")
        }
        sb.append("  ],\n")

        // Events & Expenses
        sb.append("  \"plans\": [\n")
        space.events.forEachIndexed { idx, ev ->
            val expenses = ev.parsedExpenses()
            sb.append("    {\n")
            sb.append("      \"title\": ${q(ev.title)},\n")
            sb.append("      \"description\": ${q(ev.description)},\n")
            sb.append("      \"category\": ${q(ev.category)},\n")
            sb.append("      \"status\": ${q(ev.status)},\n")
            sb.append("      \"date\": ${q(if (ev.eventDateEpochMs > 0L) iso.format(Date(ev.eventDateEpochMs)) else "")},\n")
            sb.append("      \"location\": ${q(ev.locationName)},\n")
            sb.append("      \"goingCount\": ${ev.goingUids.size},\n")
            sb.append("      \"wrappedUp\": ${ev.wrappedUp},\n")
            sb.append("      \"memoryNote\": ${q(ev.memoryNote.orEmpty())},\n")
            sb.append("      \"checklist\": ${qList(ev.checklistItems)},\n")
            sb.append("      \"expenses\": [\n")
            expenses.forEachIndexed { eIdx, exp ->
                sb.append("        {\n")
                sb.append("          \"title\": ${q(exp.title)},\n")
                sb.append("          \"payer\": ${q(exp.payerName)},\n")
                sb.append("          \"amountCents\": ${exp.amountCents},\n")
                sb.append("          \"splitCount\": ${exp.splitUids.size},\n")
                sb.append("          \"settledCount\": ${exp.settledUids.size}\n")
                sb.append("        }${comma(eIdx, expenses.size)}\n")
            }
            sb.append("      ]\n")
            sb.append("    }${comma(idx, space.events.size)}\n")
        }
        sb.append("  ],\n")

        // Polls
        sb.append("  \"polls\": [\n")
        space.polls.forEachIndexed { idx, poll ->
            sb.append("    {\n")
            sb.append("      \"question\": ${q(poll.question)},\n")
            sb.append("      \"category\": ${q(poll.category)},\n")
            sb.append("      \"options\": ${qList(poll.options)},\n")
            sb.append("      \"totalVoters\": ${poll.totalUniqueVoters()}\n")
            sb.append("    }${comma(idx, space.polls.size)}\n")
        }
        sb.append("  ],\n")

        // Places
        sb.append("  \"places\": [\n")
        space.places.forEachIndexed { idx, pl ->
            sb.append("    {\n")
            sb.append("      \"title\": ${q(pl.title)},\n")
            sb.append("      \"category\": ${q(pl.category)},\n")
            sb.append("      \"address\": ${q(pl.addressLabel)},\n")
            sb.append("      \"note\": ${q(pl.note)},\n")
            sb.append("      \"upvotes\": ${pl.upvotedByUids.size}\n")
            sb.append("    }${comma(idx, space.places.size)}\n")
        }
        sb.append("  ],\n")

        // Shared list / bucket list
        sb.append("  \"sharedList\": [\n")
        space.bucketList.forEachIndexed { idx, item ->
            sb.append("    {\n")
            sb.append("      \"title\": ${q(item.title)},\n")
            sb.append("      \"description\": ${q(item.description)},\n")
            sb.append("      \"completed\": ${item.completed},\n")
            sb.append("      \"completionNote\": ${q(item.completionNote.orEmpty())}\n")
            sb.append("    }${comma(idx, space.bucketList.size)}\n")
        }
        sb.append("  ],\n")

        // Countdowns
        sb.append("  \"countdowns\": [\n")
        space.countdowns.forEachIndexed { idx, cd ->
            sb.append("    {\n")
            sb.append("      \"title\": ${q(cd.title)},\n")
            sb.append("      \"category\": ${q(cd.category)},\n")
            sb.append("      \"targetDate\": ${q(if (cd.targetDateEpochMs > 0L) iso.format(Date(cd.targetDateEpochMs)) else "")},\n")
            sb.append("      \"note\": ${q(cd.note)}\n")
            sb.append("    }${comma(idx, space.countdowns.size)}\n")
        }
        sb.append("  ]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun exportAndShare(context: Context, space: CircleSpaceData): Result<File> = runCatching {
        val dir = File(context.cacheDir, "shared_files").apply { mkdirs() }
        val safeName = space.circle.name
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "circle" }
            .take(32)
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val outFile = File(dir, "kith_${safeName}_$dateStamp.json")
        outFile.writeText(buildCircleExportJson(space), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Kith export — ${space.circle.name}")
            putExtra(
                Intent.EXTRA_TEXT,
                "Backup archive for \"${space.circle.name}\" (${space.posts.size} posts, ${space.events.size} plans, ${space.places.size} places)."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Export ${space.circle.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        KithDiagnostics.recordEvent("DataExport", "Exported ${outFile.length()} bytes")
        outFile
    }.onFailure { err ->
        KithDiagnostics.recordError("DataExport", "Export failed", err)
    }

    private fun q(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append(' ') else append(ch)
            }
        }
        append('"')
    }

    private fun qList(items: List<String>): String =
        items.joinToString(prefix = "[", postfix = "]", separator = ", ") { q(it) }

    private fun comma(idx: Int, size: Int): String = if (idx < size - 1) "," else ""
}
