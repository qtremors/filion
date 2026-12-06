package dev.qtremors.filion

import android.net.Uri
import androidx.compose.runtime.Immutable
import dev.qtremors.filion.settings.ModelSortOrder

@Immutable
data class FolderItem(
    val uri: Uri,
    val displayName: String
)

@Immutable
data class ModelTarget(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val folderName: String = "",
    val canonicalKey: String = uri.toString(),
    val lastOpenedTimestamp: Long = 0L,
    val rootFolderUri: String = ""
)

fun ModelTarget.belongsToFolder(folder: FolderItem): Boolean {
    val folderUriStr = folder.uri.toString()
    if (rootFolderUri.isNotEmpty()) {
        return rootFolderUri == folderUriStr
    }
    return folderName.equals(folder.displayName, ignoreCase = true)
}

fun List<ModelTarget>.sortedByOrder(order: ModelSortOrder): List<ModelTarget> = when (order) {
    ModelSortOrder.NAME_ASC -> sortedWith { a, b -> compareNaturalIgnoreCase(a.displayName, b.displayName) }
    ModelSortOrder.NAME_DESC -> sortedWith { a, b -> compareNaturalIgnoreCase(b.displayName, a.displayName) }
    ModelSortOrder.SIZE_DESC -> sortedWith(
        compareByDescending<ModelTarget> { it.sizeBytes }
            .thenComparator { a, b -> compareNaturalIgnoreCase(a.displayName, b.displayName) }
    )
    ModelSortOrder.SIZE_ASC -> sortedWith(
        compareBy<ModelTarget> { it.sizeBytes }
            .thenComparator { a, b -> compareNaturalIgnoreCase(a.displayName, b.displayName) }
    )
}

/**
 * Compares two filenames naturally (case-insensitive, numeric chunks compared by value
 * so Drone2 sorts before Drone10).
 */
fun compareNaturalIgnoreCase(a: String, b: String): Int {
    var i = 0
    var j = 0
    val lenA = a.length
    val lenB = b.length

    while (i < lenA && j < lenB) {
        val ca = a[i]
        val cb = b[j]
        if (ca.isDigit() && cb.isDigit()) {
            val startA = i
            while (i < lenA && a[i].isDigit()) i++
            val startB = j
            while (j < lenB && b[j].isDigit()) j++

            val numA = a.substring(startA, i).trimStart('0')
            val numB = b.substring(startB, j).trimStart('0')
            if (numA.length != numB.length) {
                return numA.length.compareTo(numB.length)
            }
            val cmp = numA.compareTo(numB)
            if (cmp != 0) return cmp
        } else {
            val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
            if (cmp != 0) return cmp
            i++
            j++
        }
    }
    val remCmp = (lenA - i).compareTo(lenB - j)
    if (remCmp != 0) return remCmp
    val ciCmp = a.compareTo(b, ignoreCase = true)
    if (ciCmp != 0) return ciCmp
    return a.compareTo(b)
}
