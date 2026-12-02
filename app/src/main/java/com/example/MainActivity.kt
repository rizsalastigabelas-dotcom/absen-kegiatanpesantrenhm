package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppConfig
import com.example.data.CustomFeature
import com.example.data.PesantrenRepository
import com.example.data.PondokConstants
import com.example.data.UserRole
import com.example.ui.PesantrenViewModel
import com.example.ui.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AbsenUstadzFormScreen
import com.example.ui.screens.CustomFeatureFormScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.IzinSakitSantriFormScreen
import com.example.ui.screens.KiaiAdminScreen
import com.example.ui.screens.KontrolMalamFormScreen
import com.example.ui.screens.MasterDataScreen
import com.example.ui.screens.PelanggaranSantriFormScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RekapScreen
import com.example.ui.screens.RondaMalamFormScreen
import com.example.ui.theme.PesantrenTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      PesantrenTheme {
        AppRoot()
      }
    }
  }
}

@Composable
fun AppRoot() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    val uid = user.uid
    val isBootstrapped =
      user.email.equals(PondokConstants.BOOTSTRAPPED_KIAI_EMAIL, ignoreCase = true) &&
        user.isEmailVerified
    key(uid) {
      PesantrenMainApp(currentUserId = uid, isBootstrappedKiai = isBootstrapped)
    }
  }
}

@Composable
fun PesantrenMainApp(currentUserId: String, isBootstrappedKiai: Boolean) {
  val viewModel: PesantrenViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            PesantrenViewModel(
              repository = PesantrenRepository(db),
              currentUserId = currentUserId,
              isBootstrappedKiai = isBootstrappedKiai,
            )
          }
        },
    )

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val configState by viewModel.appConfigState.collectAsStateWithLifecycle()
  val santriState by viewModel.santriState.collectAsStateWithLifecycle()
  val ustadzState by viewModel.ustadzState.collectAsStateWithLifecycle()
  val jadwalState by viewModel.jadwalPiketState.collectAsStateWithLifecycle()
  val customFeaturesState by viewModel.customFeaturesState.collectAsStateWithLifecycle()
  val laporanState by viewModel.laporanState.collectAsStateWithLifecycle()
  val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()

  LaunchedEffect(actionMessage) {
    val msg = actionMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  val profile = (profileState as? UiState.Success)?.data
  val isKiai = isBootstrappedKiai || profile?.roleEnum == UserRole.KIAI
  val config = (configState as? UiState.Success)?.data ?: AppConfig()
  val santriList = (santriState as? UiState.Success)?.data ?: emptyList()
  val ustadzList = (ustadzState as? UiState.Success)?.data ?: emptyList()
  val jadwalList = (jadwalState as? UiState.Success)?.data ?: emptyList()
  val customFeatures = (customFeaturesState as? UiState.Success)?.data ?: emptyList()
  val laporanList = (laporanState as? UiState.Success)?.data ?: emptyList()
  val allUsers = (allUsersState as? UiState.Success)?.data ?: emptyList()

  val pengurusNama = profile?.displayName?.ifBlank { "Pengurus" } ?: "Pengurus"

  var currentTab by remember { mutableIntStateOf(0) }
  var activeSubRoute by remember { mutableStateOf<String?>(null) }
  var activeCustomFeature by remember { mutableStateOf<CustomFeature?>(null) }

  val errorMessages =
    listOfNotNull(
      (profileState as? UiState.Error)?.message,
      (laporanState as? UiState.Error)?.message,
      (santriState as? UiState.Error)?.message,
    )

  if (activeSubRoute != null) {
    Box(modifier = Modifier.fillMaxSize()) {
      when (activeSubRoute) {
        "form_absen_ustadz" ->
          AbsenUstadzFormScreen(
            pengurusNama = pengurusNama,
            ustadzList = ustadzList,
            isBusy = isBusy,
            onWarning = { viewModel.postMessage(it) },
            onSubmit = { lap ->
              viewModel.submitLaporan(lap, config.kiaiUids) { activeSubRoute = null }
            },
            onBack = { activeSubRoute = null },
          )
        "form_ronda" ->
          RondaMalamFormScreen(
            pengurusNama = pengurusNama,
            jadwalList = jadwalList,
            santriList = santriList,
            isBusy = isBusy,
            onWarning = { viewModel.postMessage(it) },
            onSubmit = { lap ->
              viewModel.submitLaporan(lap, config.kiaiUids) { activeSubRoute = null }
            },
            onBack = { activeSubRoute = null },
          )
        "form_kontrol_malam" ->
          KontrolMalamFormScreen(
            pengurusNama = pengurusNama,
            isBusy = isBusy,
            onWarning = { viewModel.postMessage(it) },
            onSubmit = { lap ->
              viewModel.submitLaporan(lap, config.kiaiUids) { activeSubRoute = null }
            },
            onBack = { activeSubRoute = null },
          )
        "form_izin_sakit" ->
          IzinSakitSantriFormScreen(
            pengurusNama = pengurusNama,
            santriList = santriList,
            isBusy = isBusy,
            onWarning = { viewModel.postMessage(it) },
            onSubmit = { lap ->
              viewModel.submitLaporan(lap, config.kiaiUids) { activeSubRoute = null }
            },
            onBack = { activeSubRoute = null },
          )
        "form_pelanggaran" ->
          PelanggaranSantriFormScreen(
            pengurusNama = pengurusNama,
            santriList = santriList,
            isBusy = isBusy,
            onWarning = { viewModel.postMessage(it) },
            onSubmit = { lap ->
              viewModel.submitLaporan(lap, config.kiaiUids) { activeSubRoute = null }
            },
            onBack = { activeSubRoute = null },
          )
        "form_custom" -> {
          val feat = activeCustomFeature
          if (feat != null) {
            CustomFeatureFormScreen(
              feature = feat,
              pengurusNama = pengurusNama,
              santriList = santriList,
              isBusy = isBusy,
              onWarning = { viewModel.postMessage(it) },
              onSubmit = { lap ->
                viewModel.submitLaporan(lap, config.kiaiUids) {
                  activeCustomFeature = null
                  activeSubRoute = null
                }
              },
              onBack = {
                activeCustomFeature = null
                activeSubRoute = null
              },
            )
          }
        }
        "kiai_admin" ->
          KiaiAdminScreen(
            config = config,
            customFeatures = customFeatures,
            allUsers = allUsers,
            isBootstrappedKiai = isBootstrappedKiai,
            onSaveConfig = { viewModel.saveAppConfig(it) },
            onSaveCustomFeature = { viewModel.saveCustomFeature(it) },
            onDeleteCustomFeature = { viewModel.deleteCustomFeature(it) },
            onUpdateUserRole = { u, role, active, jab ->
              viewModel.updateUserRoleAndStatus(u, role, active, jab, config)
            },
            onBack = { activeSubRoute = null },
          )
      }
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
      )
    }
    return
  }

  val navItems = listOf(
    Triple("Beranda", Icons.Rounded.Home, "nav_beranda"),
    Triple("Rekap", Icons.Rounded.Assessment, "nav_rekap"),
    Triple("Data Induk", Icons.Rounded.Groups, "nav_master"),
    Triple("Profil", Icons.Rounded.Person, "nav_profil"),
  )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            navItems.forEachIndexed { index, (label, icon, tag) ->
              NavigationBarItem(
                selected = currentTab == index,
                onClick = { currentTab = index },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                modifier = Modifier.testTag(tag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail {
            navItems.forEachIndexed { index, (label, icon, tag) ->
              NavigationRailItem(
                selected = currentTab == index,
                onClick = { currentTab = index },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                modifier = Modifier.testTag(tag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          if (profileState is UiState.Loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          } else {
            when (currentTab) {
              0 ->
                DashboardScreen(
                  profile = profile,
                  isKiai = isKiai,
                  config = config,
                  laporanList = laporanList,
                  santriList = santriList,
                  ustadzList = ustadzList,
                  customFeatures = customFeatures,
                  onOpenForm = { route -> activeSubRoute = route },
                  onOpenCustomFeature = { feat ->
                    activeCustomFeature = feat
                    activeSubRoute = "form_custom"
                  },
                  onOpenKiaiAdmin = { activeSubRoute = "kiai_admin" },
                  onOpenRekap = { currentTab = 1 },
                  onSeedSampleData = { viewModel.seedSampleMasterData() },
                )
              1 ->
                RekapScreen(
                  isKiai = isKiai,
                  laporanList = laporanList,
                  onUpdateStatusPengurus = { id, statusBaru, catatanBaru, tglKembali ->
                    viewModel.updateLaporanStatusOlehPengurus(id, statusBaru, catatanBaru, tglKembali)
                  },
                  onReviewKiai = { id, ditinjau, catatanKiai ->
                    viewModel.reviewLaporanOlehKiai(id, ditinjau, catatanKiai)
                  },
                  onDeleteLaporan = { id -> viewModel.deleteLaporan(id) },
                )
              2 ->
                MasterDataScreen(
                  isKiai = isKiai,
                  santriList = santriList,
                  ustadzList = ustadzList,
                  jadwalList = jadwalList,
                  onSaveSantri = { viewModel.saveSantri(it) },
                  onDeleteSantri = { viewModel.deleteSantri(it) },
                  onSaveUstadz = { viewModel.saveUstadz(it) },
                  onDeleteUstadz = { viewModel.deleteUstadz(it) },
                  onSaveJadwal = { viewModel.saveJadwalPiket(it) },
                  onDeleteJadwal = { viewModel.deleteJadwalPiket(it) },
                )
              else ->
                ProfileScreen(
                  profile = profile,
                  isKiai = isKiai,
                  onSaveProfile = { name, jab -> viewModel.updateOwnProfile(name, jab) },
                  onOpenKiaiAdmin = { activeSubRoute = "kiai_admin" },
                  onSignOut = { signOut(credentialManager, scope) },
                )
            }
          }

          if (errorMessages.isNotEmpty()) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(12.dp),
            ) {
              Text(
                text = errorMessages.first(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      }
    }
  }
}
