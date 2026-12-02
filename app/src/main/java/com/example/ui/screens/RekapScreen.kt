package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.JenisLaporan
import com.example.data.LaporanKegiatan
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusChip
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RekapScreen(
  isKiai: Boolean,
  laporanList: List<LaporanKegiatan>,
  onUpdateStatusPengurus: (id: String, statusBaru: String, catatanBaru: String, tanggalKembali: String?) -> Unit,
  onReviewKiai: (id: String, ditinjau: Boolean, catatanKiai: String) -> Unit,
  onDeleteLaporan: (id: String) -> Unit,
) {
  var selectedJenis by remember { mutableStateOf("semua") }
  var selectedPengurus by remember { mutableStateOf("Semua") }
  var searchQuery by remember { mutableStateOf("") }
  var detailItem by remember { mutableStateOf<LaporanKegiatan?>(null) }

  val pengurusNames = remember(laporanList) {
    listOf("Semua") + laporanList.map { it.pengurusNama }.distinct().sorted()
  }

  val filtered =
    remember(laporanList, selectedJenis, selectedPengurus, searchQuery) {
      val q = searchQuery.trim().lowercase()
      laporanList.filter { item ->
        val matchJenis =
          when (selectedJenis) {
            "semua" -> true
            "izin_group" ->
              item.jenisLaporan in
                listOf(
                  JenisLaporan.IZIN_PULANG.key,
                  JenisLaporan.PULANG_SAKIT.key,
                  JenisLaporan.SAKIT_PONDOK.key,
                )
            else -> item.jenisLaporan == selectedJenis
          }
        val matchPengurus = selectedPengurus == "Semua" || item.pengurusNama == selectedPengurus
        val matchQuery =
          q.isEmpty() ||
            item.targetNama.lowercase().contains(q) ||
            item.pengurusNama.lowercase().contains(q) ||
            item.catatan.lowercase().contains(q) ||
            item.statusUtama.lowercase().contains(q)
        matchJenis && matchPengurus && matchQuery
      }
    }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
      Text(
        text = if (isKiai) "Rekap Catatan Semua Pengurus" else "Rekap Catatan Saya",
        style = MaterialTheme.typography.headlineSmall,
      )
      Spacer(modifier = Modifier.height(6.dp))

      if (!isKiai) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Rounded.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Akses Pengurus: Anda hanya dapat melihat hasil rekapan laporan Anda sendiri.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Cari nama santri, ustadz, atau catatan...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val tabs = listOf(
          "semua" to "Semua (${laporanList.size})",
          JenisLaporan.KONTROL_MALAM.key to "Kontrol Malam",
          JenisLaporan.ABSEN_USTADZ.key to "Absen Ustadz",
          JenisLaporan.RONDA_MALAM.key to "Ronda",
          "izin_group" to "Izin & Sakit",
          JenisLaporan.PELANGGARAN.key to "Pelanggaran",
          JenisLaporan.KUSTOM.key to "Tambahan",
        )
        tabs.forEach { (key, label) ->
          FilterChip(
            selected = selectedJenis == key,
            onClick = { selectedJenis = key },
            label = { Text(label) },
          )
        }
      }

      if (isKiai && pengurusNames.size > 2) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          pengurusNames.forEach { name ->
            FilterChip(
              selected = selectedPengurus == name,
              onClick = { selectedPengurus = name },
              label = { Text(if (name == "Semua") "Semua Pengurus" else name) },
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (filtered.isEmpty()) {
        item {
          EmptyStateCard(
            title = "Belum Ada Rekapan Cocok",
            subtitle = "Coba ubah filter atau kirim laporan kegiatan baru dari halaman Beranda.",
          )
        }
      } else {
        items(filtered, key = { it.id }) { item ->
          LaporanSummaryRow(
            item = item,
            showPengurus = isKiai,
            onClick = { detailItem = item },
          )
        }
      }
    }
  }

  detailItem?.let { item ->
    ModalBottomSheet(onDismissRequest = { detailItem = null }) {
      LaporanDetailSheetContent(
        item = item,
        isKiai = isKiai,
        onUpdateStatusPengurus = { statusBaru, catatanBaru, tglKembali ->
          onUpdateStatusPengurus(item.id, statusBaru, catatanBaru, tglKembali)
          detailItem = null
        },
        onReviewKiai = { ditinjau, catatanKiai ->
          onReviewKiai(item.id, ditinjau, catatanKiai)
          detailItem = null
        },
        onDelete = {
          onDeleteLaporan(item.id)
          detailItem = null
        },
      )
    }
  }
}

@Composable
private fun LaporanDetailSheetContent(
  item: LaporanKegiatan,
  isKiai: Boolean,
  onUpdateStatusPengurus: (String, String, String?) -> Unit,
  onReviewKiai: (Boolean, String) -> Unit,
  onDelete: () -> Unit,
) {
  var ditinjau by remember { mutableStateOf(item.ditinjauKiai) }
  var catatanKiai by remember { mutableStateOf(item.catatanKiai ?: "") }
  var statusBaru by remember { mutableStateOf(item.statusUtama) }
  var catatanPengurus by remember { mutableStateOf(item.catatan) }
  var tglKembali by remember { mutableStateOf(item.tanggalKembali ?: "") }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = item.customFeatureJudul ?: item.jenisEnum.label,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      StatusChip(status = item.statusUtama)
    }

    Text(text = item.targetNama, style = MaterialTheme.typography.titleMedium)
    if (!item.targetKelas.isNullOrBlank()) {
      Text(
        text = item.targetKelas,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = "Dicatat oleh ${item.pengurusNama} • ${item.tanggalLabel} (${item.waktuLabel})",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (!item.posAtauKategori.isNullOrBlank()) {
      Text(
        text = "Kategori / Pos: ${item.posAtauKategori}",
        style = MaterialTheme.typography.bodyMedium,
      )
    }
    if (item.lamaHari > 0 || !item.tanggalKembali.isNullOrBlank()) {
      Text(
        text = "Lama Pulang: ${item.lamaHari} hari • Kembali: ${item.tanggalKembali ?: "-"}",
        style = MaterialTheme.typography.bodyMedium,
      )
    }

    if (item.jenisLaporan == JenisLaporan.KONTROL_MALAM.key) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Hasil Checklist Kontrol Malam", style = MaterialTheme.typography.titleSmall)
          CheckItemView("Gerbang Putri terkunci", item.gerbangPutriTerkunci)
          CheckItemView("Santri tidur jam 23.00", item.santriTidur23)
          CheckItemView("Lampu tidak perlu dimatikan", item.lampuDimatikan)
          CheckItemView("Tidak ada masyarakat luar", item.tidakAdaMasyarakatLuar)
          CheckItemView("Santri tidak keluyuran", item.santriTidakKeluyuran)
          CheckItemView("Santri tidak bergurau/gaduh", item.santriTidakGaduh)
          CheckItemView("Abdinah ampon ngelaksana agi amanah", item.amanahDilaksanakan)
        }
      }
    }

    if (item.checklistHasil.isNotEmpty()) {
      Text(
        text = "Checklist Terlaksana: ${item.checklistHasil.joinToString(", ")}",
        style = MaterialTheme.typography.bodyMedium,
      )
    }

    if (item.catatan.isNotBlank()) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text("Catatan Pengurus", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.height(4.dp))
          Text(text = item.catatan, style = MaterialTheme.typography.bodyMedium)
        }
      }
    }

    if (item.fotoBuktiNames.isNotEmpty()) {
      Text(
        text = "Lampiran Foto Bukti (${item.fotoBuktiNames.size} file)",
        style = MaterialTheme.typography.titleSmall,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(item.fotoBuktiUris) { uriPath ->
          val f = File(uriPath)
          if (f.exists()) {
            AsyncImage(
              model = f,
              contentDescription = "Foto bukti",
              modifier = Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)),
              contentScale = ContentScale.Crop,
            )
          } else {
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.size(92.dp),
            ) {
              Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text("Foto di perangkat pengirim", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }
    }

    HorizontalDivider()

    if (item.jenisLaporan in listOf(JenisLaporan.IZIN_PULANG.key, JenisLaporan.PULANG_SAKIT.key, JenisLaporan.SAKIT_PONDOK.key)) {
      Text("Perbarui Status Kepulangan / Kesehatan", style = MaterialTheme.typography.titleSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val targetOpts =
          if (item.jenisLaporan == JenisLaporan.SAKIT_PONDOK.key) listOf("Masih Sakit", "Sudah Sembuh")
          else listOf("Belum Kembali", "Sudah Kembali")
        targetOpts.forEach { opt ->
          FilterChip(selected = statusBaru == opt, onClick = { statusBaru = opt }, label = { Text(opt) })
        }
      }
      if (item.jenisLaporan != JenisLaporan.SAKIT_PONDOK.key) {
        OutlinedTextField(
          value = tglKembali,
          onValueChange = { tglKembali = it },
          label = { Text("Tanggal Kembali") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      OutlinedButton(
        onClick = { onUpdateStatusPengurus(statusBaru, catatanPengurus, tglKembali.ifBlank { null }) },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Simpan Pembaruan Status")
      }
    }

    if (isKiai) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.AutoMirrored.Rounded.FactCheck, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Tandai Sudah Ditinjau Pengasuh", style = MaterialTheme.typography.titleSmall)
            }
            Switch(checked = ditinjau, onCheckedChange = { ditinjau = it })
          }
          OutlinedTextField(
            value = catatanKiai,
            onValueChange = { catatanKiai = it },
            label = { Text("Arahan / Catatan Pengasuh (Kiai)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = { onReviewKiai(ditinjau, catatanKiai) },
              modifier = Modifier.weight(1f),
            ) {
              Text("Simpan Tinjauan Kiai")
            }
            OutlinedButton(onClick = onDelete) {
              Icon(Icons.Rounded.Delete, contentDescription = "Hapus laporan", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    } else if (!item.catatanKiai.isNullOrBlank() || item.ditinjauKiai) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text("Arahan Pengasuh Pondok", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          Text(text = item.catatanKiai ?: "Sudah ditinjau oleh Kiai.", style = MaterialTheme.typography.bodyMedium)
        }
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun CheckItemView(label: String, ok: Boolean) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
      contentDescription = null,
      tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
      modifier = Modifier.size(16.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(text = label, style = MaterialTheme.typography.bodySmall)
  }
}
