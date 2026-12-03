package com.duehour.app.data.remote

import com.duehour.app.data.model.BnplProvider
import com.duehour.app.data.model.Installment
import com.duehour.app.data.model.PaymentFrequency
import com.duehour.app.data.model.PaymentTransaction
import com.duehour.app.data.model.PurchasePlan
import com.duehour.app.data.model.UserSettings
import com.duehour.app.util.CurrencyFormatter
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val deviceId: String,
    private val db: FirebaseFirestore = Firebase.firestore
) {
    private fun userDoc() = db.collection("users").document(deviceId)
    private fun providersCol() = userDoc().collection("providers")
    private fun plansCol() = userDoc().collection("plans")
    private fun transactionsCol() = userDoc().collection("transactions")

    suspend fun ensureUserInitialized(defaultSettings: UserSettings) {
        val snap = userDoc().get().await()
        if (!snap.exists()) {
            userDoc().set(settingsToMap(defaultSettings)).await()
        }
    }

    fun observeSettings(): Flow<UserSettings> = callbackFlow {
        val registration = userDoc().addSnapshotListener { snapshot, error ->
            if (error != null) {
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                trySend(snapshotToSettings(snapshot))
            } else {
                trySend(UserSettings())
            }
        }
        awaitClose { registration.remove() }
    }

    fun observeCustomProviders(): Flow<List<BnplProvider>> = callbackFlow {
        val registration = providersCol()
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val name = doc.getString("name")?.trim().orEmpty()
                    if (name.isEmpty()) null
                    else BnplProvider(
                        id = doc.id,
                        name = name,
                        colorHex = doc.getString("colorHex") ?: "#0F5132",
                        isBuiltIn = false
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observePlans(): Flow<List<PurchasePlan>> = callbackFlow {
        val registration = plansCol()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull(::snapshotToPlan).orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeTransactions(): Flow<List<PaymentTransaction>> = callbackFlow {
        val registration = transactionsCol()
            .orderBy("paidAtMillis", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull(::snapshotToTransaction).orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun fetchPlansOnce(): List<PurchasePlan> {
        val snap = plansCol().get().await()
        return snap.documents.mapNotNull(::snapshotToPlan)
    }

    suspend fun fetchSettingsOnce(): UserSettings {
        val snap = userDoc().get().await()
        return if (snap.exists()) snapshotToSettings(snap) else UserSettings()
    }

    suspend fun updateUserSettings(settings: UserSettings) {
        userDoc().set(settingsToMap(settings)).await()
    }

    suspend fun addCustomProvider(name: String, colorHex: String) {
        val docRef = providersCol().document()
        val data = hashMapOf(
            "id" to docRef.id,
            "name" to name.trim(),
            "colorHex" to colorHex,
            "createdAt" to System.currentTimeMillis()
        )
        docRef.set(data).await()
    }

    suspend fun deleteCustomProvider(providerId: String) {
        providersCol().document(providerId).delete().await()
    }

    suspend fun createPlan(plan: PurchasePlan) {
        val planRef = plansCol().document()
        val now = System.currentTimeMillis()
        val persistedPlan = plan.copy(id = planRef.id, createdAt = now)

        val batch = db.batch()
        batch.set(planRef, planToMap(persistedPlan))

        val firstInst = persistedPlan.installments.firstOrNull()
        if (firstInst != null && firstInst.amountPaid > 0.0) {
            val txRef = transactionsCol().document()
            val tx = PaymentTransaction(
                id = txRef.id,
                planId = persistedPlan.id,
                planItemName = persistedPlan.itemName,
                providerName = persistedPlan.providerName,
                installmentIndex = firstInst.index,
                amount = firstInst.amountPaid,
                paymentMethod = "BNPL Initial Payment",
                notes = "First installment paid at purchase time",
                paidAtMillis = firstInst.paidAtMillis ?: now,
                isInitialPayment = true
            )
            batch.set(txRef, transactionToMap(tx))
        }

        batch.commit().await()
    }

    suspend fun recordPayment(
        plan: PurchasePlan,
        installmentIndex: Int,
        amount: Double,
        paymentMethod: String,
        notes: String,
        paidAtMillis: Long = System.currentTimeMillis()
    ) {
        val roundedAmount = CurrencyFormatter.roundToTwoDecimals(amount)
        if (roundedAmount <= 0.0) return

        val updatedInstallments = plan.installments.map { inst ->
            if (inst.index == installmentIndex) {
                val sumPaid = CurrencyFormatter.roundToTwoDecimals(inst.amountPaid + roundedAmount)
                val finalPaid = if (sumPaid >= inst.amountDue - 0.009) inst.amountDue else sumPaid
                inst.copy(
                    amountPaid = finalPaid,
                    paidAtMillis = paidAtMillis
                )
            } else {
                inst
            }
        }

        val planRef = plansCol().document(plan.id)
        val txRef = transactionsCol().document()
        val tx = PaymentTransaction(
            id = txRef.id,
            planId = plan.id,
            planItemName = plan.itemName,
            providerName = plan.providerName,
            installmentIndex = installmentIndex,
            amount = roundedAmount,
            paymentMethod = paymentMethod,
            notes = notes.trim(),
            paidAtMillis = paidAtMillis,
            isInitialPayment = false
        )

        val batch = db.batch()
        batch.update(planRef, "installments", updatedInstallments.map(::installmentToMap))
        batch.set(txRef, transactionToMap(tx))
        batch.commit().await()
    }

    suspend fun undoPaymentTransaction(
        transaction: PaymentTransaction,
        plan: PurchasePlan?
    ) {
        val batch = db.batch()
        if (plan != null) {
            val updatedInstallments = plan.installments.map { inst ->
                if (inst.index == transaction.installmentIndex) {
                    val reverted = CurrencyFormatter.roundToTwoDecimals(
                        (inst.amountPaid - transaction.amount).coerceAtLeast(0.0)
                    )
                    inst.copy(
                        amountPaid = reverted,
                        paidAtMillis = if (reverted <= 0.009) null else inst.paidAtMillis
                    )
                } else {
                    inst
                }
            }
            batch.update(
                plansCol().document(plan.id),
                "installments",
                updatedInstallments.map(::installmentToMap)
            )
        }
        batch.delete(transactionsCol().document(transaction.id))
        batch.commit().await()
    }

    suspend fun deletePlan(planId: String) {
        val txSnapshot = transactionsCol()
            .whereEqualTo("planId", planId)
            .get()
            .await()

        val batch = db.batch()
        for (doc in txSnapshot.documents) {
            batch.delete(doc.reference)
        }
        batch.delete(plansCol().document(planId))
        batch.commit().await()
    }

    private fun settingsToMap(settings: UserSettings): Map<String, Any> = hashMapOf(
        "userName" to settings.userName.ifBlank { "Fintech User" },
        "notificationsEnabled" to settings.notificationsEnabled,
        "notify7DaysBefore" to settings.notify7DaysBefore,
        "notify3DaysBefore" to settings.notify3DaysBefore,
        "notify1DayBefore" to settings.notify1DayBefore,
        "notifyOnDueDate" to settings.notifyOnDueDate,
        "notifyOverdue" to settings.notifyOverdue,
        "selectedTheme" to settings.selectedTheme.ifBlank { "LIGHT" },
        "updatedAt" to System.currentTimeMillis()
    )

    private fun snapshotToSettings(doc: DocumentSnapshot): UserSettings = UserSettings(
        userName = doc.getString("userName")?.ifBlank { "Fintech User" } ?: "Fintech User",
        notificationsEnabled = doc.getBoolean("notificationsEnabled") ?: true,
        notify7DaysBefore = doc.getBoolean("notify7DaysBefore") ?: true,
        notify3DaysBefore = doc.getBoolean("notify3DaysBefore") ?: true,
        notify1DayBefore = doc.getBoolean("notify1DayBefore") ?: true,
        notifyOnDueDate = doc.getBoolean("notifyOnDueDate") ?: true,
        notifyOverdue = doc.getBoolean("notifyOverdue") ?: true,
        selectedTheme = doc.getString("selectedTheme")?.ifBlank { "LIGHT" } ?: "LIGHT"
    )

    private fun installmentToMap(inst: Installment): Map<String, Any?> = hashMapOf(
        "index" to inst.index,
        "dueDateMillis" to inst.dueDateMillis,
        "amountDue" to inst.amountDue,
        "amountPaid" to inst.amountPaid,
        "paidAtMillis" to inst.paidAtMillis
    )

    private fun mapToInstallment(raw: Map<*, *>): Installment = Installment(
        index = (raw["index"] as? Number)?.toInt() ?: 1,
        dueDateMillis = (raw["dueDateMillis"] as? Number)?.toLong() ?: 0L,
        amountDue = (raw["amountDue"] as? Number)?.toDouble() ?: 0.0,
        amountPaid = (raw["amountPaid"] as? Number)?.toDouble() ?: 0.0,
        paidAtMillis = (raw["paidAtMillis"] as? Number)?.toLong()
    )

    private fun planToMap(plan: PurchasePlan): Map<String, Any> = hashMapOf(
        "id" to plan.id,
        "itemName" to plan.itemName,
        "category" to plan.category,
        "providerName" to plan.providerName,
        "providerColorHex" to plan.providerColorHex,
        "frequency" to plan.frequency.firestoreKey,
        "totalPrice" to plan.totalPrice,
        "totalInstallments" to plan.totalInstallments,
        "purchaseDateMillis" to plan.purchaseDateMillis,
        "createdAt" to plan.createdAt,
        "installments" to plan.installments.map(::installmentToMap)
    )

    private fun snapshotToPlan(doc: DocumentSnapshot): PurchasePlan? {
        val itemName = doc.getString("itemName") ?: return null
        val rawList = doc.get("installments") as? List<*> ?: emptyList<Any>()
        val installments = rawList.mapNotNull { item ->
            (item as? Map<*, *>)?.let(::mapToInstallment)
        }.sortedBy { it.index }

        return PurchasePlan(
            id = doc.id,
            itemName = itemName,
            category = doc.getString("category") ?: "Other",
            providerName = doc.getString("providerName") ?: "Koko",
            providerColorHex = doc.getString("providerColorHex") ?: "#C85A32",
            frequency = PaymentFrequency.fromKey(doc.getString("frequency")),
            totalPrice = doc.getDouble("totalPrice") ?: 0.0,
            totalInstallments = (doc.getLong("totalInstallments") ?: 3L).toInt(),
            purchaseDateMillis = doc.getLong("purchaseDateMillis") ?: 0L,
            createdAt = doc.getLong("createdAt") ?: 0L,
            installments = installments
        )
    }

    private fun transactionToMap(tx: PaymentTransaction): Map<String, Any> = hashMapOf(
        "id" to tx.id,
        "planId" to tx.planId,
        "planItemName" to tx.planItemName,
        "providerName" to tx.providerName,
        "installmentIndex" to tx.installmentIndex,
        "amount" to tx.amount,
        "paymentMethod" to tx.paymentMethod,
        "notes" to tx.notes,
        "paidAtMillis" to tx.paidAtMillis,
        "isInitialPayment" to tx.isInitialPayment
    )

    private fun snapshotToTransaction(doc: DocumentSnapshot): PaymentTransaction? {
        val planId = doc.getString("planId") ?: return null
        return PaymentTransaction(
            id = doc.id,
            planId = planId,
            planItemName = doc.getString("planItemName") ?: "",
            providerName = doc.getString("providerName") ?: "",
            installmentIndex = (doc.getLong("installmentIndex") ?: 1L).toInt(),
            amount = doc.getDouble("amount") ?: 0.0,
            paymentMethod = doc.getString("paymentMethod") ?: "",
            notes = doc.getString("notes") ?: "",
            paidAtMillis = doc.getLong("paidAtMillis") ?: 0L,
            isInitialPayment = doc.getBoolean("isInitialPayment") ?: false
        )
    }
}
