package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PesantrenRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUser(): FirebaseUser =
    auth.currentUser
      ?: throw IllegalStateException("Harus login dengan akun Google terlebih dahulu.")

  private fun requireUserId(): String = requireUser().uid

  fun isBootstrappedKiai(user: FirebaseUser? = auth.currentUser): Boolean =
    user?.email.equals(PondokConstants.BOOTSTRAPPED_KIAI_EMAIL, ignoreCase = true) &&
      user?.isEmailVerified == true

  private fun <T> Flow<T>.handleFirestoreStreamErrors(
    operationType: OperationType,
    path: String,
    expectedUid: String,
  ): Flow<T> =
    catch { error ->
      val firestoreError =
        generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val exceptionToLog = firestoreError ?: (error as? Exception)
      if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
        handleFirestoreError(exceptionToLog, operationType, path)
      }
      throw error
    }

  suspend fun ensureUserProfile(): Result<UserProfile> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Belum login"))
    val uid = user.uid
    val path = "users/$uid"
    return try {
      val docRef = db.collection("users").document(uid)
      val snap = docRef.get().await()
      if (snap.exists()) {
        val existing =
          snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: UserProfile(id = uid, userId = uid)
        if (isBootstrappedKiai(user) && existing.role != UserRole.KIAI.key) {
          docRef.update(mapOf("role" to UserRole.KIAI.key, "updatedAt" to FieldValue.serverTimestamp())).await()
          Result.success(existing.copy(role = UserRole.KIAI.key))
        } else {
          Result.success(existing)
        }
      } else {
        val isKiai = isBootstrappedKiai(user)
        val role = if (isKiai) UserRole.KIAI.key else UserRole.PENGURUS.key
        val defaultName =
          user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Pengguna"
        val jabatan = if (isKiai) "Pengasuh Pondok" else "Pengurus Pondok"
        val payload =
          mapOf(
            "userId" to uid,
            "pondokId" to PondokConstants.PONDOK_ID,
            "displayName" to defaultName.take(100),
            "email" to (user.email ?: "").take(150),
            "role" to role,
            "jabatan" to jabatan,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
        if (isKiai) {
          ensureAppConfigExists(uid)
        }
        Result.success(
          UserProfile(
            id = uid,
            userId = uid,
            displayName = defaultName,
            email = user.email ?: "",
            role = role,
            jabatan = jabatan,
            active = true,
          )
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  private suspend fun ensureAppConfigExists(kiaiUid: String) {
    val docRef = db.collection("app_config").document("main")
    val snap = docRef.get().await()
    if (!snap.exists()) {
      docRef
        .set(
          mapOf(
            "pondokId" to PondokConstants.PONDOK_ID,
            "namaPondok" to PondokConstants.NAMA_PONDOK,
            "tahunPelajaran" to PondokConstants.TAHUN_PELAJARAN,
            "absenUstadzEnabled" to true,
            "rondaEnabled" to true,
            "kontrolMalamEnabled" to true,
            "izinSantriEnabled" to true,
            "pelanggaranEnabled" to true,
            "kiaiUids" to listOf(kiaiUid),
            "updatedBy" to kiaiUid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    }
  }

  fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snap ->
          snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .handleFirestoreStreamErrors(OperationType.GET, path, currentUid)
    )
  }

  fun observeAllUsersForKiai(): Flow<List<UserProfile>> = flow {
    val currentUid = requireUserId()
    val path = "users"
    emitAll(
      db.collection(path)
        .whereEqualTo("pondokId", PondokConstants.PONDOK_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.displayName }
        }
        .handleFirestoreStreamErrors(OperationType.LIST, path, currentUid)
    )
  }

  fun observeAppConfig(): Flow<AppConfig> = flow {
    val currentUid = requireUserId()
    val path = "app_config/main"
    emitAll(
      db.collection("app_config")
        .document("main")
        .snapshots()
        .map { snap ->
          snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: AppConfig()
        }
        .handleFirestoreStreamErrors(OperationType.GET, path, currentUid)
    )
  }

  fun observeSantri(): Flow<List<Santri>> = flow {
    val currentUid = requireUserId()
    val path = "santri"
    emitAll(
      db.collection(path)
        .whereEqualTo("pondokId", PondokConstants.PONDOK_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(Santri::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.nama }
        }
        .handleFirestoreStreamErrors(OperationType.LIST, path, currentUid)
    )
  }

  fun observeUstadz(): Flow<List<Ustadz>> = flow {
    val currentUid = requireUserId()
    val path = "ustadz"
    emitAll(
      db.collection(path)
        .whereEqualTo("pondokId", PondokConstants.PONDOK_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(Ustadz::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.nama }
        }
        .handleFirestoreStreamErrors(OperationType.LIST, path, currentUid)
    )
  }

  fun observeJadwalPiket(): Flow<List<JadwalPiket>> = flow {
    val currentUid = requireUserId()
    val path = "jadwal_piket"
    emitAll(
      db.collection(path)
        .whereEqualTo("pondokId", PondokConstants.PONDOK_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(JadwalPiket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.hari }
        }
        .handleFirestoreStreamErrors(OperationType.LIST, path, currentUid)
    )
  }

  fun observeCustomFeatures(): Flow<List<CustomFeature>> = flow {
    val currentUid = requireUserId()
    val path = "custom_features"
    emitAll(
      db.collection(path)
        .whereEqualTo("pondokId", PondokConstants.PONDOK_ID)
        .snapshots()
        .map { snap ->
          snap.toObjects(CustomFeature::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.urutan }
        }
        .handleFirestoreStreamErrors(OperationType.LIST, path, currentUid)
    )
  }

  fun observeLaporan(isKiai: Boolean, isBootstrapped: Boolean): Flow<List<LaporanKegiatan>> = flow {
    val currentUid = requireUserId()
    val path = "laporan_kegiatan"
    val query =
      when {
        isKiai && isBootstrapped ->
          db.collection(path).whereEqualTo("pondokId", PondokConstants.PONDOK_ID)
        isKiai -> db.collection(path).whereArrayContains("kiaiUids", currentUid)
        else -> db.collection(path).whereEqualTo("pengurusId", currentUid)
      }
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap.toObjects(
              LaporanKegiatan::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamErrors(OperationType.LIST, path, currentUid)
    )
  }

  suspend fun saveSantri(santri: Santri): Result<Unit> {
    var path = "santri"
    return try {
      val uid = requireUserId()
      require(santri.nama.isNotBlank()) { "Nama santri wajib diisi" }
      require(santri.kelasMadrasah.isNotBlank()) { "Kelas madrasah wajib diisi" }
      require(santri.kelasFormal.isNotBlank()) { "Kelas formal wajib diisi" }
      require(santri.kamar.isNotBlank()) { "Asrama/kamar wajib diisi" }
      if (santri.id.isBlank()) {
        val docRef = db.collection("santri").document()
        path = docRef.path
        docRef.set(santri.toCreateMap(uid)).await()
      } else {
        val docRef = db.collection("santri").document(santri.id)
        path = docRef.path
        val updates =
          mutableMapOf<String, Any>(
            "nama" to santri.nama.trim().take(100),
            "gender" to if (santri.gender == "Putri") "Putri" else "Putra",
            "kelasMadrasah" to santri.kelasMadrasah.trim().take(60),
            "kelasFormal" to santri.kelasFormal.trim().take(60),
            "kamar" to santri.kamar.trim().take(60),
            "active" to santri.active,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        santri.nis?.trim()?.take(40)?.let { updates["nis"] = it }
        santri.hariPiket?.trim()?.take(40)?.let { updates["hariPiket"] = it }
        santri.namaWali?.trim()?.take(100)?.let { updates["namaWali"] = it }
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteSantri(santriId: String): Result<Unit> {
    val path = "santri/$santriId"
    return try {
      requireUserId()
      require(santriId.isNotBlank())
      db.collection("santri").document(santriId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun saveUstadz(ustadz: Ustadz): Result<Unit> {
    var path = "ustadz"
    return try {
      val uid = requireUserId()
      require(ustadz.nama.isNotBlank()) { "Nama ustadz wajib diisi" }
      require(ustadz.mapelMadin.isNotBlank()) { "Kitab / mapel madin wajib diisi" }
      require(ustadz.kelasAjar.isNotBlank()) { "Kelas ajar wajib diisi" }
      if (ustadz.id.isBlank()) {
        val docRef = db.collection("ustadz").document()
        path = docRef.path
        docRef.set(ustadz.toCreateMap(uid)).await()
      } else {
        val docRef = db.collection("ustadz").document(ustadz.id)
        path = docRef.path
        val updates =
          mutableMapOf<String, Any>(
            "nama" to ustadz.nama.trim().take(100),
            "mapelMadin" to ustadz.mapelMadin.trim().take(100),
            "kelasAjar" to ustadz.kelasAjar.trim().take(80),
            "active" to ustadz.active,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ustadz.jadwalHari?.trim()?.take(60)?.let { updates["jadwalHari"] = it }
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteUstadz(ustadzId: String): Result<Unit> {
    val path = "ustadz/$ustadzId"
    return try {
      requireUserId()
      require(ustadzId.isNotBlank())
      db.collection("ustadz").document(ustadzId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun saveJadwalPiket(jadwal: JadwalPiket): Result<Unit> {
    var path = "jadwal_piket"
    return try {
      val uid = requireUserId()
      require(jadwal.hari.isNotBlank()) { "Hari piket wajib diisi" }
      require(jadwal.namaPos.isNotBlank()) { "Pos jaga wajib diisi" }
      require(jadwal.koordinator.isNotBlank()) { "Koordinator wajib diisi" }
      if (jadwal.id.isBlank()) {
        val docRef = db.collection("jadwal_piket").document()
        path = docRef.path
        docRef.set(jadwal.toCreateMap(uid)).await()
      } else {
        val docRef = db.collection("jadwal_piket").document(jadwal.id)
        path = docRef.path
        docRef
          .update(
            mapOf(
              "hari" to jadwal.hari.trim().take(40),
              "namaPos" to jadwal.namaPos.trim().take(80),
              "jamShift" to jadwal.jamShift.trim().take(40),
              "koordinator" to jadwal.koordinator.trim().take(100),
              "petugasNames" to
                jadwal.petugasNames.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(20),
              "active" to jadwal.active,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteJadwalPiket(jadwalId: String): Result<Unit> {
    val path = "jadwal_piket/$jadwalId"
    return try {
      requireUserId()
      require(jadwalId.isNotBlank())
      db.collection("jadwal_piket").document(jadwalId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun submitLaporan(laporan: LaporanKegiatan, activeKiaiUids: List<String>): Result<Unit> {
    var path = "laporan_kegiatan"
    return try {
      val uid = requireUserId()
      require(laporan.targetNama.isNotBlank()) { "Subjek laporan wajib diisi" }
      require(laporan.statusUtama.isNotBlank()) { "Status laporan wajib diisi" }
      val docRef = db.collection("laporan_kegiatan").document()
      path = docRef.path
      docRef.set(laporan.toCreateMap(uid, activeKiaiUids)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateLaporanStatusOlehPengurus(
    laporanId: String,
    statusBaru: String,
    catatanBaru: String,
    tanggalKembali: String?,
  ): Result<Unit> {
    val path = "laporan_kegiatan/$laporanId"
    return try {
      requireUserId()
      require(laporanId.isNotBlank())
      val updates =
        mutableMapOf<String, Any>(
          "statusUtama" to statusBaru.trim().take(60),
          "catatan" to catatanBaru.trim().take(1000),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      tanggalKembali?.trim()?.take(40)?.let { updates["tanggalKembali"] = it }
      db.collection("laporan_kegiatan").document(laporanId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun reviewLaporanOlehKiai(
    laporanId: String,
    ditinjau: Boolean,
    catatanKiai: String,
  ): Result<Unit> {
    val path = "laporan_kegiatan/$laporanId"
    return try {
      requireUserId()
      require(laporanId.isNotBlank())
      val updates =
        mutableMapOf<String, Any>(
          "ditinjauKiai" to ditinjau,
          "catatanKiai" to catatanKiai.trim().take(500),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("laporan_kegiatan").document(laporanId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteLaporan(laporanId: String): Result<Unit> {
    val path = "laporan_kegiatan/$laporanId"
    return try {
      requireUserId()
      require(laporanId.isNotBlank())
      db.collection("laporan_kegiatan").document(laporanId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
    val path = "app_config/main"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("app_config").document("main")
      val snap = docRef.get().await()
      if (!snap.exists()) {
        docRef
          .set(
            mapOf(
              "pondokId" to PondokConstants.PONDOK_ID,
              "namaPondok" to config.namaPondok.trim().take(120),
              "tahunPelajaran" to config.tahunPelajaran.trim().take(30),
              "absenUstadzEnabled" to config.absenUstadzEnabled,
              "rondaEnabled" to config.rondaEnabled,
              "kontrolMalamEnabled" to config.kontrolMalamEnabled,
              "izinSantriEnabled" to config.izinSantriEnabled,
              "pelanggaranEnabled" to config.pelanggaranEnabled,
              "kiaiUids" to config.kiaiUids.ifEmpty { listOf(uid) }.distinct().take(5),
              "updatedBy" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "namaPondok" to config.namaPondok.trim().take(120),
              "tahunPelajaran" to config.tahunPelajaran.trim().take(30),
              "absenUstadzEnabled" to config.absenUstadzEnabled,
              "rondaEnabled" to config.rondaEnabled,
              "kontrolMalamEnabled" to config.kontrolMalamEnabled,
              "izinSantriEnabled" to config.izinSantriEnabled,
              "pelanggaranEnabled" to config.pelanggaranEnabled,
              "kiaiUids" to config.kiaiUids.ifEmpty { listOf(uid) }.distinct().take(5),
              "updatedBy" to uid,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun saveCustomFeature(feature: CustomFeature): Result<Unit> {
    var path = "custom_features"
    return try {
      val uid = requireUserId()
      require(feature.judul.isNotBlank()) { "Judul fitur wajib diisi" }
      if (feature.id.isBlank()) {
        val docRef = db.collection("custom_features").document()
        path = docRef.path
        docRef.set(feature.toCreateMap(uid)).await()
      } else {
        val docRef = db.collection("custom_features").document(feature.id)
        path = docRef.path
        val updates =
          mutableMapOf<String, Any>(
            "judul" to feature.judul.trim().take(80),
            "kategori" to feature.kategori.trim().take(40),
            "butuhFoto" to feature.butuhFoto,
            "butuhPilihSantri" to feature.butuhPilihSantri,
            "checklistItems" to
              feature.checklistItems.map { it.trim().take(100) }.filter { it.isNotEmpty() }.take(15),
            "active" to feature.active,
            "urutan" to feature.urutan.coerceIn(0L, 1000L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        feature.deskripsi?.trim()?.take(250)?.let { updates["deskripsi"] = it }
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteCustomFeature(featureId: String): Result<Unit> {
    val path = "custom_features/$featureId"
    return try {
      requireUserId()
      require(featureId.isNotBlank())
      db.collection("custom_features").document(featureId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserRoleAndStatus(
    targetUser: UserProfile,
    newRole: UserRole,
    active: Boolean,
    jabatan: String,
    currentConfig: AppConfig,
  ): Result<Unit> {
    val uid = targetUser.userId.ifBlank { targetUser.id }
    val path = "users/$uid"
    return try {
      val adminUid = requireUserId()
      require(uid.isNotBlank())
      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "role" to newRole.key,
            "active" to active,
            "jabatan" to jabatan.trim().ifEmpty { newRole.label }.take(80),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      if (newRole == UserRole.KIAI) {
        db.collection("admins")
          .document(uid)
          .set(
            mapOf(
              "userId" to uid,
              "email" to targetUser.email.take(150),
              "grantedBy" to adminUid,
              "createdAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        val updatedKiaiUids = (currentConfig.kiaiUids + uid).distinct().take(5)
        saveAppConfig(currentConfig.copy(kiaiUids = updatedKiaiUids))
      } else {
        db.collection("admins").document(uid).delete().await()
        val updatedKiaiUids = currentConfig.kiaiUids.filter { it != uid }
        saveAppConfig(currentConfig.copy(kiaiUids = updatedKiaiUids))
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateOwnProfile(displayName: String, jabatan: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
    val path = "users/$uid"
    return try {
      require(displayName.isNotBlank()) { "Nama tidak boleh kosong" }
      require(jabatan.isNotBlank()) { "Jabatan tidak boleh kosong" }
      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "displayName" to displayName.trim().take(100),
            "jabatan" to jabatan.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun seedSampleMasterData(): Result<Unit> {
    return try {
      val uid = requireUserId()
      val batch = db.batch()

      val sampleSantri =
        listOf(
          Santri(
            nama = "Ahmad Zainul Arifin",
            nis = "HM-2601",
            gender = "Putra",
            kelasMadrasah = "Wustho 2",
            kelasFormal = "MTs VIII A",
            kamar = "Asrama Al-Ghazali 01",
            hariPiket = "Malam Senin",
            namaWali = "H. Musthofa",
          ),
          Santri(
            nama = "Muhammad Fajar Shodiq",
            nis = "HM-2602",
            gender = "Putra",
            kelasMadrasah = "Ulya 1",
            kelasFormal = "MA X IPA",
            kamar = "Asrama As-Syafi'i 03",
            hariPiket = "Malam Selasa",
            namaWali = "Bpk. Shodiq",
          ),
          Santri(
            nama = "Siti Aisyah Nuraini",
            nis = "HM-2603",
            gender = "Putri",
            kelasMadrasah = "Wustho 1",
            kelasFormal = "MTs VII B",
            kamar = "Komplek Khadijah 02",
            hariPiket = "Malam Rabu",
            namaWali = "Ibu Aminah",
          ),
          Santri(
            nama = "Fatimatuz Zahro",
            nis = "HM-2604",
            gender = "Putri",
            kelasMadrasah = "Ulya 2",
            kelasFormal = "MA XI IPS",
            kamar = "Komplek Aisyah 01",
            hariPiket = "Malam Kamis",
            namaWali = "H. Ridwan",
          ),
        )
      sampleSantri.forEach { s ->
        val ref = db.collection("santri").document()
        batch.set(ref, s.toCreateMap(uid))
      }

      val sampleUstadz =
        listOf(
          Ustadz(
            nama = "Ust. Abdurrahman, S.Pd.I",
            mapelMadin = "Fathul Qorib (Fiqih)",
            kelasAjar = "Wustho 2",
            jadwalHari = "Sabtu - Selasa",
          ),
          Ustadz(
            nama = "Ust. H. Syafi'i Ma'arif",
            mapelMadin = "Alfiyah Ibnu Malik",
            kelasAjar = "Ulya 1 & 2",
            jadwalHari = "Rabu - Ahad",
          ),
          Ustadz(
            nama = "Ustzh. Halimatus Sa'diyah",
            mapelMadin = "Ta'lim Muta'allim",
            kelasAjar = "Wustho 1 Putri",
            jadwalHari = "Sabtu - Kamis",
          ),
        )
      sampleUstadz.forEach { u ->
        val ref = db.collection("ustadz").document()
        batch.set(ref, u.toCreateMap(uid))
      }

      val samplePiket =
        listOf(
          JadwalPiket(
            hari = "Malam Senin",
            namaPos = "Gerbang Utama & Komplek Masjid",
            jamShift = "22:00 - 04:00",
            koordinator = "Ahmad Zainul Arifin",
            petugasNames = listOf("Ahmad Zainul Arifin", "Muhammad Rizky", "Abdul Karim"),
          ),
          JadwalPiket(
            hari = "Malam Selasa",
            namaPos = "Gerbang Putri & Asrama Barat",
            jamShift = "22:00 - 04:00",
            koordinator = "Muhammad Fajar Shodiq",
            petugasNames = listOf("Muhammad Fajar Shodiq", "Hasan Basri"),
          ),
        )
      samplePiket.forEach { j ->
        val ref = db.collection("jadwal_piket").document()
        batch.set(ref, j.toCreateMap(uid))
      }

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "seed_master_data")
      Result.failure(e)
    }
  }
}
