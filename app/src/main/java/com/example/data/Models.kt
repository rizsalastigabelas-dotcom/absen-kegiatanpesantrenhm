package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

object PondokConstants {
  const val PONDOK_ID = "hidayatul_mutaallimin"
  const val NAMA_PONDOK = "Pondok Pesantren Hidayatul Mutaallimin"
  const val TAHUN_PELAJARAN = "2026/2027"
  const val BOOTSTRAPPED_KIAI_EMAIL = "rizsalastigabelas@gmail.com"
}

enum class UserRole(val key: String, val label: String) {
  KIAI("kiai", "Kiai / Pengasuh"),
  PENGURUS("pengurus", "Pengurus Pondok");

  companion object {
    fun fromKey(raw: String?): UserRole =
      entries.firstOrNull { it.key == raw } ?: PENGURUS
  }
}

enum class JenisLaporan(val key: String, val label: String) {
  ABSEN_USTADZ("absen_ustadz", "Absen Ustadz / Guru Madin"),
  RONDA_MALAM("ronda_malam", "Ronda / Piket Jaga Malam"),
  KONTROL_MALAM("kontrol_malam", "Kontrol Malam"),
  IZIN_PULANG("izin_pulang", "Santri Izin Pulang"),
  PULANG_SAKIT("pulang_sakit", "Santri Pulang Sakit"),
  SAKIT_PONDOK("sakit_pondok", "Santri Sakit di Pondok"),
  PELANGGARAN("pelanggaran", "Pelanggaran Santri"),
  KUSTOM("kustom", "Kegiatan Tambahan");

  companion object {
    fun fromKey(raw: String?): JenisLaporan =
      entries.firstOrNull { it.key == raw } ?: KUSTOM
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val pondokId: String = PondokConstants.PONDOK_ID,
  val displayName: String = "",
  val email: String = "",
  val role: String = UserRole.PENGURUS.key,
  val jabatan: String = "Pengurus Pondok",
  val active: Boolean = true,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  val roleEnum: UserRole
    get() = UserRole.fromKey(role)
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
  @DocumentId val id: String = "",
  val pondokId: String = PondokConstants.PONDOK_ID,
  val namaPondok: String = PondokConstants.NAMA_PONDOK,
  val tahunPelajaran: String = PondokConstants.TAHUN_PELAJARAN,
  val absenUstadzEnabled: Boolean = true,
  val rondaEnabled: Boolean = true,
  val kontrolMalamEnabled: Boolean = true,
  val izinSantriEnabled: Boolean = true,
  val pelanggaranEnabled: Boolean = true,
  val kiaiUids: List<String> = emptyList(),
  val updatedBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Santri(
  @DocumentId val id: String = "",
  val pondokId: String = PondokConstants.PONDOK_ID,
  val nama: String = "",
  val nis: String? = null,
  val gender: String = "Putra",
  val kelasMadrasah: String = "",
  val kelasFormal: String = "",
  val kamar: String = "",
  val hariPiket: String? = null,
  val namaWali: String? = null,
  val active: Boolean = true,
  val createdBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(creatorUid: String): Map<String, Any> {
    val raw =
      mapOf(
        "pondokId" to PondokConstants.PONDOK_ID,
        "nama" to nama.trim().take(100),
        "nis" to nis?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
        "gender" to if (gender == "Putri") "Putri" else "Putra",
        "kelasMadrasah" to kelasMadrasah.trim().take(60),
        "kelasFormal" to kelasFormal.trim().take(60),
        "kamar" to kamar.trim().take(60),
        "hariPiket" to hariPiket?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
        "namaWali" to namaWali?.trim()?.takeIf { it.isNotEmpty() }?.take(100),
        "active" to active,
        "createdBy" to creatorUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    @Suppress("UNCHECKED_CAST")
    return raw.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Ustadz(
  @DocumentId val id: String = "",
  val pondokId: String = PondokConstants.PONDOK_ID,
  val nama: String = "",
  val mapelMadin: String = "",
  val kelasAjar: String = "",
  val jadwalHari: String? = null,
  val active: Boolean = true,
  val createdBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(creatorUid: String): Map<String, Any> {
    val raw =
      mapOf(
        "pondokId" to PondokConstants.PONDOK_ID,
        "nama" to nama.trim().take(100),
        "mapelMadin" to mapelMadin.trim().take(100),
        "kelasAjar" to kelasAjar.trim().take(80),
        "jadwalHari" to jadwalHari?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
        "active" to active,
        "createdBy" to creatorUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    @Suppress("UNCHECKED_CAST")
    return raw.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class JadwalPiket(
  @DocumentId val id: String = "",
  val pondokId: String = PondokConstants.PONDOK_ID,
  val hari: String = "",
  val namaPos: String = "",
  val jamShift: String = "22:00 - 04:00",
  val koordinator: String = "",
  val petugasNames: List<String> = emptyList(),
  val active: Boolean = true,
  val createdBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(creatorUid: String): Map<String, Any> =
    mapOf(
      "pondokId" to PondokConstants.PONDOK_ID,
      "hari" to hari.trim().take(40),
      "namaPos" to namaPos.trim().take(80),
      "jamShift" to jamShift.trim().take(40),
      "koordinator" to koordinator.trim().take(100),
      "petugasNames" to petugasNames.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(20),
      "active" to active,
      "createdBy" to creatorUid,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class CustomFeature(
  @DocumentId val id: String = "",
  val pondokId: String = PondokConstants.PONDOK_ID,
  val judul: String = "",
  val deskripsi: String? = null,
  val kategori: String = "Harian",
  val butuhFoto: Boolean = true,
  val butuhPilihSantri: Boolean = true,
  val checklistItems: List<String> = emptyList(),
  val active: Boolean = true,
  val urutan: Long = 1L,
  val createdBy: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(creatorUid: String): Map<String, Any> {
    val raw =
      mapOf(
        "pondokId" to PondokConstants.PONDOK_ID,
        "judul" to judul.trim().take(80),
        "deskripsi" to deskripsi?.trim()?.takeIf { it.isNotEmpty() }?.take(250),
        "kategori" to kategori.trim().take(40),
        "butuhFoto" to butuhFoto,
        "butuhPilihSantri" to butuhPilihSantri,
        "checklistItems" to
          checklistItems.map { it.trim().take(100) }.filter { it.isNotEmpty() }.take(15),
        "active" to active,
        "urutan" to urutan.coerceIn(0L, 1000L),
        "createdBy" to creatorUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    @Suppress("UNCHECKED_CAST")
    return raw.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class LaporanKegiatan(
  @DocumentId val id: String = "",
  val pondokId: String = PondokConstants.PONDOK_ID,
  val tahunPelajaran: String = PondokConstants.TAHUN_PELAJARAN,
  val pengurusId: String = "",
  val pengurusNama: String = "",
  val kiaiUids: List<String> = emptyList(),
  val jenisLaporan: String = JenisLaporan.KONTROL_MALAM.key,
  val customFeatureId: String? = null,
  val customFeatureJudul: String? = null,
  val tanggalLabel: String = "",
  val waktuLabel: String = "",
  val targetId: String? = null,
  val targetNama: String = "",
  val targetKelas: String? = null,
  val statusUtama: String = "",
  val posAtauKategori: String? = null,
  val lamaHari: Long = 0L,
  val tanggalKembali: String? = null,
  val gerbangPutriTerkunci: Boolean = false,
  val santriTidur23: Boolean = false,
  val lampuDimatikan: Boolean = false,
  val tidakAdaMasyarakatLuar: Boolean = false,
  val santriTidakKeluyuran: Boolean = false,
  val santriTidakGaduh: Boolean = false,
  val amanahDilaksanakan: Boolean = false,
  val checklistHasil: List<String> = emptyList(),
  val catatan: String = "",
  val fotoBuktiNames: List<String> = emptyList(),
  val fotoBuktiUris: List<String> = emptyList(),
  val ditinjauKiai: Boolean = false,
  val catatanKiai: String? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  val jenisEnum: JenisLaporan
    get() = JenisLaporan.fromKey(jenisLaporan)

  fun toCreateMap(pengurusUid: String, activeKiaiUids: List<String>): Map<String, Any> {
    val raw =
      mapOf(
        "pondokId" to PondokConstants.PONDOK_ID,
        "tahunPelajaran" to PondokConstants.TAHUN_PELAJARAN,
        "pengurusId" to pengurusUid,
        "pengurusNama" to pengurusNama.trim().ifEmpty { "Pengurus" }.take(100),
        "kiaiUids" to activeKiaiUids.distinct().take(5),
        "jenisLaporan" to jenisLaporan,
        "customFeatureId" to customFeatureId?.takeIf { it.isNotBlank() }?.take(128),
        "customFeatureJudul" to customFeatureJudul?.takeIf { it.isNotBlank() }?.take(100),
        "tanggalLabel" to tanggalLabel.trim().take(30),
        "waktuLabel" to waktuLabel.trim().take(20),
        "targetId" to targetId?.takeIf { it.isNotBlank() }?.take(128),
        "targetNama" to targetNama.trim().ifEmpty { "-" }.take(120),
        "targetKelas" to targetKelas?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
        "statusUtama" to statusUtama.trim().ifEmpty { "-" }.take(60),
        "posAtauKategori" to posAtauKategori?.trim()?.takeIf { it.isNotEmpty() }?.take(100),
        "lamaHari" to lamaHari.coerceIn(0L, 365L),
        "tanggalKembali" to tanggalKembali?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
        "gerbangPutriTerkunci" to gerbangPutriTerkunci,
        "santriTidur23" to santriTidur23,
        "lampuDimatikan" to lampuDimatikan,
        "tidakAdaMasyarakatLuar" to tidakAdaMasyarakatLuar,
        "santriTidakKeluyuran" to santriTidakKeluyuran,
        "santriTidakGaduh" to santriTidakGaduh,
        "amanahDilaksanakan" to amanahDilaksanakan,
        "checklistHasil" to checklistHasil.map { it.take(100) }.take(20),
        "catatan" to catatan.trim().take(1000),
        "fotoBuktiNames" to fotoBuktiNames.map { it.take(120) }.take(5),
        "fotoBuktiUris" to fotoBuktiUris.map { it.take(300) }.take(5),
        "ditinjauKiai" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    @Suppress("UNCHECKED_CAST")
    return raw.filterValues { it != null } as Map<String, Any>
  }
}
