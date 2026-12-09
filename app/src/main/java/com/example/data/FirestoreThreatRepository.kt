package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CaseDossierRecord
import com.example.model.CaseStatus
import com.example.model.MitigationStatus
import com.example.model.ThreatRecord
import com.example.model.ThreatSector
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

interface ThreatRepository {
  fun observeThreats(userId: String): Flow<List<ThreatRecord>>
  fun observeCases(userId: String): Flow<List<CaseDossierRecord>>
  suspend fun addThreat(record: ThreatRecord): Result<String>
  suspend fun updateThreat(record: ThreatRecord): Result<Unit>
  suspend fun updateMitigationStatus(threatId: String, status: MitigationStatus): Result<Unit>
  suspend fun deleteThreat(threatId: String): Result<Unit>
  suspend fun addCase(dossier: CaseDossierRecord): Result<String>
  suspend fun updateCaseStatus(caseId: String, status: CaseStatus): Result<Unit>
  suspend fun deleteCase(caseId: String): Result<Unit>
}

class FirestoreThreatRepository(context: Context) : ThreatRepository {
  private val appContext = context.applicationContext
  private val db: FirebaseFirestore by lazy {
    val dbId = appContext.getString(R.string.firestore_database_id)
    FirebaseFirestore.getInstance(dbId)
  }

  private fun requireUserId(): String =
    FirebaseAuth.getInstance().currentUser?.uid
      ?: error("Authenticated user required for Firestore access")

  private fun threatsCol(userId: String) =
    db.collection("users").document(userId).collection("threats")

  private fun casesCol(userId: String) =
    db.collection("users").document(userId).collection("cases")

  override fun observeThreats(userId: String): Flow<List<ThreatRecord>> {
    return threatsCol(userId)
      .orderBy("updatedAt", Query.Direction.DESCENDING)
      .snapshots()
      .map { snapshot ->
        snapshot.documents.mapNotNull { doc ->
          doc.toThreatRecordOrNull()
        }
      }
  }

  override fun observeCases(userId: String): Flow<List<CaseDossierRecord>> {
    return casesCol(userId)
      .orderBy("updatedAt", Query.Direction.DESCENDING)
      .snapshots()
      .map { snapshot ->
        snapshot.documents.mapNotNull { doc ->
          doc.toCaseDossierOrNull()
        }
      }
  }

  override suspend fun addThreat(record: ThreatRecord): Result<String> {
    val uid = requireUserId()
    val docId = record.id.takeIf { it.isNotBlank() && isValidDocId(it) } ?: "thr-${UUID.randomUUID().toString().take(12)}"
    val path = "users/$uid/threats/$docId"
    return try {
      threatsCol(uid).document(docId).set(record.toCreateMap(uid)).await()
      Result.success(docId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.CREATE, path) }
      Result.failure(e)
    }
  }

  override suspend fun updateThreat(record: ThreatRecord): Result<Unit> {
    val uid = requireUserId()
    val docId = record.id
    val path = "users/$uid/threats/$docId"
    return try {
      threatsCol(uid).document(docId).update(record.toUpdateMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
      Result.failure(e)
    }
  }

  override suspend fun updateMitigationStatus(
    threatId: String,
    status: MitigationStatus,
  ): Result<Unit> {
    val uid = requireUserId()
    val path = "users/$uid/threats/$threatId"
    return try {
      threatsCol(uid).document(threatId).update(
        mapOf(
          "mitigationStatus" to status.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
      Result.failure(e)
    }
  }

  override suspend fun deleteThreat(threatId: String): Result<Unit> {
    val uid = requireUserId()
    val path = "users/$uid/threats/$threatId"
    return try {
      threatsCol(uid).document(threatId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.DELETE, path) }
      Result.failure(e)
    }
  }

  override suspend fun addCase(dossier: CaseDossierRecord): Result<String> {
    val uid = requireUserId()
    val docId = dossier.id.takeIf { it.isNotBlank() && isValidDocId(it) } ?: "case-${UUID.randomUUID().toString().take(12)}"
    val path = "users/$uid/cases/$docId"
    return try {
      casesCol(uid).document(docId).set(dossier.toCreateMap(uid)).await()
      Result.success(docId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.CREATE, path) }
      Result.failure(e)
    }
  }

  override suspend fun updateCaseStatus(caseId: String, status: CaseStatus): Result<Unit> {
    val uid = requireUserId()
    val path = "users/$uid/cases/$caseId"
    return try {
      casesCol(uid).document(caseId).update(
        mapOf(
          "status" to status.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
      Result.failure(e)
    }
  }

  override suspend fun deleteCase(caseId: String): Result<Unit> {
    val uid = requireUserId()
    val path = "users/$uid/cases/$caseId"
    return try {
      casesCol(uid).document(caseId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.DELETE, path) }
      Result.failure(e)
    }
  }

  private fun isValidDocId(id: String): Boolean =
    id.length in 1..128 && id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))

  private fun DocumentSnapshot.toThreatRecordOrNull(): ThreatRecord? {
    val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
    val rawIndicators = (data["indicators"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
    return ThreatRecord(
      id = id,
      userId = data["userId"] as? String ?: "",
      sector = data["sector"] as? String ?: ThreatSector.CYBER.firestoreKey,
      title = data["title"] as? String ?: return null,
      summary = data["summary"] as? String,
      severity = data["severity"] as? String ?: "INFO",
      agentArchetype = data["agentArchetype"] as? String ?: "HYBRID",
      snaSignature = data["snaSignature"] as? String ?: "LOW_DEGREE_HIGH_BETWEENNESS",
      indicators = rawIndicators,
      mitigationStatus = data["mitigationStatus"] as? String ?: "OPEN",
      createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    )
  }

  private fun DocumentSnapshot.toCaseDossierOrNull(): CaseDossierRecord? {
    val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
    return CaseDossierRecord(
      id = id,
      userId = data["userId"] as? String ?: "",
      caseNumber = data["caseNumber"] as? String ?: return null,
      title = data["title"] as? String ?: return null,
      sector = data["sector"] as? String ?: ThreatSector.GOVERNANCE.firestoreKey,
      status = data["status"] as? String ?: "OPEN",
      latitude = (data["latitude"] as? Number)?.toDouble() ?: 19.5519,
      longitude = (data["longitude"] as? Number)?.toDouble() ?: -155.0131,
      notes = data["notes"] as? String,
      createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    )
  }
}
