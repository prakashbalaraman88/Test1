package com.dezignpool.crm.data.remote.api

import com.dezignpool.crm.data.remote.models.WhatsAppMessageRequest
import com.dezignpool.crm.data.remote.models.WhatsAppMessageResponse
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface WhatsAppApiService {

    /**
     * Send a WhatsApp message via Cloud API
     */
    @POST("{phone_number_id}/messages")
    suspend fun sendMessage(
        @Path("phone_number_id") phoneNumberId: String,
        @Header("Authorization") authorization: String,
        @Body request: WhatsAppMessageRequest
    ): WhatsAppMessageResponse
}
