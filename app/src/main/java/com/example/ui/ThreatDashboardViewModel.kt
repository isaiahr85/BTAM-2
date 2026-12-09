package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreThreatRepository
import com.example.data.ThreatRepository
import com.example.model.CaseDossierRecord
import com.example.model.CaseStatus
import com.example.model.MitigationStatus
import com.example.model.OrchidlandSampleFactory
import com.example.model.SnaSignature
import com.example.model.TaskAgentArchetype
import com.example.model.ThreatRecord
import com.example.model.ThreatSector
import com.example.model.ThreatSeverity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ThreatUiState {
  data object Loading : ThreatUiState
  data class Success(val threats: List<ThreatRecord>) : ThreatUiState
  data class Error(val message: String, val isPermissionDenied: Boolean = false) : ThreatUiState
}

sealed interface CasesUiState {
  data object Loading : CasesUiState
  data class Success(val cases: List<CaseDossierRecord>) : CasesUiState
  data class Error(val message: String) : CasesUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ThreatDashboardViewModel(
  application: Application,
  private val repository: ThreatRepository,
) : AndroidViewModel(application) {

  constructor(application: Application) : this(application, FirestoreThreatRepository(application))

  private val activeUserId = MutableStateFlow<String?>(null)

  private val _selectedSector = MutableStateFlow(ThreatSector.PORTS)
  val selectedSector: StateFlow<ThreatSector> = _selectedSector.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  val threatsState: StateFlow<ThreatUiState> = activeUserId
    .flatMapLatest { uid ->
      if (uid.isNullOrBlank()) {
        flowOf<ThreatUiState>(ThreatUiState.Success(emptyList()))
      } else {
        repository.observeThreats(uid)
          .map<List<ThreatRecord>, ThreatUiState> { ThreatUiState.Success(it) }
          .catch { err ->
            val firestoreErr = unwrapFirestoreError(err)
            if (err is CancellationException && firestoreErr == null) throw err
            emit(
              ThreatUiState.Error(
                message = firestoreErr?.localizedMessage ?: err.localizedMessage ?: "Failed loading threat records",
                isPermissionDenied = firestoreErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED,
              ),
            )
          }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), ThreatUiState.Loading)

  val casesState: StateFlow<CasesUiState> = activeUserId
    .flatMapLatest { uid ->
      if (uid.isNullOrBlank()) {
        flowOf<CasesUiState>(CasesUiState.Success(emptyList()))
      } else {
        repository.observeCases(uid)
          .map<List<CaseDossierRecord>, CasesUiState> { CasesUiState.Success(it) }
          .catch { err ->
            val firestoreErr = unwrapFirestoreError(err)
            if (err is CancellationException && firestoreErr == null) throw err
            emit(
              CasesUiState.Error(
                firestoreErr?.localizedMessage ?: err.localizedMessage ?: "Failed loading case dossiers",
              ),
            )
          }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CasesUiState.Loading)

  fun setAuthenticatedUser(uid: String?) {
    if (activeUserId.value != uid) {
      activeUserId.value = uid
    }
  }

  fun selectSector(sector: ThreatSector) {
    _selectedSector.value = sector
  }

  fun clearMessage() {
    _actionMessage.value = null
  }

  fun createThreat(
    sector: ThreatSector,
    title: String,
    summary: String,
    severity: ThreatSeverity,
    agentArchetype: TaskAgentArchetype,
    snaSignature: SnaSignature,
    indicators: List<String>,
  ) {
    val uid = activeUserId.value ?: return
    if (title.trim().length < 3) {
      _actionMessage.value = "Title must be at least 3 characters."
      return
    }
    viewModelScope.launch {
      _isSaving.value = true
      val record = ThreatRecord(
        userId = uid,
        sector = sector.firestoreKey,
        title = title.trim(),
        summary = summary.trim().takeIf { it.isNotEmpty() },
        severity = severity.name,
        agentArchetype = agentArchetype.code,
        snaSignature = snaSignature.firestoreKey,
        indicators = indicators,
        mitigationStatus = MitigationStatus.OPEN.name,
      )
      repository.addThreat(record)
        .onSuccess { _actionMessage.value = "Logged threat in ${sector.label} sector." }
        .onFailure { _actionMessage.value = "Could not save threat: ${it.message}" }
      _isSaving.value = false
    }
  }

  fun loadSampleRecordForSector(sector: ThreatSector) {
    val uid = activeUserId.value ?: return
    viewModelScope.launch {
      _isSaving.value = true
      val sample = OrchidlandSampleFactory.sampleThreatForSector(sector, uid)
      repository.addThreat(sample)
        .onSuccess { _actionMessage.value = "Added sample record to ${sector.label}." }
        .onFailure { _actionMessage.value = "Could not add sample record: ${it.message}" }
      _isSaving.value = false
    }
  }

  fun advanceMitigationStatus(threat: ThreatRecord) {
    val next = when (threat.statusEnum()) {
      MitigationStatus.OPEN -> MitigationStatus.CONTAINED
      MitigationStatus.CONTAINED -> MitigationStatus.MITIGATED
      MitigationStatus.MITIGATED -> return
    }
    viewModelScope.launch {
      repository.updateMitigationStatus(threat.id, next)
        .onSuccess { _actionMessage.value = "Status updated to ${next.label}." }
        .onFailure { _actionMessage.value = "Update blocked: ${it.message}" }
    }
  }

  fun deleteThreat(threatId: String) {
    viewModelScope.launch {
      repository.deleteThreat(threatId)
        .onSuccess { _actionMessage.value = "Threat record deleted." }
        .onFailure { _actionMessage.value = "Delete failed: ${it.message}" }
    }
  }

  fun createCaseDossier(
    caseNumber: String,
    title: String,
    sector: ThreatSector,
    latitude: Double,
    longitude: Double,
    notes: String,
  ) {
    val uid = activeUserId.value ?: return
    if (title.trim().length < 3 || caseNumber.trim().length < 3) {
      _actionMessage.value = "Case number and title require at least 3 characters."
      return
    }
    viewModelScope.launch {
      _isSaving.value = true
      val dossier = CaseDossierRecord(
        userId = uid,
        caseNumber = caseNumber.trim(),
        title = title.trim(),
        sector = sector.firestoreKey,
        status = CaseStatus.OPEN.name,
        latitude = latitude,
        longitude = longitude,
        notes = notes.trim().takeIf { it.isNotEmpty() },
      )
      repository.addCase(dossier)
        .onSuccess { _actionMessage.value = "Case $caseNumber filed to Casebook." }
        .onFailure { _actionMessage.value = "Could not create case: ${it.message}" }
      _isSaving.value = false
    }
  }

  fun advanceCaseStatus(dossier: CaseDossierRecord) {
    val next = when (dossier.statusEnum()) {
      CaseStatus.OPEN -> CaseStatus.CORROBORATED
      CaseStatus.CORROBORATED -> CaseStatus.ARCHIVED
      CaseStatus.ARCHIVED -> return
    }
    viewModelScope.launch {
      repository.updateCaseStatus(dossier.id, next)
        .onSuccess { _actionMessage.value = "Case updated to ${next.label}." }
        .onFailure { _actionMessage.value = "Case update blocked: ${it.message}" }
    }
  }

  fun deleteCase(caseId: String) {
    viewModelScope.launch {
      repository.deleteCase(caseId)
        .onSuccess { _actionMessage.value = "Case removed." }
        .onFailure { _actionMessage.value = "Could not delete case: ${it.message}" }
    }
  }

  private fun unwrapFirestoreError(err: Throwable): FirebaseFirestoreException? {
    var cursor: Throwable? = err
    while (cursor != null) {
      if (cursor is FirebaseFirestoreException) return cursor
      cursor = cursor.cause
    }
    return null
  }

  companion object {
    fun factory(application: Application): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
          return ThreatDashboardViewModel(application) as T
        }
      }
  }
}
