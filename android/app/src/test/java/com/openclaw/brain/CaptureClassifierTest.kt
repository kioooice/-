package com.openclaw.brain

import com.openclaw.brain.data.CaptureClassifier
import com.openclaw.brain.data.ItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureClassifierTest {
    @Test
    fun classifiesHttpTextAsLink() {
        val draft = CaptureClassifier.fromText(" https://example.com/design ")

        assertEquals(ItemKind.Link, draft.kind)
        assertEquals("example.com", draft.title)
        assertEquals("https://example.com/design", draft.sourceUrl)
        assertEquals("https://example.com/design", draft.content)
    }

    @Test
    fun classifiesPlainTextAsTextNote() {
        val draft = CaptureClassifier.fromText("A small product note that should be saved.")

        assertEquals(ItemKind.Text, draft.kind)
        assertEquals("A small product note that should be saved.", draft.title)
        assertEquals("", draft.sourceUrl)
    }

    @Test
    fun createsStableFingerprintsForEquivalentText() {
        val first = CaptureClassifier.fromText("  repeated idea  ")
        val second = CaptureClassifier.fromText("repeated idea")

        assertEquals(first.fingerprint, second.fingerprint)
        assertTrue(first.fingerprint.length >= 32)
    }
}
