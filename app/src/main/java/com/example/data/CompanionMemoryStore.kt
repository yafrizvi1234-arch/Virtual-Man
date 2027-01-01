package com.example.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/**
 * Strictly device-local storage for Virtual Man's dated long-term memory, user corrections,
 * mood/grudge state, virtual phone notes/to-dos, and user-sent gallery photos.
 */
class CompanionMemoryStore(context: Context) {

  private val filesDir = context.applicationContext.filesDir
  private val memoryFile = File(filesDir, "chat_memory.json")
  private val phoneFile = File(filesDir, "virtual_phone.json")
  private val galleryDir = File(filesDir, "gallery").apply { mkdirs() }

  fun todayDateString(): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())

  fun loadMemory(): CompanionMemory {
    if (!memoryFile.exists()) {
      return CompanionMemory(messages = listOf(initialGreeting()))
    }
    return runCatching {
      val obj = JSONObject(memoryFile.readText())
      val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
      val messages = buildList {
        for (i in 0 until msgsArr.length()) {
          val m = msgsArr.optJSONObject(i) ?: continue
          val imgPath = m.optString("imagePath").takeIf { it.isNotBlank() && isInsideGallery(it) }
          add(
            ChatMessage(
              id = m.optString("id"),
              isFromUser = m.optBoolean("isFromUser", false),
              text = m.optString("text"),
              timestampMs = m.optLong("timestampMs", 0L),
              emotion = FaceEmotion.fromWire(m.optString("emotion")),
              imagePath = imgPath,
            )
          )
        }
      }

      val facts = parseFactArray(obj.optJSONArray("userFacts"), defaultCorrection = false)
      val corrections = parseFactArray(obj.optJSONArray("corrections"), defaultCorrection = true)

      val lifeObj = obj.optJSONObject("innerLife")
      val innerLife = if (lifeObj != null) {
        InnerLifeState(
          energy = lifeObj.optInt("energy", 78).coerceIn(10, 100),
          loneliness = lifeObj.optInt("loneliness", 18).coerceIn(0, 100),
          bond = lifeObj.optInt("bond", 35).coerceIn(5, 100),
          lastInteractionMs = lifeObj.optLong("lastInteractionMs", System.currentTimeMillis()),
          currentActivityBn = lifeObj.optString("currentActivityBn", "দুধ চায়ের স্বপ্ন দেখছে…"),
          pokeCount = lifeObj.optInt("pokeCount", 0),
        )
      } else {
        InnerLifeState()
      }

      CompanionMemory(
        messages = if (messages.isEmpty()) listOf(initialGreeting()) else messages,
        userFacts = facts,
        corrections = corrections,
        currentEmotion = FaceEmotion.fromWire(obj.optString("currentEmotion")),
        grudgeLevel = obj.optInt("grudgeLevel", 0).coerceIn(0, 3),
        grudgeReasonBn = obj.optString("grudgeReasonBn", ""),
        ttsEnabled = obj.optBoolean("ttsEnabled", true),
        innerLife = innerLife,
      )
    }.getOrDefault(CompanionMemory(messages = listOf(initialGreeting())))
  }

  private fun parseFactArray(arr: JSONArray?, defaultCorrection: Boolean): List<MemoryFact> {
    if (arr == null) return emptyList()
    return buildList {
      for (i in 0 until arr.length()) {
        val rawObj = arr.optJSONObject(i)
        if (rawObj != null) {
          val text = rawObj.optString("text").trim()
          if (text.isNotEmpty()) {
            add(
              MemoryFact(
                text = text,
                dateStr = rawObj.optString("dateStr").ifBlank { todayDateString() },
                isCorrection = rawObj.optBoolean("isCorrection", defaultCorrection),
              )
            )
          }
        } else {
          // Backward compatibility with legacy plain-string facts
          val legacyText = arr.optString(i).trim()
          if (legacyText.isNotEmpty()) {
            add(
              MemoryFact(
                text = legacyText,
                dateStr = todayDateString(),
                isCorrection = defaultCorrection,
              )
            )
          }
        }
      }
    }
  }

  fun saveMemory(memory: CompanionMemory) {
    runCatching {
      val msgsArr = JSONArray()
      memory.messages.takeLast(MAX_MESSAGES).forEach { m ->
        msgsArr.put(
          JSONObject().apply {
            put("id", m.id)
            put("isFromUser", m.isFromUser)
            put("text", m.text)
            put("timestampMs", m.timestampMs)
            put("emotion", m.emotion.wireValue)
            if (m.imagePath != null) put("imagePath", m.imagePath)
          }
        )
      }

      val factsArr = JSONArray()
      memory.userFacts.distinctBy { it.text }.takeLast(MAX_FACTS).forEach { f ->
        factsArr.put(
          JSONObject().apply {
            put("text", f.text)
            put("dateStr", f.dateStr)
            put("isCorrection", false)
          }
        )
      }

      val corrArr = JSONArray()
      memory.corrections.distinctBy { it.text }.takeLast(MAX_CORRECTIONS).forEach { c ->
        corrArr.put(
          JSONObject().apply {
            put("text", c.text)
            put("dateStr", c.dateStr)
            put("isCorrection", true)
          }
        )
      }

      val root = JSONObject().apply {
        put("messages", msgsArr)
        put("userFacts", factsArr)
        put("corrections", corrArr)
        put("currentEmotion", memory.currentEmotion.wireValue)
        put("grudgeLevel", memory.grudgeLevel.coerceIn(0, 3))
        put("grudgeReasonBn", memory.grudgeReasonBn)
        put("ttsEnabled", memory.ttsEnabled)
        put(
          "innerLife",
          JSONObject().apply {
            put("energy", memory.innerLife.energy)
            put("loneliness", memory.innerLife.loneliness)
            put("bond", memory.innerLife.bond)
            put("lastInteractionMs", memory.innerLife.lastInteractionMs)
            put("currentActivityBn", memory.innerLife.currentActivityBn)
            put("pokeCount", memory.innerLife.pokeCount)
          }
        )
      }
      memoryFile.writeText(root.toString())
    }
  }

  fun clearMemoryKeepTts(ttsEnabled: Boolean): CompanionMemory {
    val fresh = CompanionMemory(
      messages = listOf(
        ChatMessage(
          id = "msg_reset_${System.currentTimeMillis()}",
          isFromUser = false,
          text = "উফ, মাথা একদম পরিষ্কার! নতুন করে আড্ডা শুরু করি — এক কাপ দুধ চা আছে?",
          timestampMs = System.currentTimeMillis(),
          emotion = FaceEmotion.SURPRISED,
        )
      ),
      userFacts = emptyList(),
      corrections = emptyList(),
      currentEmotion = FaceEmotion.NEUTRAL,
      grudgeLevel = 0,
      grudgeReasonBn = "",
      ttsEnabled = ttsEnabled,
    )
    saveMemory(fresh)
    return fresh
  }

  fun saveGalleryImage(jpegBytes: ByteArray): String? {
    val filename = "photo_${System.currentTimeMillis()}.jpg"
    val file = File(galleryDir, filename).canonicalFile
    val prefix = galleryDir.canonicalFile.path + File.separator
    if (!file.path.startsWith(prefix)) return null
    return runCatching {
      file.writeBytes(jpegBytes)
      val phone = loadVirtualPhoneData()
      val updatedPhotos = (listOf(file.absolutePath) + phone.savedPhotoPaths)
        .distinct()
        .take(MAX_GALLERY_PHOTOS)
      saveVirtualPhoneData(phone.copy(savedPhotoPaths = updatedPhotos))
      file.absolutePath
    }.getOrNull()
  }

  fun loadVirtualPhoneData(): VirtualPhoneData {
    if (!phoneFile.exists()) {
      return defaultVirtualPhoneData().also { saveVirtualPhoneData(it) }
    }
    return runCatching {
      val obj = JSONObject(phoneFile.readText())
      val notesArr = obj.optJSONArray("notes") ?: JSONArray()
      val notes = buildList {
        for (i in 0 until notesArr.length()) {
          val n = notesArr.optJSONObject(i) ?: continue
          add(
            VirtualNote(
              id = n.optString("id"),
              title = n.optString("title"),
              body = n.optString("body"),
              updatedAtMs = n.optLong("updatedAtMs", 0L),
            )
          )
        }
      }
      val todosArr = obj.optJSONArray("todos") ?: JSONArray()
      val todos = buildList {
        for (i in 0 until todosArr.length()) {
          val t = todosArr.optJSONObject(i) ?: continue
          add(
            VirtualTodo(
              id = t.optString("id"),
              text = t.optString("text"),
              isDone = t.optBoolean("isDone", false),
            )
          )
        }
      }
      val photosArr = obj.optJSONArray("savedPhotoPaths") ?: JSONArray()
      val photos = buildList {
        for (i in 0 until photosArr.length()) {
          val p = photosArr.optString(i)
          if (p.isNotBlank() && isInsideGallery(p)) add(p)
        }
      }
      VirtualPhoneData(notes = notes, todos = todos, savedPhotoPaths = photos)
    }.getOrDefault(defaultVirtualPhoneData())
  }

  fun saveVirtualPhoneData(data: VirtualPhoneData) {
    runCatching {
      val notesArr = JSONArray()
      data.notes.forEach { n ->
        notesArr.put(
          JSONObject().apply {
            put("id", n.id)
            put("title", n.title)
            put("body", n.body)
            put("updatedAtMs", n.updatedAtMs)
          }
        )
      }
      val todosArr = JSONArray()
      data.todos.forEach { t ->
        todosArr.put(
          JSONObject().apply {
            put("id", t.id)
            put("text", t.text)
            put("isDone", t.isDone)
          }
        )
      }
      val photosArr = JSONArray()
      data.savedPhotoPaths.forEach { p ->
        if (isInsideGallery(p)) photosArr.put(p)
      }
      val root = JSONObject().apply {
        put("notes", notesArr)
        put("todos", todosArr)
        put("savedPhotoPaths", photosArr)
      }
      phoneFile.writeText(root.toString())
    }
  }

  private fun isInsideGallery(absolutePath: String): Boolean {
    return runCatching {
      val file = File(absolutePath).canonicalFile
      val prefix = galleryDir.canonicalFile.path + File.separator
      file.path.startsWith(prefix) && file.exists()
    }.getOrDefault(false)
  }

  private fun initialGreeting(): ChatMessage {
    val mood = TimeOfDayMood.current()
    val text = when (mood) {
      TimeOfDayMood.MORNING -> "এত সকালে ডেকে তুললে নাকি? এক কাপ দুধ চা না খেলে আমার চোখ খুলবে না…"
      TimeOfDayMood.DAY -> "এই যে বস! আজকে দুধ চা খেলে, নাকি খালি ফোনের দিকেই তাকিয়ে আছ?"
      TimeOfDayMood.EVENING -> "বিকালের হাওয়া, একটা পুরোনো বাংলা গান আর চা — কী চলছে বলো!"
      TimeOfDayMood.NIGHT -> "হাই… ঘুম ঘুম পাচ্ছে ভাই। এত রাতে কী গল্প আছে বলো?"
    }
    val emo = if (mood.isSleepy) FaceEmotion.NEUTRAL else FaceEmotion.HAPPY
    return ChatMessage(
      id = "msg_welcome",
      isFromUser = false,
      text = text,
      timestampMs = System.currentTimeMillis(),
      emotion = emo,
    )
  }

  private fun defaultVirtualPhoneData(): VirtualPhoneData {
    val now = System.currentTimeMillis()
    return VirtualPhoneData(
      notes = listOf(
        VirtualNote(
          id = "note_tea",
          title = "দুধ চায়ের হিসাব",
          body = "পাতলা লিকার চলবে না! কড়া লিকার, ঘন দুধ আর একটু আদা—ব্যস, জীবন সুন্দর।",
          updatedAtMs = now,
        ),
        VirtualNote(
          id = "note_rain",
          title = "বৃষ্টির দিনের প্ল্যান",
          body = "সকালবেলা ঘুম থেকে ওঠার কোনো প্রশ্নই ওঠে না। বৃষ্টি নামলে পুরোনো বাংলা গান আর খিচুড়ি!",
          updatedAtMs = now - 3600_000L,
        ),
      ),
      todos = listOf(
        VirtualTodo(id = "todo_1", text = "এক কাপ কড়া দুধ চা খাওয়া", isDone = false),
        VirtualTodo(id = "todo_2", text = "পুরোনো বাংলা গান শোনা", isDone = true),
        VirtualTodo(id = "todo_3", text = "ক্রিকেট স্কোর চেক করা", isDone = false),
      ),
      savedPhotoPaths = emptyList(),
    )
  }

  companion object {
    private const val MAX_MESSAGES = 40
    private const val MAX_FACTS = 24
    private const val MAX_CORRECTIONS = 16
    private const val MAX_GALLERY_PHOTOS = 30
  }
}
