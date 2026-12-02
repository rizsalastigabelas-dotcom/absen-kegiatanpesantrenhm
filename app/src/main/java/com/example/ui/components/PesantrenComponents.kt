package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PhotoEvidenceHelper
import com.example.data.PickedPhotoEvidence
import com.example.data.Santri
import com.example.data.UserRole
import com.example.data.Ustadz
import com.example.ui.theme.StatusAlpaBg
import com.example.ui.theme.StatusAlpaText
import com.example.ui.theme.StatusHadirBg
import com.example.ui.theme.StatusHadirText
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusIzinText
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun todayDateLabel(): String =
  SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

fun currentTimeLabel(): String =
  SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

@Composable
fun RoleBadge(role: UserRole, modifier: Modifier = Modifier) {
  val bg =
    if (role == UserRole.KIAI) MaterialTheme.colorScheme.secondaryContainer
    else MaterialTheme.colorScheme.primaryContainer
  val fg =
    if (role == UserRole.KIAI) MaterialTheme.colorScheme.onSecondaryContainer
    else MaterialTheme.colorScheme.onPrimaryContainer
  Surface(
    color = bg,
    shape = RoundedCornerShape(50),
    modifier = modifier,
  ) {
    Text(
      text = role.label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = fg,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
  val lower = status.lowercase()
  val (bg, fg) =
    when {
      lower.contains("alpa") ||
        lower.contains("melanggar") ||
        lower.contains("berat") ||
        lower.contains("belum kembali") -> StatusAlpaBg to StatusAlpaText
      lower.contains("izin") ||
        lower.contains("sakit") ||
        lower.contains("sedang") -> StatusIzinBg to StatusIzinText
      else -> StatusHadirBg to StatusHadirText
    }
  Surface(color = bg, shape = RoundedCornerShape(50), modifier = modifier) {
    Text(
      text = status,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = fg,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun EmptyStateCard(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_amanah_empty_1796214392975),
        contentDescription = title,
        modifier = Modifier.size(140.dp).clip(RoundedCornerShape(16.dp)),
        contentScale = ContentScale.Crop,
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun PhotoEvidencePickerSection(
  photos: List<PickedPhotoEvidence>,
  onPhotosAdded: (List<PickedPhotoEvidence>, String?) -> Unit,
  onRemovePhoto: (Int) -> Unit,
  label: String = "Foto Bukti Kegiatan",
) {
  val context = LocalContext.current
  val pickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(PhotoEvidenceHelper.MAX_FILES)
    ) { uris ->
      if (uris.isNotEmpty()) {
        val (saved, warning) =
          PhotoEvidenceHelper.savePickedPhotos(context, uris, existingCount = photos.size)
        onPhotosAdded(saved, warning)
      }
    }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(text = label, style = MaterialTheme.typography.titleSmall)
          Text(
            text = "Maks. 5 foto (${photos.size}/5 dipilih) • Maks 10 MB/file",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedButton(
          onClick = {
            pickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          enabled = photos.size < PhotoEvidenceHelper.MAX_FILES,
          modifier = Modifier.testTag("pick_photo_button"),
        ) {
          Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Pilih Foto")
        }
      }

      if (photos.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          itemsIndexed(photos) { index, item ->
            Box(modifier = Modifier.size(88.dp)) {
              AsyncImage(
                model = File(item.localPath),
                contentDescription = item.displayName,
                modifier =
                  Modifier.size(88.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
              )
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(26.dp),
              ) {
                IconButton(
                  onClick = { onRemovePhoto(index) },
                  modifier = Modifier.size(26.dp),
                ) {
                  Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Hapus foto",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(14.dp),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SantriPickerField(
  selectedSantri: Santri?,
  santriList: List<Santri>,
  onSelect: (Santri) -> Unit,
  label: String = "Pilih Santri (Otomatis Kelas Madrasah & Formal)",
) {
  var showSheet by remember { mutableStateOf(false) }
  var query by remember { mutableStateOf("") }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(16.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable { showSheet = true }
        .testTag("santri_picker_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        Icons.Rounded.PersonSearch,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(26.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = selectedSantri?.nama ?: label,
          style = MaterialTheme.typography.titleSmall,
          color =
            if (selectedSantri != null) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (selectedSantri != null) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              "${selectedSantri.gender} • Madin: ${selectedSantri.kelasMadrasah} • Formal: ${selectedSantri.kelasFormal} • ${selectedSantri.kamar}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        } else {
          Text(
            text =
              if (santriList.isEmpty()) "Belum ada data santri. Tambahkan di tab Data Induk."
              else "Ketuk untuk memilih dari ${santriList.size} data santri",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }

  if (showSheet) {
    ModalBottomSheet(onDismissRequest = { showSheet = false }) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(text = "Pilih Data Santri", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Cari nama, kelas madin, formal, atau kamar...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        val filtered =
          remember(santriList, query) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) santriList
            else
              santriList.filter {
                it.nama.lowercase().contains(q) ||
                  it.kelasMadrasah.lowercase().contains(q) ||
                  it.kelasFormal.lowercase().contains(q) ||
                  it.kamar.lowercase().contains(q)
              }
          }
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(360.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (filtered.isEmpty()) {
            item {
              Text(
                text = "Tidak ada santri yang cocok.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          } else {
            items(filtered, key = { it.id }) { santri ->
              Card(
                colors =
                  CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                  ),
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    onSelect(santri)
                    showSheet = false
                  },
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Text(text = santri.nama, style = MaterialTheme.typography.titleSmall)
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text =
                      "${santri.gender} • Madin: ${santri.kelasMadrasah} • Formal: ${santri.kelasFormal} • ${santri.kamar}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UstadzPickerField(
  selectedUstadz: Ustadz?,
  ustadzList: List<Ustadz>,
  onSelect: (Ustadz) -> Unit,
) {
  var showSheet by remember { mutableStateOf(false) }
  var query by remember { mutableStateOf("") }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(16.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable { showSheet = true }
        .testTag("ustadz_picker_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        Icons.Rounded.PersonSearch,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(26.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = selectedUstadz?.nama ?: "Pilih Ustadz / Guru Madin",
          style = MaterialTheme.typography.titleSmall,
          color =
            if (selectedUstadz != null) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text =
            if (selectedUstadz != null)
              "${selectedUstadz.mapelMadin} • ${selectedUstadz.kelasAjar}"
            else if (ustadzList.isEmpty()) "Belum ada data ustadz. Tambahkan di tab Data Induk."
            else "Ketuk untuk memilih dari ${ustadzList.size} guru madin",
          style = MaterialTheme.typography.bodySmall,
          color =
            if (selectedUstadz != null) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }

  if (showSheet) {
    ModalBottomSheet(onDismissRequest = { showSheet = false }) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(text = "Pilih Ustadz / Guru Madin", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Cari nama ustadz, kitab, atau kelas...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        val filtered =
          remember(ustadzList, query) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) ustadzList
            else
              ustadzList.filter {
                it.nama.lowercase().contains(q) ||
                  it.mapelMadin.lowercase().contains(q) ||
                  it.kelasAjar.lowercase().contains(q)
              }
          }
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(340.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filtered, key = { it.id }) { ustadz ->
            Card(
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
              modifier =
                Modifier.fillMaxWidth().clickable {
                  onSelect(ustadz)
                  showSheet = false
                },
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(text = ustadz.nama, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${ustadz.mapelMadin} • ${ustadz.kelasAjar} (${ustadz.jadwalHari ?: "Setiap hari"})",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}
