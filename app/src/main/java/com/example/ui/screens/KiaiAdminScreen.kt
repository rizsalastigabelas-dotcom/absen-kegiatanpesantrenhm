package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.CustomFeature
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.RoleBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KiaiAdminScreen(
  config: AppConfig,
  customFeatures: List<CustomFeature>,
  allUsers: List<UserProfile>,
  isBootstrappedKiai: Boolean,
  onSaveConfig: (AppConfig) -> Unit,
  onSaveCustomFeature: (CustomFeature) -> Unit,
  onDeleteCustomFeature: (String) -> Unit,
  onUpdateUserRole: (UserProfile, UserRole, Boolean, String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var namaPondok by remember(config) { mutableStateOf(config.namaPondok) }
  var tahunPelajaran by remember(config) { mutableStateOf(config.tahunPelajaran) }
  var absenUstadzEnabled by remember(config) { mutableStateOf(config.absenUstadzEnabled) }
  var rondaEnabled by remember(config) { mutableStateOf(config.rondaEnabled) }
  var kontrolMalamEnabled by remember(config) { mutableStateOf(config.kontrolMalamEnabled) }
  var izinSantriEnabled by remember(config) { mutableStateOf(config.izinSantriEnabled) }
  var pelanggaranEnabled by remember(config) { mutableStateOf(config.pelanggaranEnabled) }

  var showAddFeatureDialog by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Pengaturan Fitur & Pengurus (Kiai)") },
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
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // 1. Pengaturan Modul Utama
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Pengaturan Identitas & Modul Bawaan", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(
            value = namaPondok,
            onValueChange = { namaPondok = it },
            label = { Text("Nama Pondok Pesantren") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = tahunPelajaran,
            onValueChange = { tahunPelajaran = it },
            label = { Text("Tahun Pelajaran") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          ToggleRow("Absen Ustadz / Guru Madin", absenUstadzEnabled) { absenUstadzEnabled = it }
          ToggleRow("Ronda / Piket Jaga Malam", rondaEnabled) { rondaEnabled = it }
          ToggleRow("Kontrol Malam Pondok", kontrolMalamEnabled) { kontrolMalamEnabled = it }
          ToggleRow("Izin Pulang & Santri Sakit", izinSantriEnabled) { izinSantriEnabled = it }
          ToggleRow("Pelanggaran Santri", pelanggaranEnabled) { pelanggaranEnabled = it }

          Button(
            onClick = {
              onSaveConfig(
                config.copy(
                  namaPondok = namaPondok,
                  tahunPelajaran = tahunPelajaran,
                  absenUstadzEnabled = absenUstadzEnabled,
                  rondaEnabled = rondaEnabled,
                  kontrolMalamEnabled = kontrolMalamEnabled,
                  izinSantriEnabled = izinSantriEnabled,
                  pelanggaranEnabled = pelanggaranEnabled,
                )
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("save_app_config_button"),
          ) {
            Icon(Icons.Rounded.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Simpan Pengaturan Modul")
          }
        }
      }

      // 2. Tambah Fitur / Menu Kustom
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Fitur / Menu Tambahan", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Tambah menu absen atau kegiatan baru (mis. Sorogan, Kebersihan, Tahajud)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Button(
              onClick = { showAddFeatureDialog = true },
              modifier = Modifier.testTag("add_custom_feature_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(4.dp))
              Text("Tambah")
            }
          }

          if (customFeatures.isEmpty()) {
            Text(
              text = "Belum ada fitur tambahan.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            customFeatures.forEach { feat ->
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(text = feat.judul, style = MaterialTheme.typography.titleSmall)
                    Text(
                      text = "${feat.kategori} • ${feat.checklistItems.size} poin checklist",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(onClick = { onDeleteCustomFeature(feat.id) }) {
                    Icon(
                      Icons.Rounded.Delete,
                      contentDescription = "Hapus fitur",
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 3. Kelola Akun Pengurus (Hanya untuk Pengasuh Utama)
      if (isBootstrappedKiai) {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Kelola Akun Pengurus & Hak Akses", style = MaterialTheme.typography.titleMedium)
            if (allUsers.isEmpty()) {
              Text(
                text = "Pengurus yang masuk dengan akun Google akan muncul di sini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              allUsers.forEach { u ->
                Card(
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(text = u.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(
                          text = "${u.email} • ${u.jabatan}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      RoleBadge(role = u.roleEnum)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      val nextRole = if (u.roleEnum == UserRole.KIAI) UserRole.PENGURUS else UserRole.KIAI
                      OutlinedButton(
                        onClick = { onUpdateUserRole(u, nextRole, u.active, u.jabatan) }
                      ) {
                        Text(
                          if (u.roleEnum == UserRole.KIAI) "Jadikan Pengurus" else "Angkat Jadi Kiai"
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }

  if (showAddFeatureDialog) {
    AddCustomFeatureDialog(
      nextUrutan = (customFeatures.size + 1).toLong(),
      onDismiss = { showAddFeatureDialog = false },
      onSave = { feat ->
        onSaveCustomFeature(feat)
        showAddFeatureDialog = false
      },
    )
  }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onChange)
  }
}

@Composable
private fun AddCustomFeatureDialog(
  nextUrutan: Long,
  onDismiss: () -> Unit,
  onSave: (CustomFeature) -> Unit,
) {
  var judul by remember { mutableStateOf("") }
  var deskripsi by remember { mutableStateOf("") }
  var kategori by remember { mutableStateOf("Harian") }
  var butuhFoto by remember { mutableStateOf(true) }
  var butuhPilihSantri by remember { mutableStateOf(true) }
  var checklistCsv by remember { mutableStateOf("Hadir tepat waktu, Tertib seragam") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Tambah Menu / Fitur Baru") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = judul, onValueChange = { judul = it }, label = { Text("Nama Fitur * (mis. Absen Jamaah Subuh)") }, singleLine = true)
        OutlinedTextField(value = deskripsi, onValueChange = { deskripsi = it }, label = { Text("Deskripsi Singkat") }, maxLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Harian", "Madrasah", "Keamanan").forEach { kat ->
            FilterChip(selected = kategori == kat, onClick = { kategori = kat }, label = { Text(kat) })
          }
        }
        OutlinedTextField(
          value = checklistCsv,
          onValueChange = { checklistCsv = it },
          label = { Text("Poin Checklist (pisahkan koma)") },
          minLines = 2,
        )
        ToggleRow("Sertakan Pilih Data Santri", butuhPilihSantri) { butuhPilihSantri = it }
        ToggleRow("Sertakan Upload Foto Bukti", butuhFoto) { butuhFoto = it }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            CustomFeature(
              judul = judul,
              deskripsi = deskripsi.ifBlank { null },
              kategori = kategori,
              butuhFoto = butuhFoto,
              butuhPilihSantri = butuhPilihSantri,
              checklistItems = checklistCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
              urutan = nextUrutan,
            )
          )
        },
        enabled = judul.isNotBlank(),
      ) { Text("Tambah Fitur") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
  )
}
