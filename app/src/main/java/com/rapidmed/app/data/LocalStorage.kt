package com.rapidmed.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object LocalStorage {
    private const val PREFS_NAME = "rapidmed_prefs_v4"
    private const val KEY_USER = "verified_user"
    private const val KEY_PLAN_ID = "active_plan_id"
    private const val KEY_INVOICES = "postpay_invoices"
    private const val KEY_MED_ID = "emergency_medical_id"

    fun saveUser(context: Context, user: VerifiedUser) {
        val json = JSONObject().apply {
            put("fullName", user.fullName)
            put("phoneNumber", user.phoneNumber)
            put("isPhoneVerified", user.isPhoneVerified)
            put("termsAcceptedAt", user.termsAcceptedAt)
            put("upiMandateLinked", user.upiMandateLinked)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER, json.toString())
            .apply()
    }

    fun loadUser(context: Context): VerifiedUser? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER, null) ?: return null
        return try {
            val json = JSONObject(raw)
            VerifiedUser(
                fullName = json.getString("fullName"),
                phoneNumber = json.getString("phoneNumber"),
                isPhoneVerified = json.optBoolean("isPhoneVerified", true),
                termsAcceptedAt = json.optString("termsAcceptedAt", "Verified & Signed"),
                upiMandateLinked = json.optBoolean("upiMandateLinked", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveMedicalId(context: Context, medId: EmergencyMedicalId) {
        val json = JSONObject().apply {
            put("bloodGroup", medId.bloodGroup)
            put("allergies", medId.allergies)
            put("emergencyContactName", medId.emergencyContactName)
            put("emergencyContactPhone", medId.emergencyContactPhone)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MED_ID, json.toString())
            .apply()
    }

    fun loadMedicalId(context: Context): EmergencyMedicalId {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MED_ID, null) ?: return EmergencyMedicalId()
        return try {
            val json = JSONObject(raw)
            EmergencyMedicalId(
                bloodGroup = json.optString("bloodGroup", "Not Set"),
                allergies = json.optString("allergies", "None listed"),
                emergencyContactName = json.optString("emergencyContactName", "Add Family Contact"),
                emergencyContactPhone = json.optString("emergencyContactPhone", "")
            )
        } catch (_: Exception) {
            EmergencyMedicalId()
        }
    }

    fun savePlanId(context: Context, planId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PLAN_ID, planId)
            .apply()
    }

    fun loadPlan(context: Context): MembershipPlan {
        val planId = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PLAN_ID, null) ?: return RapidMedRepository.freePlan
        return RapidMedRepository.allPlans.find { it.id == planId }
            ?: RapidMedRepository.freePlan
    }

    fun saveInvoices(context: Context, invoices: List<PostPayInvoice>) {
        val arr = JSONArray()
        invoices.forEach { inv ->
            arr.put(JSONObject().apply {
                put("invoiceId", inv.invoiceId)
                put("bookingId", inv.bookingId)
                put("city", inv.city)
                put("pickup", inv.pickup)
                put("hospitalName", inv.hospitalName)
                put("ambulanceTitle", inv.ambulanceTitle)
                put("vehiclePlate", inv.vehiclePlate)
                put("includeNurse", inv.includeNurse)
                put("includePriorityBed", inv.includePriorityBed)
                put("includeCriticalDoctor", inv.includeCriticalDoctor)
                put("planName", inv.planName)
                put("totalAmount", inv.totalAmount)
                put("dueWindowHours", inv.dueWindowHours)
                put("isPaid", inv.isPaid)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_INVOICES, arr.toString())
            .apply()
    }

    fun loadInvoices(context: Context): List<PostPayInvoice> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_INVOICES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<PostPayInvoice>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    PostPayInvoice(
                        invoiceId = obj.getString("invoiceId"),
                        bookingId = obj.getString("bookingId"),
                        city = obj.getString("city"),
                        pickup = obj.getString("pickup"),
                        hospitalName = obj.getString("hospitalName"),
                        ambulanceTitle = obj.getString("ambulanceTitle"),
                        vehiclePlate = obj.getString("vehiclePlate"),
                        includeNurse = obj.optBoolean("includeNurse", false),
                        includePriorityBed = obj.optBoolean("includePriorityBed", obj.optBoolean("includeEmergencyAppt", false)),
                        includeCriticalDoctor = obj.optBoolean("includeCriticalDoctor", false),
                        planName = obj.optString("planName", "Rapid Free"),
                        totalAmount = obj.getInt("totalAmount"),
                        dueWindowHours = obj.optInt("dueWindowHours", 24),
                        isPaid = obj.optBoolean("isPaid", false)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
