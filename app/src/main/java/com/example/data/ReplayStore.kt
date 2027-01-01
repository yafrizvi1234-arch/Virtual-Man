package com.example.data

import android.content.Context
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists Virtual Man replay sessions and non-sensitive step screenshots strictly inside
 * app-private internal storage (filesDir/replays). Excluded from cloud backups.
 */
class ReplayStore(context: Context) {

  private val rootDir: File = File(context.applicationContext.filesDir, REPLAYS_DIR).apply {
    mkdirs()
  }

  private fun safeSessionDir(sessionId: String): File? {
    val sanitized = sessionId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
    if (sanitized.isBlank() || sanitized != sessionId) return null
    val candidate = File(rootDir, sanitized).canonicalFile
    val rootCanonical = rootDir.canonicalFile.path + File.separator
    return if (candidate.path.startsWith(rootCanonical)) candidate else null
  }

  fun saveStepScreenshot(sessionId: String, stepNumber: Int, jpegBytes: ByteArray): String? {
    val sessionDir = safeSessionDir(sessionId) ?: return null
    sessionDir.mkdirs()
    val safeStep = stepNumber.coerceIn(0, 999)
    val file = File(sessionDir, "step_${safeStep.toString().padStart(2, '0')}.jpg").canonicalFile
    if (!file.path.startsWith(sessionDir.canonicalPath + File.separator)) return null
    return runCatching {
      file.writeBytes(jpegBytes)
      file.absolutePath
    }.getOrNull()
  }

  fun saveSession(session: ReplaySession) {
    val sessionDir = safeSessionDir(session.sessionId) ?: return
    sessionDir.mkdirs()
    val json = sessionToJson(session)
    val manifest = File(sessionDir, MANIFEST_FILE)
    runCatching {
      manifest.writeText(json.toString())
      pruneOldSessions()
    }
  }

  fun loadAllSessions(): List<ReplaySession> {
    val dirs = rootDir.listFiles { file -> file.isDirectory } ?: return emptyList()
    return dirs.mapNotNull { dir ->
      val manifest = File(dir, MANIFEST_FILE)
      if (!manifest.exists()) return@mapNotNull null
      runCatching {
        jsonToSession(JSONObject(manifest.readText()))
      }.getOrNull()
    }.sortedByDescending { it.startedAtMs }
  }

  fun deleteSession(sessionId: String) {
    val sessionDir = safeSessionDir(sessionId) ?: return
    runCatching { sessionDir.deleteRecursively() }
  }

  fun clearAllSessions() {
    runCatching {
      rootDir.listFiles()?.forEach { it.deleteRecursively() }
    }
  }

  private fun pruneOldSessions() {
    val sessions = loadAllSessions()
    if (sessions.size <= MAX_SESSIONS) return
    sessions.drop(MAX_SESSIONS).forEach { old ->
      deleteSession(old.sessionId)
    }
  }

  private fun sessionToJson(session: ReplaySession): JSONObject {
    val stepsArr = JSONArray()
    session.steps.forEach { step ->
      stepsArr.put(
        JSONObject().apply {
          put("stepNumber", step.stepNumber)
          put("timestampMs", step.timestampMs)
          put("actionType", step.actionType)
          put("targetLabel", step.targetLabel)
          put("commentBn", step.commentBn)
          put("appName", step.appName)
          if (step.normalizedTapX != null) put("normalizedTapX", step.normalizedTapX.toDouble())
          if (step.normalizedTapY != null) put("normalizedTapY", step.normalizedTapY.toDouble())
          if (step.screenshotPath != null) put("screenshotPath", step.screenshotPath)
          put("screenshotSkippedSensitive", step.screenshotSkippedSensitive)
          put("requiredPermission", step.requiredPermission)
        }
      )
    }
    return JSONObject().apply {
      put("sessionId", session.sessionId)
      put("task", session.task)
      put("startedAtMs", session.startedAtMs)
      if (session.endedAtMs != null) put("endedAtMs", session.endedAtMs)
      put("statusLabelBn", session.statusLabelBn)
      put("finalCommentBn", session.finalCommentBn)
      put("steps", stepsArr)
    }
  }

  private fun jsonToSession(json: JSONObject): ReplaySession {
    val stepsArr = json.optJSONArray("steps") ?: JSONArray()
    val steps = buildList {
      for (i in 0 until stepsArr.length()) {
        val obj = stepsArr.optJSONObject(i) ?: continue
        val path = obj.optString("screenshotPath").takeIf { it.isNotBlank() && isInsideRoot(it) }
        add(
          ReplayStep(
            stepNumber = obj.optInt("stepNumber", i + 1),
            timestampMs = obj.optLong("timestampMs", 0L),
            actionType = obj.optString("actionType", "tap"),
            targetLabel = obj.optString("targetLabel", ""),
            commentBn = obj.optString("commentBn", ""),
            appName = obj.optString("appName", ""),
            normalizedTapX = if (obj.has("normalizedTapX")) obj.optDouble("normalizedTapX").toFloat() else null,
            normalizedTapY = if (obj.has("normalizedTapY")) obj.optDouble("normalizedTapY").toFloat() else null,
            screenshotPath = path,
            screenshotSkippedSensitive = obj.optBoolean("screenshotSkippedSensitive", false),
            requiredPermission = obj.optBoolean("requiredPermission", false),
          )
        )
      }
    }
    return ReplaySession(
      sessionId = json.optString("sessionId"),
      task = json.optString("task"),
      startedAtMs = json.optLong("startedAtMs"),
      endedAtMs = if (json.has("endedAtMs")) json.optLong("endedAtMs") else null,
      statusLabelBn = json.optString("statusLabelBn"),
      finalCommentBn = json.optString("finalCommentBn"),
      steps = steps,
    )
  }

  private fun isInsideRoot(absolutePath: String): Boolean {
    return runCatching {
      val file = File(absolutePath).canonicalFile
      val rootPrefix = rootDir.canonicalFile.path + File.separator
      file.path.startsWith(rootPrefix) && file.exists()
    }.getOrDefault(false)
  }

  companion object {
    private const val REPLAYS_DIR = "replays"
    private const val MANIFEST_FILE = "manifest.json"
    private const val MAX_SESSIONS = 12
  }
}
