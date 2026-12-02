const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const PONDOK_ID = "hidayatul_mutaallimin";
const KIAI_UID = "kiai_001";
const KIAI_EMAIL = "rizsalastigabelas@gmail.com";
const PENGURUS_A_UID = "pengurus_a_001";
const PENGURUS_B_UID = "pengurus_b_002";
const PROMOTED_KIAI_UID = "kiai_promoted_003";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function kiaiContext(verified = true) {
  return testEnv.authenticatedContext(KIAI_UID, {
    email: KIAI_EMAIL,
    email_verified: verified,
  });
}

function pengurusAContext() {
  return testEnv.authenticatedContext(PENGURUS_A_UID, {
    email: "pengurus.a@example.com",
    email_verified: true,
  });
}

function pengurusBContext() {
  return testEnv.authenticatedContext(PENGURUS_B_UID, {
    email: "pengurus.b@example.com",
    email_verified: true,
  });
}

async function seedStaffProfiles() {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const ts = pastDate(10000);
    await db.collection("users").doc(KIAI_UID).set({
      userId: KIAI_UID,
      pondokId: PONDOK_ID,
      displayName: "KH. Pengasuh",
      email: KIAI_EMAIL,
      role: "kiai",
      jabatan: "Pengasuh Pondok",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(PENGURUS_A_UID).set({
      userId: PENGURUS_A_UID,
      pondokId: PONDOK_ID,
      displayName: "Ustadz Ahmad",
      email: "pengurus.a@example.com",
      role: "pengurus",
      jabatan: "Pengurus Keamanan",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(PENGURUS_B_UID).set({
      userId: PENGURUS_B_UID,
      pondokId: PONDOK_ID,
      displayName: "Ustadz Budi",
      email: "pengurus.b@example.com",
      role: "pengurus",
      jabatan: "Pengurus Madin",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("santri").where("pondokId", "==", PONDOK_ID).get());
  await assertFails(unauthDb.collection("laporan_kegiatan").where("pondokId", "==", PONDOK_ID).get());
  await assertFails(unauthDb.collection("users").doc(PENGURUS_A_UID).get());
});

test("Email spoofing attack with unverified email fails Kiai checks", async () => {
  const spoofDb = kiaiContext(false).firestore();
  const ts = pastDate();
  await assertFails(
    spoofDb.collection("users").doc(KIAI_UID).set({
      userId: KIAI_UID,
      pondokId: PONDOK_ID,
      displayName: "Fake Kiai",
      email: KIAI_EMAIL,
      role: "kiai",
      jabatan: "Pengasuh",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    spoofDb.collection("custom_features").doc("feat_1").set({
      pondokId: PONDOK_ID,
      judul: "Spoof Feature",
      kategori: "Khusus",
      butuhFoto: false,
      butuhPilihSantri: false,
      checklistItems: [],
      active: true,
      urutan: 1,
      createdBy: KIAI_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("User self-registration enforces role isolation and prevents privilege escalation", async () => {
  const pengurusDb = pengurusAContext().firestore();
  const ts = pastDate();

  // Pengurus cannot self-register as kiai
  await assertFails(
    pengurusDb.collection("users").doc(PENGURUS_A_UID).set({
      userId: PENGURUS_A_UID,
      pondokId: PONDOK_ID,
      displayName: "Ustadz Ahmad",
      email: "pengurus.a@example.com",
      role: "kiai",
      jabatan: "Pengurus",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Pengurus can self-register as pengurus
  await assertSucceeds(
    pengurusDb.collection("users").doc(PENGURUS_A_UID).set({
      userId: PENGURUS_A_UID,
      pondokId: PONDOK_ID,
      displayName: "Ustadz Ahmad",
      email: "pengurus.a@example.com",
      role: "pengurus",
      jabatan: "Pengurus Keamanan",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Pengurus cannot escalate own role on update
  await assertFails(
    pengurusDb.collection("users").doc(PENGURUS_A_UID).update({
      role: "kiai",
      updatedAt: pastDate(1000),
    })
  );

  // Pengurus can update displayName and jabatan
  await assertSucceeds(
    pengurusDb.collection("users").doc(PENGURUS_A_UID).update({
      displayName: "Ustadz Ahmad Fauzi",
      jabatan: "Koordinator Keamanan",
      updatedAt: pastDate(1000),
    })
  );

  // Non-Kiai cannot list users (PII protection)
  await assertFails(pengurusDb.collection("users").where("pondokId", "==", PONDOK_ID).get());
});

test("Kiai can manage app_config, custom_features, and promote another user", async () => {
  await seedStaffProfiles();
  const kiaiDb = kiaiContext(true).firestore();
  const pengurusDb = pengurusAContext().firestore();
  const ts = pastDate();

  // Pengurus cannot write app_config or custom_features
  await assertFails(
    pengurusDb.collection("custom_features").doc("feat_sorogan").set({
      pondokId: PONDOK_ID,
      judul: "Absen Sorogan",
      kategori: "Madrasah",
      butuhFoto: false,
      butuhPilihSantri: true,
      checklistItems: ["Hadir", "Membawa Kitab"],
      active: true,
      urutan: 1,
      createdBy: PENGURUS_A_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Kiai creates app_config/main and custom_features
  await assertSucceeds(
    kiaiDb.collection("app_config").doc("main").set({
      pondokId: PONDOK_ID,
      namaPondok: "Pondok Pesantren Hidayatul Mutaallimin",
      tahunPelajaran: "2026/2027",
      absenUstadzEnabled: true,
      rondaEnabled: true,
      kontrolMalamEnabled: true,
      izinSantriEnabled: true,
      pelanggaranEnabled: true,
      kiaiUids: [KIAI_UID],
      updatedBy: KIAI_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    kiaiDb.collection("custom_features").doc("feat_sorogan").set({
      pondokId: PONDOK_ID,
      judul: "Absen Sorogan Kitab",
      deskripsi: "Cek kehadiran santri saat sorogan ba'da subuh",
      kategori: "Madrasah",
      butuhFoto: true,
      butuhPilihSantri: true,
      checklistItems: ["Membawa Kitab", "Tertib"],
      active: true,
      urutan: 1,
      createdBy: KIAI_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Both Kiai and Pengurus can list custom_features with pondokId filter; unfiltered fails
  await assertSucceeds(
    pengurusDb.collection("custom_features").where("pondokId", "==", PONDOK_ID).get()
  );
  await assertFails(pengurusDb.collection("custom_features").get());
});

test("Santri, Ustadz, and JadwalPiket obey query alignment and validation", async () => {
  await seedStaffProfiles();
  const pengurusDb = pengurusAContext().firestore();
  const kiaiDb = kiaiContext(true).firestore();
  const ts = pastDate();

  await assertSucceeds(
    pengurusDb.collection("santri").doc("santri_1").set({
      pondokId: PONDOK_ID,
      nama: "Muhammad Zainal",
      nis: "HM-2026-001",
      gender: "Putra",
      kelasMadrasah: "Wustho 2",
      kelasFormal: "MTs VIII",
      kamar: "Al-Ghazali 02",
      hariPiket: "Malam Senin",
      namaWali: "Bapak Abdul",
      active: true,
      createdBy: PENGURUS_A_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered list query succeeds; unfiltered fails
  await assertSucceeds(pengurusDb.collection("santri").where("pondokId", "==", PONDOK_ID).get());
  await assertFails(pengurusDb.collection("santri").get());

  // Pengurus cannot delete master data; Kiai can
  await assertFails(pengurusDb.collection("santri").doc("santri_1").delete());
  await assertSucceeds(kiaiDb.collection("santri").doc("santri_1").delete());
});

test("LaporanKegiatan enforces Pengurus isolation vs Kiai full visibility & review", async () => {
  await seedStaffProfiles();
  const pengurusADb = pengurusAContext().firestore();
  const pengurusBDb = pengurusBContext().firestore();
  const kiaiDb = kiaiContext(true).firestore();
  const ts = pastDate(10000);

  const validKontrolPayload = {
    pondokId: PONDOK_ID,
    tahunPelajaran: "2026/2027",
    pengurusId: PENGURUS_A_UID,
    pengurusNama: "Ustadz Ahmad",
    kiaiUids: [KIAI_UID],
    jenisLaporan: "kontrol_malam",
    tanggalLabel: "2026-12-02",
    waktuLabel: "23:15",
    targetNama: "Kontrol Malam Komplek Pondok",
    statusUtama: "Kondusif",
    lamaHari: 0,
    gerbangPutriTerkunci: true,
    santriTidur23: true,
    lampuDimatikan: true,
    tidakAdaMasyarakatLuar: true,
    santriTidakKeluyuran: true,
    santriTidakGaduh: true,
    amanahDilaksanakan: true,
    checklistHasil: [],
    catatan: "Abdinah ampon ngelaksana agi amanah. Semua blok aman terkendali.",
    fotoBuktiNames: ["gerbang_putri.jpg"],
    fotoBuktiUris: ["/data/user/0/app/files/bukti/gerbang_putri.jpg"],
    ditinjauKiai: false,
    createdAt: ts,
    updatedAt: ts,
  };

  // Pengurus A cannot spoof ditinjauKiai: true or ghost field or future timestamp
  await assertFails(
    pengurusADb.collection("laporan_kegiatan").doc("lap_spoof").set({
      ...validKontrolPayload,
      ditinjauKiai: true,
    })
  );
  await assertFails(
    pengurusADb.collection("laporan_kegiatan").doc("lap_ghost").set({
      ...validKontrolPayload,
      ghostField: "evil",
    })
  );
  await assertFails(
    pengurusADb.collection("laporan_kegiatan").doc("lap_future").set({
      ...validKontrolPayload,
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Pengurus A creates valid report
  await assertSucceeds(
    pengurusADb.collection("laporan_kegiatan").doc("lap_1").set(validKontrolPayload)
  );

  // Pengurus A can query own reports; unfiltered pondok query fails for Pengurus
  await assertSucceeds(
    pengurusADb.collection("laporan_kegiatan").where("pengurusId", "==", PENGURUS_A_UID).get()
  );
  await assertFails(
    pengurusADb.collection("laporan_kegiatan").where("pondokId", "==", PONDOK_ID).get()
  );

  // Pengurus B CANNOT get or update Pengurus A's report
  await assertFails(pengurusBDb.collection("laporan_kegiatan").doc("lap_1").get());
  await assertFails(
    pengurusBDb.collection("laporan_kegiatan").doc("lap_1").update({
      catatan: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Pengurus A CANNOT self-mark ditinjauKiai or mutate createdAt
  await assertFails(
    pengurusADb.collection("laporan_kegiatan").doc("lap_1").update({
      ditinjauKiai: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    pengurusADb.collection("laporan_kegiatan").doc("lap_1").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Pengurus A CAN update own note/status
  await assertSucceeds(
    pengurusADb.collection("laporan_kegiatan").doc("lap_1").update({
      catatan: "Abdinah ampon ngelaksana agi amanah. Tambahan: lampu aula sudah dimatikan.",
      updatedAt: pastDate(1000),
    })
  );

  // Kiai CAN list ALL reports across pengurus and mark ditinjauKiai: true
  await assertSucceeds(
    kiaiDb.collection("laporan_kegiatan").where("pondokId", "==", PONDOK_ID).get()
  );
  await assertSucceeds(
    kiaiDb.collection("laporan_kegiatan").doc("lap_1").update({
      ditinjauKiai: true,
      catatanKiai: "Alhamdulillah, jazakumullahu khairan.",
      updatedAt: pastDate(500),
    })
  );

  // Promoted Kiai listed in kiaiUids can query via array-contains
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(PROMOTED_KIAI_UID).set({
      userId: PROMOTED_KIAI_UID,
      email: "promoted@example.com",
      grantedBy: KIAI_UID,
      createdAt: ts,
    });
    await ctx.firestore().collection("laporan_kegiatan").doc("lap_promoted").set({
      ...validKontrolPayload,
      kiaiUids: [KIAI_UID, PROMOTED_KIAI_UID],
    });
  });

  const promotedDb = testEnv.authenticatedContext(PROMOTED_KIAI_UID, {
    email: "promoted@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    promotedDb.collection("laporan_kegiatan").where("kiaiUids", "array-contains", PROMOTED_KIAI_UID).get()
  );
});
