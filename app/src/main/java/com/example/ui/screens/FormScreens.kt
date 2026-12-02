package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CustomFeature
import com.example.data.JadwalPiket
import com.example.data.JenisLaporan
import com.example.data.LaporanKegiatan
import com.example.data.PickedPhotoEvidence
import com.example.data.Santri
import com.example.data.Ustadz
import com.example.ui.components.PhotoEvidencePickerSection
import com.example.ui.components.SantriPickerField
import com.example.ui.components.UstadzPickerField
import com.example.ui.components.currentTimeLabel
import com.example.ui.components.todayDateLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormScaffold(
  title: String,
  onBack: () -> Unit,
  content: @Composable () -> Unit,
) {
  BackHandler(onBack = onBack)
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
          }
        },
      )
    }
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        content()
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AbsenUstadzFormScreen(
  pengurusNama: String,
  ustadzList: List<Ustadz>,
  isBusy: Boolean,
  onWarning: (String) -> Unit,
  onSubmit: (LaporanKegiatan) -> Unit,
  onBack: () -> Unit,
) {
  var selectedUstadz by remember { mutableStateOf<Ustadz?>(null) }
  var manualNama by remember { mutableStateOf("") }
  var status by remember { mutableStateOf("Alpa") }
  var catatan by remember { mutableStateOf("") }
  val photos = remember { mutableStateListOf<PickedPhotoEvidence>() }

  FormScaffold(title = "Absen Ustadz / Guru Madin", onBack = onBack) {
    UstadzPickerField(
      selectedUstadz = selectedUstadz,
      ustadzList = ustadzList,
      onSelect = { selectedUstadz = it },
    )

    if (selectedUstadz == null) {
      OutlinedTextField(
        value = manualNama,
        onValueChange = { manualNama = it },
        label = { Text("Atau ketik nama Ustadz jika belum di Data Induk") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    Text("Status Kehadiran", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("Hadir", "Alpa", "Izin", "Sakit").forEach { option ->
        FilterChip(
          selected = status == option,
          onClick = { status = option },
          label = { Text(option) },
        )
      }
    }

    OutlinedTextField(
      value = catatan,
      onValueChange = { catatan = it },
      label = { Text("Keterangan / Pengganti / Alasan") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth(),
    )

    PhotoEvidencePickerSection(
      photos = photos,
      onPhotosAdded = { added, warn ->
        photos.addAll(added)
        if (warn != null) onWarning(warn)
      },
      onRemovePhoto = { idx -> photos.removeAt(idx) },
      label = "Foto Bukti Kehadiran / Surat Izin",
    )

    Button(
      onClick = {
        val nama = selectedUstadz?.nama ?: manualNama.trim()
        if (nama.isBlank()) {
          onWarning("Pilih Ustadz dari daftar atau ketik namanya.")
          return@Button
        }
        onSubmit(
          LaporanKegiatan(
            pengurusNama = pengurusNama,
            jenisLaporan = JenisLaporan.ABSEN_USTADZ.key,
            tanggalLabel = todayDateLabel(),
            waktuLabel = currentTimeLabel(),
            targetId = selectedUstadz?.id,
            targetNama = nama,
            targetKelas =
              selectedUstadz?.let { "${it.mapelMadin} • ${it.kelasAjar}" },
            statusUtama = status,
            catatan = catatan,
            fotoBuktiNames = photos.map { it.displayName },
            fotoBuktiUris = photos.map { it.localPath },
          )
        )
      },
      enabled = !isBusy,
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_absen_ustadz"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Simpan Absen Ustadz")
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RondaMalamFormScreen(
  pengurusNama: String,
  jadwalList: List<JadwalPiket>,
  santriList: List<Santri>,
  isBusy: Boolean,
  onWarning: (String) -> Unit,
  onSubmit: (LaporanKegiatan) -> Unit,
  onBack: () -> Unit,
) {
  var selectedJadwal by remember { mutableStateOf<JadwalPiket?>(null) }
  var selectedSantri by remember { mutableStateOf<Santri?>(null) }
  var namaPetugas by remember { mutableStateOf("") }
  var posJaga by remember { mutableStateOf("Gerbang Utama & Komplek Masjid") }
  var status by remember { mutableStateOf("Hadir Jaga") }
  var catatan by remember { mutableStateOf("") }
  val photos = remember { mutableStateListOf<PickedPhotoEvidence>() }

  FormScaffold(title = "Ronda / Piket Jaga Malam", onBack = onBack) {
    if (jadwalList.isNotEmpty()) {
      Text("Pilih Jadwal Piket (Otomatis Isi Pos & Petugas)", style = MaterialTheme.typography.titleSmall)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        jadwalList.forEach { j ->
          FilterChip(
            selected = selectedJadwal?.id == j.id,
            onClick = {
              selectedJadwal = j
              posJaga = "${j.hari} • ${j.namaPos} (${j.jamShift})"
              if (j.petugasNames.isNotEmpty()) {
                namaPetugas = j.petugasNames.first()
              } else {
                namaPetugas = j.koordinator
              }
            },
            label = { Text("${j.hari}: ${j.namaPos}") },
          )
        }
      }

      if (selectedJadwal != null && selectedJadwal!!.petugasNames.isNotEmpty()) {
        Text("Pilih Petugas dari Jadwal ${selectedJadwal!!.hari}", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          selectedJadwal!!.petugasNames.forEach { pName ->
            FilterChip(
              selected = namaPetugas == pName,
              onClick = { namaPetugas = pName },
              label = { Text(pName) },
            )
          }
        }
      }
    }

    SantriPickerField(
      selectedSantri = selectedSantri,
      santriList = santriList,
      onSelect = {
        selectedSantri = it
        namaPetugas = it.nama
      },
      label = "Atau Pilih Petugas dari Data Santri",
    )

    OutlinedTextField(
      value = namaPetugas,
      onValueChange = { namaPetugas = it },
      label = { Text("Nama Petugas Piket / Ronda") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = posJaga,
      onValueChange = { posJaga = it },
      label = { Text("Pos / Area Jaga Malam") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    Text("Status Piket Ronda", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("Hadir Jaga", "Alpa", "Izin", "Sakit").forEach { option ->
        FilterChip(
          selected = status == option,
          onClick = { status = option },
          label = { Text(option) },
        )
      }
    }

    OutlinedTextField(
      value = catatan,
      onValueChange = { catatan = it },
      label = { Text("Keterangan / Laporan Kejadian Shift") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth(),
    )

    PhotoEvidencePickerSection(
      photos = photos,
      onPhotosAdded = { added, warn ->
        photos.addAll(added)
        if (warn != null) onWarning(warn)
      },
      onRemovePhoto = { idx -> photos.removeAt(idx) },
    )

    Button(
      onClick = {
        if (namaPetugas.isBlank()) {
          onWarning("Nama petugas piket wajib diisi atau dipilih.")
          return@Button
        }
        onSubmit(
          LaporanKegiatan(
            pengurusNama = pengurusNama,
            jenisLaporan = JenisLaporan.RONDA_MALAM.key,
            tanggalLabel = todayDateLabel(),
            waktuLabel = currentTimeLabel(),
            targetId = selectedSantri?.id ?: selectedJadwal?.id,
            targetNama = namaPetugas.trim(),
            targetKelas = selectedSantri?.let { "Madin: ${it.kelasMadrasah} • ${it.kamar}" },
            statusUtama = status,
            posAtauKategori = posJaga.trim(),
            catatan = catatan,
            fotoBuktiNames = photos.map { it.displayName },
            fotoBuktiUris = photos.map { it.localPath },
          )
        )
      },
      enabled = !isBusy,
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_ronda"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Simpan Absen Ronda")
    }
  }
}

@Composable
fun KontrolMalamFormScreen(
  pengurusNama: String,
  isBusy: Boolean,
  onWarning: (String) -> Unit,
  onSubmit: (LaporanKegiatan) -> Unit,
  onBack: () -> Unit,
) {
  var gerbangPutri by remember { mutableStateOf(false) }
  var santriTidur23 by remember { mutableStateOf(false) }
  var lampuDimatikan by remember { mutableStateOf(false) }
  var tidakMasyarakatLuar by remember { mutableStateOf(false) }
  var tidakKeluyuran by remember { mutableStateOf(false) }
  var tidakGaduh by remember { mutableStateOf(false) }
  var amanahDilaksanakan by remember { mutableStateOf(true) }
  var catatanPengasuh by remember { mutableStateOf("") }
  val photos = remember { mutableStateListOf<PickedPhotoEvidence>() }

  FormScaffold(title = "Kontrol Malam Pondok", onBack = onBack) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Daftar Kontrol Malam", style = MaterialTheme.typography.titleMedium)
      OutlinedButton(
        onClick = {
          gerbangPutri = true
          santriTidur23 = true
          lampuDimatikan = true
          tidakMasyarakatLuar = true
          tidakKeluyuran = true
          tidakGaduh = true
        }
      ) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Kondusif Semua")
      }
    }

    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ChecklistSwitchRow("Gerbang Putri sudah terkunci", gerbangPutri) { gerbangPutri = it }
        ChecklistSwitchRow("Kondusif santri jam 23.00 sudah tidur", santriTidur23) { santriTidur23 = it }
        ChecklistSwitchRow("Matikan lampu-lampu yang tidak perlu", lampuDimatikan) { lampuDimatikan = it }
        ChecklistSwitchRow(
          "Kondusif tidak ada masyarakat luar kecuali santri di masjid & sekitar lingkungan pondok",
          tidakMasyarakatLuar,
        ) { tidakMasyarakatLuar = it }
        ChecklistSwitchRow("Kondusif santri tidak keluyuran", tidakKeluyuran) { tidakKeluyuran = it }
        ChecklistSwitchRow("Kondusif santri tidak bergurau / gaduh", tidakGaduh) { tidakGaduh = it }
      }
    }

    PhotoEvidencePickerSection(
      photos = photos,
      onPhotosAdded = { added, warn ->
        photos.addAll(added)
        if (warn != null) onWarning(warn)
      },
      onRemovePhoto = { idx -> photos.removeAt(idx) },
      label = "Foto Bukti Kegiatan Kontrol Malam",
    )

    OutlinedTextField(
      value = catatanPengasuh,
      onValueChange = { catatanPengasuh = it },
      label = { Text("Catatan Untuk Pengasuh Pondok *") },
      placeholder = { Text("Tulis situasi pondok atau catatan penting untuk Kiai...") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth().testTag("catatan_pengasuh_input"),
    )

    Card(
      colors =
        CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        ),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth().clickable { amanahDilaksanakan = !amanahDilaksanakan },
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Checkbox(
          checked = amanahDilaksanakan,
          onCheckedChange = { amanahDilaksanakan = it },
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "Abdinah ampon ngelaksana agi amanah",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "Pernyataan kesungguhan pelaksanaan kontrol malam",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }

    Button(
      onClick = {
        if (catatanPengasuh.isBlank()) {
          onWarning("Catatan Untuk Pengasuh Pondok wajib diisi.")
          return@Button
        }
        val allOk =
          gerbangPutri && santriTidur23 && lampuDimatikan && tidakMasyarakatLuar && tidakKeluyuran && tidakGaduh
        val doneCount =
          listOf(gerbangPutri, santriTidur23, lampuDimatikan, tidakMasyarakatLuar, tidakKeluyuran, tidakGaduh)
            .count { it }
        onSubmit(
          LaporanKegiatan(
            pengurusNama = pengurusNama,
            jenisLaporan = JenisLaporan.KONTROL_MALAM.key,
            tanggalLabel = todayDateLabel(),
            waktuLabel = currentTimeLabel(),
            targetNama = "Kontrol Malam Pondok ($doneCount/6 Poin)",
            statusUtama = if (allOk) "Kondusif" else "Perlu Perhatian ($doneCount/6)",
            gerbangPutriTerkunci = gerbangPutri,
            santriTidur23 = santriTidur23,
            lampuDimatikan = lampuDimatikan,
            tidakAdaMasyarakatLuar = tidakMasyarakatLuar,
            santriTidakKeluyuran = tidakKeluyuran,
            santriTidakGaduh = tidakGaduh,
            amanahDilaksanakan = amanahDilaksanakan,
            catatan = catatanPengasuh,
            fotoBuktiNames = photos.map { it.displayName },
            fotoBuktiUris = photos.map { it.localPath },
          )
        )
      },
      enabled = !isBusy,
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_kontrol_malam"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Kirim Laporan Kontrol Malam")
    }
  }
}

@Composable
private fun ChecklistSwitchRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 8.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f).padding(end = 10.dp),
    )
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IzinSakitSantriFormScreen(
  pengurusNama: String,
  santriList: List<Santri>,
  isBusy: Boolean,
  onWarning: (String) -> Unit,
  onSubmit: (LaporanKegiatan) -> Unit,
  onBack: () -> Unit,
) {
  var selectedSantri by remember { mutableStateOf<Santri?>(null) }
  var manualNama by remember { mutableStateOf("") }
  var jenis by remember { mutableStateOf(JenisLaporan.IZIN_PULANG) }
  var lamaHari by remember { mutableIntStateOf(3) }
  var tanggalKembali by remember { mutableStateOf("") }
  var status by remember { mutableStateOf("Belum Kembali") }
  var catatan by remember { mutableStateOf("") }
  val photos = remember { mutableStateListOf<PickedPhotoEvidence>() }

  FormScaffold(title = "Izin Pulang & Santri Sakit", onBack = onBack) {
    Text("Kategori Laporan Santri", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(
        JenisLaporan.IZIN_PULANG to "Izin Pulang ke Rumah",
        JenisLaporan.PULANG_SAKIT to "Pulang Karena Sakit",
        JenisLaporan.SAKIT_PONDOK to "Sakit Ada di Pondok",
      ).forEach { (item, label) ->
        FilterChip(
          selected = jenis == item,
          onClick = {
            jenis = item
            status = if (item == JenisLaporan.SAKIT_PONDOK) "Masih Sakit" else "Belum Kembali"
          },
          label = { Text(label) },
        )
      }
    }

    SantriPickerField(selectedSantri = selectedSantri, santriList = santriList, onSelect = { selectedSantri = it })

    if (selectedSantri == null) {
      OutlinedTextField(
        value = manualNama,
        onValueChange = { manualNama = it },
        label = { Text("Atau ketik nama santri jika belum di Data Induk") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    if (jenis != JenisLaporan.SAKIT_PONDOK) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = lamaHari.toString(),
          onValueChange = { v -> lamaHari = v.toIntOrNull()?.coerceIn(0, 365) ?: 0 },
          label = { Text("Sudah Pulang (Hari)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = tanggalKembali,
          onValueChange = { tanggalKembali = it },
          label = { Text("Kapan Kembali") },
          placeholder = { Text("mis. 05 Des 2026") },
          singleLine = true,
          modifier = Modifier.weight(1.4f),
        )
      }
    }

    Text("Status Saat Ini", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      val options =
        if (jenis == JenisLaporan.SAKIT_PONDOK) listOf("Masih Sakit", "Sudah Sembuh")
        else listOf("Belum Kembali", "Sudah Kembali")
      options.forEach { opt ->
        FilterChip(selected = status == opt, onClick = { status = opt }, label = { Text(opt) })
      }
    }

    OutlinedTextField(
      value = catatan,
      onValueChange = { catatan = it },
      label = {
        Text(
          if (jenis == JenisLaporan.SAKIT_PONDOK) "Keluhan Sakit & Penanganan (UKP/Kamar)"
          else "Alasan Izin / Penjemput / Catatan Pengasuh"
        )
      },
      minLines = 3,
      modifier = Modifier.fillMaxWidth(),
    )

    PhotoEvidencePickerSection(
      photos = photos,
      onPhotosAdded = { added, warn ->
        photos.addAll(added)
        if (warn != null) onWarning(warn)
      },
      onRemovePhoto = { idx -> photos.removeAt(idx) },
      label = "Foto Bukti / Surat Izin (Opsional)",
    )

    Button(
      onClick = {
        val nama = selectedSantri?.nama ?: manualNama.trim()
        if (nama.isBlank()) {
          onWarning("Pilih santri dari Data Induk atau ketik namanya.")
          return@Button
        }
        onSubmit(
          LaporanKegiatan(
            pengurusNama = pengurusNama,
            jenisLaporan = jenis.key,
            tanggalLabel = todayDateLabel(),
            waktuLabel = currentTimeLabel(),
            targetId = selectedSantri?.id,
            targetNama = nama,
            targetKelas =
              selectedSantri?.let {
                "Madin: ${it.kelasMadrasah} • Formal: ${it.kelasFormal} • ${it.kamar}"
              },
            statusUtama = status,
            lamaHari = if (jenis == JenisLaporan.SAKIT_PONDOK) 0L else lamaHari.toLong(),
            tanggalKembali = tanggalKembali.trim().ifBlank { null },
            catatan = catatan,
            fotoBuktiNames = photos.map { it.displayName },
            fotoBuktiUris = photos.map { it.localPath },
          )
        )
      },
      enabled = !isBusy,
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_izin_sakit"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Simpan Laporan Santri")
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PelanggaranSantriFormScreen(
  pengurusNama: String,
  santriList: List<Santri>,
  isBusy: Boolean,
  onWarning: (String) -> Unit,
  onSubmit: (LaporanKegiatan) -> Unit,
  onBack: () -> Unit,
) {
  var selectedSantri by remember { mutableStateOf<Santri?>(null) }
  var manualNama by remember { mutableStateOf("") }
  var jenisPelanggaran by remember { mutableStateOf("Keluyuran Malam") }
  var tingkat by remember { mutableStateOf("Ringan") }
  var catatan by remember { mutableStateOf("") }
  val photos = remember { mutableStateListOf<PickedPhotoEvidence>() }

  val presetPelanggaran = listOf(
    "Keluyuran Malam",
    "Tidak Ikut Jamaah",
    "Bolos Madin",
    "Gaduh / Tidak Tertib",
    "Membawa Barang Terlarang",
    "Pulang Tanpa Izin",
  )

  FormScaffold(title = "Pelanggaran Santri", onBack = onBack) {
    SantriPickerField(selectedSantri = selectedSantri, santriList = santriList, onSelect = { selectedSantri = it })

    if (selectedSantri == null) {
      OutlinedTextField(
        value = manualNama,
        onValueChange = { manualNama = it },
        label = { Text("Atau ketik nama santri yang melanggar") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    Text("Jenis Pelanggaran", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      presetPelanggaran.forEach { preset ->
        FilterChip(
          selected = jenisPelanggaran == preset,
          onClick = { jenisPelanggaran = preset },
          label = { Text(preset) },
        )
      }
    }

    OutlinedTextField(
      value = jenisPelanggaran,
      onValueChange = { jenisPelanggaran = it },
      label = { Text("Detail Jenis Pelanggaran") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    Text("Tingkat Pelanggaran", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("Ringan", "Sedang", "Berat").forEach { lvl ->
        FilterChip(selected = tingkat == lvl, onClick = { tingkat = lvl }, label = { Text(lvl) })
      }
    }

    OutlinedTextField(
      value = catatan,
      onValueChange = { catatan = it },
      label = { Text("Kronologi & Ta'zir / Pembinaan") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth(),
    )

    PhotoEvidencePickerSection(
      photos = photos,
      onPhotosAdded = { added, warn ->
        photos.addAll(added)
        if (warn != null) onWarning(warn)
      },
      onRemovePhoto = { idx -> photos.removeAt(idx) },
      label = "Foto Bukti Pelanggaran (Opsional)",
    )

    Button(
      onClick = {
        val nama = selectedSantri?.nama ?: manualNama.trim()
        if (nama.isBlank()) {
          onWarning("Pilih santri yang melanggar atau ketik namanya.")
          return@Button
        }
        if (jenisPelanggaran.isBlank()) {
          onWarning("Jenis pelanggaran wajib diisi.")
          return@Button
        }
        onSubmit(
          LaporanKegiatan(
            pengurusNama = pengurusNama,
            jenisLaporan = JenisLaporan.PELANGGARAN.key,
            tanggalLabel = todayDateLabel(),
            waktuLabel = currentTimeLabel(),
            targetId = selectedSantri?.id,
            targetNama = nama,
            targetKelas =
              selectedSantri?.let {
                "Madin: ${it.kelasMadrasah} • Formal: ${it.kelasFormal} • ${it.kamar}"
              },
            statusUtama = "Melanggar ($tingkat)",
            posAtauKategori = jenisPelanggaran.trim(),
            catatan = catatan,
            fotoBuktiNames = photos.map { it.displayName },
            fotoBuktiUris = photos.map { it.localPath },
          )
        )
      },
      enabled = !isBusy,
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_pelanggaran"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Simpan Catatan Pelanggaran")
    }
  }
}

@Composable
fun CustomFeatureFormScreen(
  feature: CustomFeature,
  pengurusNama: String,
  santriList: List<Santri>,
  isBusy: Boolean,
  onWarning: (String) -> Unit,
  onSubmit: (LaporanKegiatan) -> Unit,
  onBack: () -> Unit,
) {
  var selectedSantri by remember { mutableStateOf<Santri?>(null) }
  var subjek by remember { mutableStateOf("") }
  val checkedSet = remember { mutableStateListOf<String>() }
  var catatan by remember { mutableStateOf("") }
  val photos = remember { mutableStateListOf<PickedPhotoEvidence>() }

  FormScaffold(title = feature.judul, onBack = onBack) {
    if (!feature.deskripsi.isNullOrBlank()) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = feature.deskripsi,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(14.dp),
        )
      }
    }

    if (feature.butuhPilihSantri) {
      SantriPickerField(
        selectedSantri = selectedSantri,
        santriList = santriList,
        onSelect = {
          selectedSantri = it
          subjek = it.nama
        },
      )
    }

    OutlinedTextField(
      value = subjek,
      onValueChange = { subjek = it },
      label = { Text("Subjek / Nama Kegiatan / Keterangan Singkat") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    if (feature.checklistItems.isNotEmpty()) {
      Text("Checklist ${feature.judul}", style = MaterialTheme.typography.titleSmall)
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(8.dp)) {
          feature.checklistItems.forEach { item ->
            val checked = checkedSet.contains(item)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    if (checked) checkedSet.remove(item) else checkedSet.add(item)
                  }
                  .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = checked,
                onCheckedChange = { isChecked ->
                  if (isChecked && !checkedSet.contains(item)) checkedSet.add(item)
                  else checkedSet.remove(item)
                },
              )
              Text(text = item, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }
    }

    OutlinedTextField(
      value = catatan,
      onValueChange = { catatan = it },
      label = { Text("Catatan Kegiatan") },
      minLines = 3,
      modifier = Modifier.fillMaxWidth(),
    )

    if (feature.butuhFoto) {
      PhotoEvidencePickerSection(
        photos = photos,
        onPhotosAdded = { added, warn ->
          photos.addAll(added)
          if (warn != null) onWarning(warn)
        },
        onRemovePhoto = { idx -> photos.removeAt(idx) },
      )
    }

    Button(
      onClick = {
        val targetName = subjek.trim().ifBlank { selectedSantri?.nama ?: feature.judul }
        onSubmit(
          LaporanKegiatan(
            pengurusNama = pengurusNama,
            jenisLaporan = JenisLaporan.KUSTOM.key,
            customFeatureId = feature.id,
            customFeatureJudul = feature.judul,
            tanggalLabel = todayDateLabel(),
            waktuLabel = currentTimeLabel(),
            targetId = selectedSantri?.id,
            targetNama = targetName,
            targetKelas = selectedSantri?.let { "Madin: ${it.kelasMadrasah} • ${it.kelasFormal}" },
            statusUtama =
              if (feature.checklistItems.isNotEmpty())
                "Selesai (${checkedSet.size}/${feature.checklistItems.size})"
              else "Terlaksana",
            posAtauKategori = feature.kategori,
            checklistHasil = checkedSet.toList(),
            catatan = catatan,
            fotoBuktiNames = photos.map { it.displayName },
            fotoBuktiUris = photos.map { it.localPath },
          )
        )
      },
      enabled = !isBusy,
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_custom_feature"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Simpan Laporan")
    }
  }
}
