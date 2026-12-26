package id.ritmafit.app

import id.ritmafit.app.data.DemoDataSeeder
import id.ritmafit.app.engine.GpxTcxCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GpxTcxCodecTest {

    @Test
    fun parseAndRoundTripGpxAndTcx() {
        val approxM = GpxTcxCodec.haversineDistanceM(-6.20, 106.80, -6.21, 106.80)
        assertTrue(approxM in 1100.0..1120.0)

        val xml = """<?xml version="1.0" encoding="UTF-8"?>
<gpx version="1.1" creator="Test">
  <trk>
    <name>Lari Pagi GBK</name>
    <trkseg>
      <trkpt lat="-6.2180" lon="106.8020"><ele>10.0</ele><time>2026-12-20T06:00:00Z</time></trkpt>
      <trkpt lat="-6.2230" lon="106.8020"><ele>16.0</ele><time>2026-12-20T06:04:00Z</time></trkpt>
      <trkpt lat="-6.2280" lon="106.8020"><ele>14.0</ele><time>2026-12-20T06:08:00Z</time></trkpt>
    </trkseg>
  </trk>
</gpx>"""

        val res = GpxTcxCodec.parseGpx(xml, weightKg = 70.0, profileId = "prof_test")
        assertTrue(res is GpxTcxCodec.ParseResult.Success)
        val ok = res as GpxTcxCodec.ParseResult.Success
        assertEquals("Lari Pagi GBK", ok.session.title)
        assertTrue(ok.session.distanceKm in 1.0..1.2)
        assertEquals(480, ok.session.durationSec)
        assertEquals(6, ok.session.elevationGainM)

        val gpxOut = GpxTcxCodec.generateGpx(ok.session)
        assertTrue(GpxTcxCodec.parseGpx(gpxOut, 70.0, "prof_test") is GpxTcxCodec.ParseResult.Success)

        val tcxOut = GpxTcxCodec.generateTcx(ok.session)
        val tcxIn = GpxTcxCodec.parseTcx(tcxOut, 70.0, "prof_test")
        assertTrue(tcxIn is GpxTcxCodec.ParseResult.Success)
    }

    @Test
    fun handlesCorruptAndNoTimestampFiles() {
        assertTrue(GpxTcxCodec.parseGpx("") is GpxTcxCodec.ParseResult.Error)
        assertTrue(GpxTcxCodec.parseGpx("<html>not gpx</html>") is GpxTcxCodec.ParseResult.Error)
        assertTrue(GpxTcxCodec.parseGpx("<gpx><trkpt invalid='1'/></gpx>") is GpxTcxCodec.ParseResult.Error)

        val noTime = GpxTcxCodec.parseGpx("<gpx><trkpt lat='-6.20' lon='106.80'/><trkpt lat='-6.21' lon='106.80'/></gpx>", 70.0)
        assertTrue(noTime is GpxTcxCodec.ParseResult.Success)
        assertTrue((noTime as GpxTcxCodec.ParseResult.Success).durationEstimated)

        val demo = DemoDataSeeder.createDemoPayload("2026-12-22")
        val json = GpxTcxCodec.encodeBackupJson(demo)
        val decoded = GpxTcxCodec.decodeBackupJson(json)
        assertTrue(decoded.isSuccess)
        assertEquals(2, decoded.getOrThrow().profiles.size)
        assertTrue(GpxTcxCodec.decodeBackupJson("{broken").isFailure)
    }

    @Test
    fun singleProfileBackupRoundTripSanitizesBomAndOrphans() {
        val demo = DemoDataSeeder.createDemoPayload("2026-12-25")
        val target = demo.profiles.first()
        val singlePayload = demo.copy(
            schemaVersion = 3,
            backupScope = "profile",
            activeProfileId = target.id,
            profiles = listOf(target)
        )
        // Intentionally encode with logs from BOTH profiles + UTF-8 BOM prefix
        val rawWithBom = "\uFEFF" + GpxTcxCodec.encodeBackupJson(singlePayload)
        val decoded = GpxTcxCodec.decodeBackupJson(rawWithBom).getOrThrow()

        assertEquals("profile", decoded.backupScope)
        assertEquals(1, decoded.profiles.size)
        assertEquals(target.id, decoded.activeProfileId)
        assertTrue(decoded.weightLogs.all { it.profileId == target.id })
        assertTrue(decoded.workouts.all { it.profileId == target.id })
        assertTrue(decoded.intakeLogs.all { it.profileId == target.id })
        assertTrue(decoded.schedules.all { it.profileId == target.id })

        // Reject unrelated JSON apps cleanly
        val foreign = """{"app":"OtherApp","profiles":[{"id":"p1","name":"Test"}]}"""
        assertTrue(GpxTcxCodec.decodeBackupJson(foreign).isFailure)

        // Clean filename generation
        assertEquals(
            "ritmafit_profil_muslim_abdul_2026-12-25.json",
            GpxTcxCodec.buildBackupFilename("profile", "Muslim Abdul!", "2026-12-25")
        )
        assertEquals(
            "ritmafit_backup_2026-12-25.json",
            GpxTcxCodec.buildBackupFilename("all", "Muslim", "2026-12-25")
        )
    }
}
