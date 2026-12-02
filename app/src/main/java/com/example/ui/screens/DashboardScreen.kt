package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppConfig
import com.example.data.CustomFeature
import com.example.data.JenisLaporan
import com.example.data.LaporanKegiatan
import com.example.data.Santri
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.Ustadz
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusChip

@Composable
fun DashboardScreen(
  profile: UserProfile?,
  isKiai: Boolean,
  config: AppConfig,
  laporanList: List<LaporanKegiatan>,
  santriList: List<Santri>,
  ustadzList: List<Ustadz>,
  customFeatures: List<CustomFeature>,
  onOpenForm: (String) -> Unit,
  onOpenCustomFeature: (CustomFeature) -> Unit,
  onOpenKiaiAdmin: () -> Unit,
  onOpenRekap: () -> Unit,
  onSeedSampleData: () -> Unit,
) {
  val roleEnum = if (isKiai) UserRole.KIAI else UserRole.PENGURUS

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(178.dp)
            .clip(RoundedCornerShape(24.dp))
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_pesantren_banner_1796214391929),
          contentDescription = "Banner Pondok Pesantren Hidayatul Mutaallimin",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color(0x3305291E), Color(0xDF05291E))
                )
              )
        )
        Column(
          modifier = Modifier.fillMaxSize().padding(18.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = MaterialTheme.colorScheme.secondary,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = "TP ${config.tahunPelajaran}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            RoleBadge(role = roleEnum)
          }

          Column {
            Text(
              text = config.namaPondok,
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text =
                "Assalamu'alaikum, ${profile?.displayName ?: "Pengurus"} • ${profile?.jabatan ?: ""}",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFFE5F4EE),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // Ringkasan Cepat
    item {
      val kontrolCount = laporanList.count { it.jenisLaporan == JenisLaporan.KONTROL_MALAM.key }
      val ustadzIssue =
        laporanList.count {
          it.jenisLaporan == JenisLaporan.ABSEN_USTADZ.key &&
            !it.statusUtama.equals("Hadir", ignoreCase = true)
        }
      val santriIzin =
        laporanList.count {
          it.jenisLaporan in
            listOf(
              JenisLaporan.IZIN_PULANG.key,
              JenisLaporan.PULANG_SAKIT.key,
              JenisLaporan.SAKIT_PONDOK.key,
            ) && !it.statusUtama.contains("Sudah", ignoreCase = true)
        }
      val pelanggaranCount = laporanList.count { it.jenisLaporan == JenisLaporan.PELANGGARAN.key }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatMiniCard(
          label = if (isKiai) "Total Rekap" else "Laporan Saya",
          value = laporanList.size.toString(),
          modifier = Modifier.weight(1f),
        )
        StatMiniCard(
          label = "Kontrol Malam",
          value = kontrolCount.toString(),
          modifier = Modifier.weight(1f),
        )
        StatMiniCard(
          label = "Izin/Sakit Aktif",
          value = santriIzin.toString(),
          modifier = Modifier.weight(1f),
        )
        StatMiniCard(
          label = "Ustadz/Pelangg.",
          value = "${ustadzIssue + pelanggaranCount}",
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Panel Khusus Kiai
    if (isKiai) {
      item {
        Card(
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            ),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Rounded.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Kendali Penuh Kiai / Pengasuh",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                "Atur modul aktif, tambah fitur kegiatan baru, kelola peran pengurus, dan tinjau seluruh catatan pengurus.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = onOpenKiaiAdmin,
                modifier = Modifier.weight(1f).testTag("open_kiai_admin_button"),
              ) {
                Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Atur & Tambah Fitur")
              }
              if (santriList.isEmpty() && ustadzList.isEmpty()) {
                OutlinedButton(
                  onClick = onSeedSampleData,
                  modifier = Modifier.testTag("seed_sample_button"),
                ) {
                  Text("Isi Data Awal")
                }
              }
            }
          }
        }
      }
    }

    // Menu Kegiatan Utama
    item {
      Text(
        text = "Menu Absensi & Kegiatan",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (config.absenUstadzEnabled) {
          MenuFeatureCard(
            icon = Icons.Rounded.School,
            title = "Absen Ustadz / Guru Madin",
            subtitle = "Catat kehadiran, alpa, izin/sakit & foto bukti (${ustadzList.size} guru)",
            onClick = { onOpenForm("form_absen_ustadz") },
            testTag = "menu_absen_ustadz",
          )
        }
        if (config.rondaEnabled) {
          MenuFeatureCard(
            icon = Icons.Rounded.Security,
            title = "Ronda / Piket Jaga Malam",
            subtitle = "Absensi petugas piket malam sesuai pos & jadwal",
            onClick = { onOpenForm("form_ronda") },
            testTag = "menu_ronda",
          )
        }
        if (config.kontrolMalamEnabled) {
          MenuFeatureCard(
            icon = Icons.Rounded.NightlightRound,
            title = "Kontrol Malam Pondok",
            subtitle = "Checklist 6 titik kondusif malam, foto bukti & amanah pengasuh",
            onClick = { onOpenForm("form_kontrol_malam") },
            testTag = "menu_kontrol_malam",
          )
        }
        if (config.izinSantriEnabled) {
          MenuFeatureCard(
            icon = Icons.Rounded.LocalHospital,
            title = "Izin Pulang & Santri Sakit",
            subtitle = "Pulang ke rumah, pulang sakit, lama hari & sakit di pondok",
            onClick = { onOpenForm("form_izin_sakit") },
            testTag = "menu_izin_sakit",
          )
        }
        if (config.pelanggaranEnabled) {
          MenuFeatureCard(
            icon = Icons.Rounded.Gavel,
            title = "Pelanggaran Santri",
            subtitle = "Catat nama santri dari data induk, jenis pelanggaran & ta'zir",
            onClick = { onOpenForm("form_pelanggaran") },
            testTag = "menu_pelanggaran",
          )
        }
      }
    }

    // Fitur Tambahan dari Kiai
    val activeCustom = customFeatures.filter { it.active }
    if (activeCustom.isNotEmpty()) {
      item {
        Text(
          text = "Menu Tambahan dari Kiai",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      items(activeCustom, key = { it.id }) { feature ->
        MenuFeatureCard(
          icon = Icons.Rounded.AutoAwesome,
          title = feature.judul,
          subtitle =
            "${feature.kategori} • ${feature.deskripsi?.ifBlank { "Isi laporan kegiatan" } ?: "Isi laporan kegiatan"}",
          onClick = { onOpenCustomFeature(feature) },
          testTag = "menu_custom_${feature.id}",
        )
      }
    }

    // Catatan Terbaru
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isKiai) "Catatan Terbaru Pengurus" else "Catatan Terakhir Anda",
          style = MaterialTheme.typography.titleLarge,
        )
        Text(
          text = "Lihat Semua",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.clickable(onClick = onOpenRekap).padding(8.dp),
        )
      }
    }

    if (laporanList.isEmpty()) {
      item {
        EmptyStateCard(
          title = "Belum Ada Catatan Laporan",
          subtitle =
            "Pilih salah satu menu absensi atau kontrol malam di atas untuk mulai mencatat kegiatan pondok.",
        )
      }
    } else {
      items(laporanList.take(5), key = { it.id }) { item ->
        LaporanSummaryRow(item = item, showPengurus = isKiai, onClick = onOpenRekap)
      }
    }
  }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun MenuFeatureCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(18.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.size(46.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun LaporanSummaryRow(
  item: LaporanKegiatan,
  showPengurus: Boolean,
  onClick: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(16.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = item.customFeatureJudul ?: item.jenisEnum.label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
        StatusChip(status = item.statusUtama)
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = item.targetNama,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!item.targetKelas.isNullOrBlank()) {
        Text(
          text = item.targetKelas,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (item.catatan.isNotBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = item.catatan,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            buildString {
              append("${item.tanggalLabel} • ${item.waktuLabel}")
              if (showPengurus) append(" • Oleh ${item.pengurusNama}")
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (item.ditinjauKiai) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.AutoMirrored.Rounded.FactCheck,
              contentDescription = "Sudah ditinjau Pengasuh",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Ditinjau",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
