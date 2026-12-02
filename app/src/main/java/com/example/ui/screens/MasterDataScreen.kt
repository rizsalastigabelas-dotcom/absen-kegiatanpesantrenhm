package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.JadwalPiket
import com.example.data.Santri
import com.example.data.Ustadz
import com.example.ui.components.EmptyStateCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasterDataScreen(
  isKiai: Boolean,
  santriList: List<Santri>,
  ustadzList: List<Ustadz>,
  jadwalList: List<JadwalPiket>,
  onSaveSantri: (Santri) -> Unit,
  onDeleteSantri: (String) -> Unit,
  onSaveUstadz: (Ustadz) -> Unit,
  onDeleteUstadz: (String) -> Unit,
  onSaveJadwal: (JadwalPiket) -> Unit,
  onDeleteJadwal: (String) -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var searchQuery by remember { mutableStateOf("") }
  var genderFilter by remember { mutableStateOf("Semua") }

  var editingSantri by remember { mutableStateOf<Santri?>(null) }
  var showSantriDialog by remember { mutableStateOf(false) }

  var editingUstadz by remember { mutableStateOf<Ustadz?>(null) }
  var showUstadzDialog by remember { mutableStateOf(false) }

  var editingJadwal by remember { mutableStateOf<JadwalPiket?>(null) }
  var showJadwalDialog by remember { mutableStateOf(false) }

  Scaffold(
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          when (selectedTab) {
            0 -> {
              editingSantri = null
              showSantriDialog = true
            }
            1 -> {
              editingUstadz = null
              showUstadzDialog = true
            }
            else -> {
              editingJadwal = null
              showJadwalDialog = true
            }
          }
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_master_data_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Tambah Data")
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      TabRow(selectedTabIndex = selectedTab) {
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Santri (${santriList.size})") })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Ustadz (${ustadzList.size})") })
        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Piket (${jadwalList.size})") })
      }

      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = {
            Text(
              when (selectedTab) {
                0 -> "Cari nama santri, kelas madin, formal, kamar..."
                1 -> "Cari nama ustadz, kitab, atau kelas ajar..."
                else -> "Cari hari, pos jaga, atau koordinator..."
              }
            )
          },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (selectedTab == 0) {
          Spacer(modifier = Modifier.height(8.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Semua", "Putra", "Putri").forEach { g ->
              FilterChip(
                selected = genderFilter == g,
                onClick = { genderFilter = g },
                label = { Text(g) },
              )
            }
          }
        }
      }

      Box(modifier = Modifier.weight(1f)) {
        when (selectedTab) {
          0 -> {
            val filtered =
              remember(santriList, searchQuery, genderFilter) {
                val q = searchQuery.trim().lowercase()
                santriList.filter { s ->
                  (genderFilter == "Semua" || s.gender == genderFilter) &&
                    (q.isEmpty() ||
                      s.nama.lowercase().contains(q) ||
                      s.kelasMadrasah.lowercase().contains(q) ||
                      s.kelasFormal.lowercase().contains(q) ||
                      s.kamar.lowercase().contains(q))
                }
              }
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (filtered.isEmpty()) {
                item {
                  EmptyStateCard(
                    title = "Data Santri Kosong",
                    subtitle = "Tekan tombol + untuk menambahkan santri lengkap dengan kelas madrasah, formal, dan jadwal piket.",
                  )
                }
              } else {
                items(filtered, key = { it.id }) { santri ->
                  Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(14.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(text = santri.nama, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                          text = "${santri.gender} • Madin: ${santri.kelasMadrasah} • Formal: ${santri.kelasFormal}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                          text =
                            "Kamar: ${santri.kamar}" +
                              (santri.hariPiket?.let { " • Piket: $it" } ?: "") +
                              (santri.namaWali?.let { " • Wali: $it" } ?: ""),
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      IconButton(onClick = { editingSantri = santri; showSantriDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit santri")
                      }
                      if (isKiai) {
                        IconButton(onClick = { onDeleteSantri(santri.id) }) {
                          Icon(Icons.Rounded.Delete, contentDescription = "Hapus santri", tint = MaterialTheme.colorScheme.error)
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          1 -> {
            val filtered =
              remember(ustadzList, searchQuery) {
                val q = searchQuery.trim().lowercase()
                ustadzList.filter { u ->
                  q.isEmpty() ||
                    u.nama.lowercase().contains(q) ||
                    u.mapelMadin.lowercase().contains(q) ||
                    u.kelasAjar.lowercase().contains(q)
                }
              }
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (filtered.isEmpty()) {
                item {
                  EmptyStateCard(
                    title = "Data Ustadz Madin Kosong",
                    subtitle = "Tambahkan daftar Ustadz/Guru Madin agar absen tinggal pilih tanpa mengetik ulang.",
                  )
                }
              } else {
                items(filtered, key = { it.id }) { ustadz ->
                  Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(14.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(text = ustadz.nama, style = MaterialTheme.typography.titleMedium)
                        Text(
                          text = "${ustadz.mapelMadin} • Kelas ${ustadz.kelasAjar}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                        if (!ustadz.jadwalHari.isNullOrBlank()) {
                          Text(
                            text = "Jadwal: ${ustadz.jadwalHari}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                      IconButton(onClick = { editingUstadz = ustadz; showUstadzDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit ustadz")
                      }
                      if (isKiai) {
                        IconButton(onClick = { onDeleteUstadz(ustadz.id) }) {
                          Icon(Icons.Rounded.Delete, contentDescription = "Hapus ustadz", tint = MaterialTheme.colorScheme.error)
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          else -> {
            val filtered =
              remember(jadwalList, searchQuery) {
                val q = searchQuery.trim().lowercase()
                jadwalList.filter { j ->
                  q.isEmpty() ||
                    j.hari.lowercase().contains(q) ||
                    j.namaPos.lowercase().contains(q) ||
                    j.koordinator.lowercase().contains(q)
                }
              }
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (filtered.isEmpty()) {
                item {
                  EmptyStateCard(
                    title = "Jadwal Piket Kosong",
                    subtitle = "Atur jadwal piket/ronda malam per hari lengkap dengan pos jaga dan daftar petugasnya.",
                  )
                }
              } else {
                items(filtered, key = { it.id }) { jadwal ->
                  Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = "${jadwal.hari} • ${jadwal.namaPos}",
                            style = MaterialTheme.typography.titleMedium,
                          )
                          Text(
                            text = "Shift ${jadwal.jamShift} • Koord: ${jadwal.koordinator}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                          )
                        }
                        IconButton(onClick = { editingJadwal = jadwal; showJadwalDialog = true }) {
                          Icon(Icons.Rounded.Edit, contentDescription = "Edit jadwal")
                        }
                        if (isKiai) {
                          IconButton(onClick = { onDeleteJadwal(jadwal.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus jadwal", tint = MaterialTheme.colorScheme.error)
                          }
                        }
                      }
                      if (jadwal.petugasNames.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                          jadwal.petugasNames.forEach { p ->
                            SuggestionChip(onClick = {}, label = { Text(p) })
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showSantriDialog) {
    SantriEditDialog(
      initial = editingSantri,
      onDismiss = { showSantriDialog = false },
      onSave = {
        onSaveSantri(it)
        showSantriDialog = false
      },
    )
  }

  if (showUstadzDialog) {
    UstadzEditDialog(
      initial = editingUstadz,
      onDismiss = { showUstadzDialog = false },
      onSave = {
        onSaveUstadz(it)
        showUstadzDialog = false
      },
    )
  }

  if (showJadwalDialog) {
    JadwalEditDialog(
      initial = editingJadwal,
      onDismiss = { showJadwalDialog = false },
      onSave = {
        onSaveJadwal(it)
        showJadwalDialog = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SantriEditDialog(
  initial: Santri?,
  onDismiss: () -> Unit,
  onSave: (Santri) -> Unit,
) {
  var nama by remember { mutableStateOf(initial?.nama ?: "") }
  var nis by remember { mutableStateOf(initial?.nis ?: "") }
  var gender by remember { mutableStateOf(initial?.gender ?: "Putra") }
  var kelasMadrasah by remember { mutableStateOf(initial?.kelasMadrasah ?: "") }
  var kelasFormal by remember { mutableStateOf(initial?.kelasFormal ?: "") }
  var kamar by remember { mutableStateOf(initial?.kamar ?: "") }
  var hariPiket by remember { mutableStateOf(initial?.hariPiket ?: "") }
  var namaWali by remember { mutableStateOf(initial?.namaWali ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Tambah Data Santri" else "Edit Data Santri") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Lengkap *") }, singleLine = true)
        OutlinedTextField(value = nis, onValueChange = { nis = it }, label = { Text("NIS (Opsional)") }, singleLine = true)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("Putra", "Putri").forEach { g ->
            FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
          }
        }
        OutlinedTextField(value = kelasMadrasah, onValueChange = { kelasMadrasah = it }, label = { Text("Kelas Madrasah * (mis. Wustho 2)") }, singleLine = true)
        OutlinedTextField(value = kelasFormal, onValueChange = { kelasFormal = it }, label = { Text("Kelas Formal * (mis. MTs VIII)") }, singleLine = true)
        OutlinedTextField(value = kamar, onValueChange = { kamar = it }, label = { Text("Asrama / Kamar *") }, singleLine = true)
        OutlinedTextField(value = hariPiket, onValueChange = { hariPiket = it }, label = { Text("Jadwal Piket (mis. Malam Senin)") }, singleLine = true)
        OutlinedTextField(value = namaWali, onValueChange = { namaWali = it }, label = { Text("Nama Orang Tua / Wali") }, singleLine = true)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            (initial ?: Santri()).copy(
              nama = nama,
              nis = nis.ifBlank { null },
              gender = gender,
              kelasMadrasah = kelasMadrasah,
              kelasFormal = kelasFormal,
              kamar = kamar,
              hariPiket = hariPiket.ifBlank { null },
              namaWali = namaWali.ifBlank { null },
            )
          )
        },
        enabled = nama.isNotBlank() && kelasMadrasah.isNotBlank() && kelasFormal.isNotBlank() && kamar.isNotBlank(),
      ) { Text("Simpan") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@Composable
private fun UstadzEditDialog(
  initial: Ustadz?,
  onDismiss: () -> Unit,
  onSave: (Ustadz) -> Unit,
) {
  var nama by remember { mutableStateOf(initial?.nama ?: "") }
  var mapel by remember { mutableStateOf(initial?.mapelMadin ?: "") }
  var kelas by remember { mutableStateOf(initial?.kelasAjar ?: "") }
  var jadwal by remember { mutableStateOf(initial?.jadwalHari ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Tambah Ustadz / Guru Madin" else "Edit Data Ustadz") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Ustadz / Ustadzah *") }, singleLine = true)
        OutlinedTextField(value = mapel, onValueChange = { mapel = it }, label = { Text("Kitab / Mapel Madin *") }, singleLine = true)
        OutlinedTextField(value = kelas, onValueChange = { kelas = it }, label = { Text("Kelas yang Diajar *") }, singleLine = true)
        OutlinedTextField(value = jadwal, onValueChange = { jadwal = it }, label = { Text("Hari Mengajar (mis. Sabtu - Selasa)") }, singleLine = true)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            (initial ?: Ustadz()).copy(
              nama = nama,
              mapelMadin = mapel,
              kelasAjar = kelas,
              jadwalHari = jadwal.ifBlank { null },
            )
          )
        },
        enabled = nama.isNotBlank() && mapel.isNotBlank() && kelas.isNotBlank(),
      ) { Text("Simpan") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}

@Composable
private fun JadwalEditDialog(
  initial: JadwalPiket?,
  onDismiss: () -> Unit,
  onSave: (JadwalPiket) -> Unit,
) {
  var hari by remember { mutableStateOf(initial?.hari ?: "Malam Senin") }
  var pos by remember { mutableStateOf(initial?.namaPos ?: "Gerbang Utama & Masjid") }
  var shift by remember { mutableStateOf(initial?.jamShift ?: "22:00 - 04:00") }
  var koord by remember { mutableStateOf(initial?.koordinator ?: "") }
  var petugasCsv by remember { mutableStateOf(initial?.petugasNames?.joinToString(", ") ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Tambah Jadwal Piket Malam" else "Edit Jadwal Piket") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = hari, onValueChange = { hari = it }, label = { Text("Hari * (mis. Malam Senin)") }, singleLine = true)
        OutlinedTextField(value = pos, onValueChange = { pos = it }, label = { Text("Pos / Area Jaga *") }, singleLine = true)
        OutlinedTextField(value = shift, onValueChange = { shift = it }, label = { Text("Jam Shift *") }, singleLine = true)
        OutlinedTextField(value = koord, onValueChange = { koord = it }, label = { Text("Koordinator Jaga *") }, singleLine = true)
        OutlinedTextField(
          value = petugasCsv,
          onValueChange = { petugasCsv = it },
          label = { Text("Daftar Petugas (pisahkan dengan koma)") },
          minLines = 2,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            (initial ?: JadwalPiket()).copy(
              hari = hari,
              namaPos = pos,
              jamShift = shift,
              koordinator = koord,
              petugasNames = petugasCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            )
          )
        },
        enabled = hari.isNotBlank() && pos.isNotBlank() && koord.isNotBlank(),
      ) { Text("Simpan") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}
