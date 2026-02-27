package com.dezignpool.crm.data.remote.models

import com.google.gson.annotations.SerializedName

data class MetaLeadsResponse(
    @SerializedName("data") val data: List<MetaLeadData>,
    @SerializedName("paging") val paging: MetaPaging?
)

data class MetaLeadData(
    @SerializedName("id") val id: String,
    @SerializedName("created_time") val createdTime: String,
    @SerializedName("field_data") val fieldData: List<MetaFieldData>
)

data class MetaFieldData(
    @SerializedName("name") val name: String,
    @SerializedName("values") val values: List<String>
)

data class MetaPaging(
    @SerializedName("cursors") val cursors: MetaCursors,
    @SerializedName("next") val next: String?
)

data class MetaCursors(
    @SerializedName("before") val before: String,
    @SerializedName("after") val after: String
)

data class MetaAdSetResponse(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("status") val status: String
)

data class MetaFormResponse(
    @SerializedName("data") val data: List<MetaLeadFormData>
)

data class MetaLeadFormData(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("status") val status: String,
    @SerializedName("leads") val leads: MetaLeadsResponse?
)

// Parsed lead from Meta fields
data class ParsedMetaLead(
    val metaLeadId: String,
    val name: String,
    val phone: String,
    val email: String,
    val projectType: String,
    val budget: String,
    val location: String,
    val campaign: String,
    val createdTime: String
) {
    companion object {
        fun fromMetaData(data: MetaLeadData, campaign: String = ""): ParsedMetaLead {
            val fields = data.fieldData.associate { it.name.lowercase() to it.values.firstOrNull().orEmpty() }
            return ParsedMetaLead(
                metaLeadId = data.id,
                name = fields["full_name"] ?: fields["name"] ?: "",
                phone = fields["phone_number"] ?: fields["phone"] ?: "",
                email = fields["email"] ?: "",
                projectType = fields["project_type"] ?: fields["what_type_of_project"] ?: "",
                budget = fields["budget"] ?: fields["approximate_budget"] ?: "",
                location = fields["city"] ?: fields["location"] ?: "",
                campaign = campaign,
                createdTime = data.createdTime
            )
        }
    }
}
