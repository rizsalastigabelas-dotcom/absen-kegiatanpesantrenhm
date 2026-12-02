package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.CustomFeature
import com.example.data.JadwalPiket
import com.example.data.LaporanKegiatan
import com.example.data.PesantrenRepository
import com.example.data.Santri
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.Ustadz
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class PesantrenViewModel(
  private val repository: PesantrenRepository,
  val currentUserId: String,
  val isBootstrappedKiai: Boolean,
) : ViewModel() {

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _profileReady = MutableStateFlow(false)

  init {
    viewModelScope.launch {
      repository.ensureUserProfile().onFailure { e ->
        _actionMessage.value = "Gagal menyiapkan profil: ${e.localizedMessage ?: "Terjadi kesalahan"}"
      }
      _profileReady.value = true
    }
  }

  private fun <T> Flow<T>.toUiStateFlow(
    tag: String,
    initial: UiState<T> = UiState.Loading,
  ): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $tag", rootError)
        emit(UiState.Error(rootError.message ?: "Gagal memuat $tag"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = initial,
      )

  val userProfileState: StateFlow<UiState<UserProfile?>> =
    _profileReady
      .flatMapLatest { ready ->
        if (!ready) flowOf(null) else repository.observeUserProfile(currentUserId)
      }
      .toUiStateFlow("profil")

  val appConfigState: StateFlow<UiState<AppConfig>> =
    _profileReady
      .flatMapLatest { ready ->
        if (!ready) flowOf(AppConfig()) else repository.observeAppConfig()
      }
      .toUiStateFlow("konfigurasi")

  val santriState: StateFlow<UiState<List<Santri>>> =
    _profileReady
      .flatMapLatest { ready ->
        if (!ready) flowOf(emptyList()) else repository.observeSantri()
      }
      .toUiStateFlow("data santri")

  val ustadzState: StateFlow<UiState<List<Ustadz>>> =
    _profileReady
      .flatMapLatest { ready ->
        if (!ready) flowOf(emptyList()) else repository.observeUstadz()
      }
      .toUiStateFlow("data ustadz")

  val jadwalPiketState: StateFlow<UiState<List<JadwalPiket>>> =
    _profileReady
      .flatMapLatest { ready ->
        if (!ready) flowOf(emptyList()) else repository.observeJadwalPiket()
      }
      .toUiStateFlow("jadwal piket")

  val customFeaturesState: StateFlow<UiState<List<CustomFeature>>> =
    _profileReady
      .flatMapLatest { ready ->
        if (!ready) flowOf(emptyList()) else repository.observeCustomFeatures()
      }
      .toUiStateFlow("fitur tambahan")

  val laporanState: StateFlow<UiState<List<LaporanKegiatan>>> =
    userProfileState
      .map { state ->
        when (state) {
          is UiState.Success -> {
            val profile = state.data
            if (profile == null) null
            else (profile.roleEnum == UserRole.KIAI || isBootstrappedKiai)
          }
          else -> null
        }
      }
      .filterNotNull()
      .distinctUntilChanged()
      .flatMapLatest { isKiai ->
        repository.observeLaporan(isKiai = isKiai, isBootstrapped = isBootstrappedKiai)
      }
      .toUiStateFlow("rekapan laporan")

  val allUsersState: StateFlow<UiState<List<UserProfile>>> =
    if (isBootstrappedKiai) {
      _profileReady
        .flatMapLatest { ready ->
          if (!ready) flowOf(emptyList()) else repository.observeAllUsersForKiai()
        }
        .toUiStateFlow("daftar pengurus")
    } else {
      MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList())).asStateFlow()
    }

  fun clearMessage() {
    _actionMessage.value = null
  }

  fun postMessage(msg: String) {
    _actionMessage.value = msg
  }

  private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = block()
      _isBusy.value = false
      result
        .onSuccess { _actionMessage.value = successMessage }
        .onFailure { e ->
          _actionMessage.value = e.localizedMessage ?: "Gagal menyimpan data ke server"
        }
    }
  }

  fun saveSantri(santri: Santri) =
    runMutation(
      if (santri.id.isBlank()) "Data santri berhasil ditambahkan" else "Data santri diperbarui"
    ) {
      repository.saveSantri(santri)
    }

  fun deleteSantri(id: String) =
    runMutation("Data santri dihapus") { repository.deleteSantri(id) }

  fun saveUstadz(ustadz: Ustadz) =
    runMutation(
      if (ustadz.id.isBlank()) "Data ustadz berhasil ditambahkan" else "Data ustadz diperbarui"
    ) {
      repository.saveUstadz(ustadz)
    }

  fun deleteUstadz(id: String) =
    runMutation("Data ustadz dihapus") { repository.deleteUstadz(id) }

  fun saveJadwalPiket(jadwal: JadwalPiket) =
    runMutation(
      if (jadwal.id.isBlank()) "Jadwal piket ditambahkan" else "Jadwal piket diperbarui"
    ) {
      repository.saveJadwalPiket(jadwal)
    }

  fun deleteJadwalPiket(id: String) =
    runMutation("Jadwal piket dihapus") { repository.deleteJadwalPiket(id) }

  fun submitLaporan(laporan: LaporanKegiatan, kiaiUids: List<String>, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.submitLaporan(laporan, kiaiUids)
      _isBusy.value = false
      result
        .onSuccess {
          _actionMessage.value = "Laporan tersimpan & tersinkronisasi online"
          onSuccess()
        }
        .onFailure { e ->
          _actionMessage.value = e.localizedMessage ?: "Gagal mengirim laporan"
        }
    }
  }

  fun updateLaporanStatusOlehPengurus(
    laporanId: String,
    statusBaru: String,
    catatanBaru: String,
    tanggalKembali: String?,
  ) =
    runMutation("Status laporan diperbarui") {
      repository.updateLaporanStatusOlehPengurus(laporanId, statusBaru, catatanBaru, tanggalKembali)
    }

  fun reviewLaporanOlehKiai(laporanId: String, ditinjau: Boolean, catatanKiai: String) =
    runMutation("Catatan Pengasuh tersimpan") {
      repository.reviewLaporanOlehKiai(laporanId, ditinjau, catatanKiai)
    }

  fun deleteLaporan(laporanId: String) =
    runMutation("Laporan dihapus") { repository.deleteLaporan(laporanId) }

  fun saveAppConfig(config: AppConfig) =
    runMutation("Pengaturan fitur aplikasi diperbarui") { repository.saveAppConfig(config) }

  fun saveCustomFeature(feature: CustomFeature) =
    runMutation(
      if (feature.id.isBlank()) "Fitur baru ditambahkan" else "Fitur diperbarui"
    ) {
      repository.saveCustomFeature(feature)
    }

  fun deleteCustomFeature(featureId: String) =
    runMutation("Fitur dihapus") { repository.deleteCustomFeature(featureId) }

  fun updateUserRoleAndStatus(
    targetUser: UserProfile,
    newRole: UserRole,
    active: Boolean,
    jabatan: String,
    currentConfig: AppConfig,
  ) =
    runMutation("Peran akun ${targetUser.displayName} diperbarui") {
      repository.updateUserRoleAndStatus(targetUser, newRole, active, jabatan, currentConfig)
    }

  fun updateOwnProfile(displayName: String, jabatan: String) =
    runMutation("Profil Anda diperbarui") { repository.updateOwnProfile(displayName, jabatan) }

  fun seedSampleMasterData() =
    runMutation("Data contoh Santri, Ustadz & Jadwal Piket berhasil dimuat") {
      repository.seedSampleMasterData()
    }

  private companion object {
    const val TAG = "PesantrenVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
