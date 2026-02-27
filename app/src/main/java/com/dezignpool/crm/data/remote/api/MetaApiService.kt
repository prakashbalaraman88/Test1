package com.dezignpool.crm.data.remote.api

import com.dezignpool.crm.data.remote.models.MetaFormResponse
import com.dezignpool.crm.data.remote.models.MetaLeadsResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface MetaApiService {

    /**
     * Get leads from a specific lead form
     */
    @GET("{form_id}/leads")
    suspend fun getLeadsFromForm(
        @Path("form_id") formId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String = "id,created_time,field_data",
        @Query("after") after: String? = null,
        @Query("limit") limit: Int = 100
    ): MetaLeadsResponse

    /**
     * Get lead forms from a page
     */
    @GET("{page_id}/leadgen_forms")
    suspend fun getLeadForms(
        @Path("page_id") pageId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String = "id,name,status,leads{id,created_time,field_data}"
    ): MetaFormResponse

    /**
     * Get a specific lead by ID
     */
    @GET("{lead_id}")
    suspend fun getLeadById(
        @Path("lead_id") leadId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String = "id,created_time,field_data,ad_id,adset_id,campaign_id,form_id"
    ): com.dezignpool.crm.data.remote.models.MetaLeadData

    /**
     * Get leads from an ad
     */
    @GET("{ad_id}/leads")
    suspend fun getLeadsFromAd(
        @Path("ad_id") adId: String,
        @Query("access_token") accessToken: String,
        @Query("fields") fields: String = "id,created_time,field_data",
        @Query("after") after: String? = null
    ): MetaLeadsResponse
}
