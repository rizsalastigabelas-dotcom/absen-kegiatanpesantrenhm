package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.RoleBadge

@Composable
fun ProfileScreen(
  profile: UserProfile?,
  isKiai: Boolean,
  onSaveProfile: (displayName: String, jabatan: String) -> Unit,
  onOpenKiaiAdmin: () -> Unit,
  onSignOut: () -> Unit,
) {
  var displayName by remember(profile) { mutableStateOf(profile?.displayName ?: "") }
  var jabatan by remember(profile) { mutableStateOf(profile?.jabatan ?: "") }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(text = "Profil Akun & Pengaturan", style = MaterialTheme.typography.headlineSmall)

    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RoleBadge(role = if (isKiai) UserRole.KIAI else UserRole.PENGURUS)
        Text(
          text = profile?.email ?: "-",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = displayName,
          onValueChange = { displayName = it },
          label = { Text("Nama Tampilan") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = jabatan,
          onValueChange = { jabatan = it },
          label = { Text("Jabatan Kepengurusan") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = { onSaveProfile(displayName, jabatan) },
          enabled = displayName.isNotBlank() && jabatan.isNotBlank(),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Save, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Simpan Perubahan Profil")
        }
      }
    }

    if (isKiai) {
      OutlinedButton(
        onClick = onOpenKiaiAdmin,
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Buka Panel Kontrol Kiai")
      }
    }

    Button(
      onClick = onSignOut,
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Keluar dari Akun")
    }
  }
}
