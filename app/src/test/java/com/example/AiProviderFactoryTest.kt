package com.example

import com.example.data.AiProviderConfig
import com.example.data.AiProviderConfigStore
import com.example.data.AiProviderFactory
import com.example.data.AiProviderType
import com.example.viewmodel.MockQuestionMix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiProviderFactoryTest {

    @Test
    fun `sanitizeFastApiBaseUrl normalizes valid http and https urls`() {
        assertEquals(
            "http://10.0.2.2:8001",
            AiProviderFactory.sanitizeFastApiBaseUrl("  http://10.0.2.2:8001/  ").getOrThrow()
        )
        assertEquals(
            "https://master-ai.example.com/api",
            AiProviderFactory.sanitizeFastApiBaseUrl("https://master-ai.example.com/api///").getOrThrow()
        )
    }

    @Test
    fun `sanitizeFastApiBaseUrl rejects unsafe schemes empty hosts spaces and userinfo`() {
        assertTrue(AiProviderFactory.sanitizeFastApiBaseUrl("").isFailure)
        assertTrue(AiProviderFactory.sanitizeFastApiBaseUrl("file:///etc/passwd").isFailure)
        assertTrue(AiProviderFactory.sanitizeFastApiBaseUrl("javascript:alert(1)").isFailure)
        assertTrue(AiProviderFactory.sanitizeFastApiBaseUrl("http://user:pass@localhost:8001").isFailure)
        assertTrue(AiProviderFactory.sanitizeFastApiBaseUrl("http://localhost 8001").isFailure)
        assertTrue(AiProviderFactory.sanitizeFastApiBaseUrl("http:///health").isFailure)
    }

    @Test
    fun `parseSseDeltaLine extracts openai streaming tokens and done marker`() {
        val tokenLine = """data: {"id":"chatcmpl-1","choices":[{"delta":{"content":"Master"}}]}"""
        assertEquals("Master", AiProviderFactory.parseSseDeltaLine(tokenLine))
        assertEquals("[DONE]", AiProviderFactory.parseSseDeltaLine("data: [DONE]"))
        assertNull(AiProviderFactory.parseSseDeltaLine("event: ping"))
        assertNull(AiProviderFactory.parseSseDeltaLine(""))
    }

    @Test
    fun `unwrapFastApiJsonResponse unwraps direct fenced nested and openai payloads`() {
        val direct = """{"journeyTitle":"DSA","topics":[]}"""
        assertEquals(direct, AiProviderFactory.unwrapFastApiJsonResponse(direct))

        val fencedWrapper = """{"json_text":"```json\n{\"ok\":true}\n```"}"""
        assertEquals("""{"ok":true}""", AiProviderFactory.unwrapFastApiJsonResponse(fencedWrapper))

        val nestedObject = """{"data":{"score":95}}"""
        assertEquals("""{"score":95}""", AiProviderFactory.unwrapFastApiJsonResponse(nestedObject))

        val openAiEnvelope = """{"choices":[{"message":{"content":"{\"questions\":[]}"}}]}"""
        assertEquals("""{"questions":[]}""", AiProviderFactory.unwrapFastApiJsonResponse(openAiEnvelope))
    }

    @Test
    fun `AiProviderConfigStore updates state and clears openai key cleanly`() {
        val original = AiProviderConfigStore.currentConfig
        try {
            AiProviderConfigStore.updateConfig {
                AiProviderConfig(
                    providerType = AiProviderType.OPENAI,
                    fastApiBaseUrl = "http://localhost:8001",
                    openAiApiKey = "sk-test-local-only",
                    openAiModel = "gpt-4o",
                    fallbackToGeminiOnError = true
                )
            }
            val updated = AiProviderConfigStore.currentConfig
            assertEquals(AiProviderType.OPENAI, updated.providerType)
            assertEquals("gpt-4o", updated.openAiModel)
            assertTrue(updated.fallbackToGeminiOnError)

            AiProviderConfigStore.clearOpenAiKey()
            assertEquals("", AiProviderConfigStore.currentConfig.openAiApiKey)
        } finally {
            AiProviderConfigStore.updateConfig { original }
        }
    }

    @Test
    fun `MockQuestionMix flags objective versus full descriptive numerical mix`() {
        assertFalse(MockQuestionMix.OBJECTIVE_ONLY.includeDescriptiveAndNumerical)
        assertTrue(MockQuestionMix.FULL_MIX.includeDescriptiveAndNumerical)
    }
}
