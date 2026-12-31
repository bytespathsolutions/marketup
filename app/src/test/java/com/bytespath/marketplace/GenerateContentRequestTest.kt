package com.bytespath.marketplace

import com.bytespath.marketplace.data.models.BusinessResponse
import com.bytespath.marketplace.data.models.GenerateContentRequest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerateContentRequestTest {
    @Test
    fun serializesLocalProfileAndGenerationOptionsForStatelessApi() {
        val request = GenerateContentRequest(
            businessProfile = BusinessResponse(
                id = "business-1",
                businessName = "Sample Cafe",
                sector = "Food",
                createdAt = "2026-01-01T00:00:00Z"
            ),
            postType = "Promotional Post",
            includeHashtags = false
        )

        val payload = Json.encodeToString(request)

        assertTrue(payload.contains("\"business_profile\""))
        assertTrue(payload.contains("\"business_name\":\"Sample Cafe\""))
        assertTrue(payload.contains("\"post_type\":\"Promotional Post\""))
        assertTrue(payload.contains("\"include_hashtags\":false"))
        assertFalse(payload.contains("custom_api_key"))
    }
}
