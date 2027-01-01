package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BuiltInDrawing
import com.example.data.FaceEmotion
import com.example.data.VirtualJob
import com.example.data.VirtualLifeState
import com.example.data.VirtualNote
import com.example.data.VirtualPhoneData
import com.example.data.VirtualTodo
import com.example.ui.components.GalleryDrawingCanvas
import com.example.ui.theme.PhoneBodyOuter
import com.example.ui.theme.PhoneBodyRim
import java.io.File
import java.net.URLEncoder

enum class MiniPhoneApp { HOME, LIFE, NOTES, TODOS, BROWSER, GALLERY }

@Composable
fun VirtualPhoneHubScreen(
  phoneData: VirtualPhoneData,
  virtualLife: VirtualLifeState,
  currentEmotion: FaceEmotion,
  energy: Int,
  lifeNotice: String?,
  onAskJob: (VirtualJob) -> Unit,
  onScoldOrBonk: () -> Unit,
  onApologize: () -> Unit,
  onAddNote: (title: String, body: String) -> Unit,
  onDeleteNote: (String) -> Unit,
  onAddTodo: (String) -> Unit,
  onToggleTodo: (String) -> Unit,
  onDeleteTodo: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeApp by remember { mutableStateOf(MiniPhoneApp.HOME) }

  BackHandler(enabled = activeApp != MiniPhoneApp.HOME) {
    activeApp = MiniPhoneApp.HOME
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Sleek Virtual Phone Hardware Bezel
    Column(
      modifier = Modifier
        .widthIn(max = 420.dp)
        .fillMaxSize()
        .clip(RoundedCornerShape(36.dp))
        .background(PhoneBodyOuter)
        .border(3.dp, PhoneBodyRim, RoundedCornerShape(36.dp))
        .padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Speaker + Camera bar
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 2.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .width(56.dp)
            .height(5.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF2B3A45)),
        )
        Box(
          modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 16.dp)
            .size(8.dp)
            .clip(CircleShape)
            .background(Color(0xFF0E161B))
            .border(1.dp, Color(0xFF3A4F5E), CircleShape),
        )
      }

      // Inner Phone Screen Content
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .background(MaterialTheme.colorScheme.background),
      ) {
        when (activeApp) {
          MiniPhoneApp.HOME -> MiniPhoneLauncher(
            walletTaka = virtualLife.walletTaka,
            hunger = virtualLife.hunger,
            notesCount = phoneData.notes.size,
            todosOpenCount = phoneData.todos.count { !it.isDone },
            galleryCount = BuiltInDrawing.entries.size + phoneData.savedPhotoPaths.size,
            onOpenApp = { activeApp = it },
          )
          MiniPhoneApp.LIFE -> VirtualLifeScreen(
            life = virtualLife,
            emotion = currentEmotion,
            energy = energy,
            lastActionNotice = lifeNotice,
            onAskJob = onAskJob,
            onScoldOrBonk = onScoldOrBonk,
            onApologize = onApologize,
            onBack = { activeApp = MiniPhoneApp.HOME },
          )
          MiniPhoneApp.NOTES -> MiniNotesApp(
            notes = phoneData.notes,
            onBack = { activeApp = MiniPhoneApp.HOME },
            onAddNote = onAddNote,
            onDeleteNote = onDeleteNote,
          )
          MiniPhoneApp.TODOS -> MiniTodoApp(
            todos = phoneData.todos,
            onBack = { activeApp = MiniPhoneApp.HOME },
            onAddTodo = onAddTodo,
            onToggleTodo = onToggleTodo,
            onDeleteTodo = onDeleteTodo,
          )
          MiniPhoneApp.BROWSER -> MiniBrowserApp(
            onBack = { activeApp = MiniPhoneApp.HOME },
          )
          MiniPhoneApp.GALLERY -> MiniGalleryApp(
            savedPhotoPaths = phoneData.savedPhotoPaths,
            onBack = { activeApp = MiniPhoneApp.HOME },
          )
        }
      }

      // Bottom hardware home bar (tapping returns to virtual phone home)
      Box(
        modifier = Modifier
          .padding(top = 6.dp, bottom = 2.dp)
          .clip(RoundedCornerShape(10.dp))
          .clickable { activeApp = MiniPhoneApp.HOME }
          .padding(horizontal = 24.dp, vertical = 6.dp)
          .testTag("virtual_phone_home_bar"),
      ) {
        Box(
          modifier = Modifier
            .width(88.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF4F6778)),
        )
      }
    }
  }
}

@Composable
private fun MiniPhoneLauncher(
  walletTaka: Int,
  hunger: Int,
  notesCount: Int,
  todosOpenCount: Int,
  galleryCount: Int,
  onOpenApp: (MiniPhoneApp) -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF0A3D37), Color(0xFF102830), Color(0xFF162127))
        )
      )
      .verticalScroll(rememberScrollState())
      .padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = "Virtual Man-এর ফোন",
        style = MaterialTheme.typography.headlineSmall,
        color = Color.White,
      )
      Text(
        text = "জীবন, কাজ, খাবার, পোশাক আর নিজের ছোট্ট জগৎ!",
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFFB7E4DF),
      )
    }

    // Featured Virtual Life Tile (100% Virtual)
    Surface(
      onClick = { onOpenApp(MiniPhoneApp.LIFE) },
      shape = RoundedCornerShape(22.dp),
      color = Color(0x3314B8A6),
      border = BorderStroke(1.2.dp, Color(0x665EEAD4)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("mini_app_life"),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0D9488)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = "ভার্চুয়াল জীবন",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "ভার্চুয়াল জীবন ও শপ",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
          Text(
            text = "ওয়ালেট: ৳ $walletTaka • পেট ভরা: $hunger%",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFCDE7E4),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      PhoneAppTile(
        title = "নোটস",
        subtitle = "$notesCount টা নোট",
        icon = Icons.Rounded.Description,
        accent = Color(0xFFF59E0B),
        onClick = { onOpenApp(MiniPhoneApp.NOTES) },
        modifier = Modifier
          .weight(1f)
          .testTag("mini_app_notes"),
      )
      PhoneAppTile(
        title = "টু-ডু",
        subtitle = "$todosOpenCount টা বাকি",
        icon = Icons.Rounded.Checklist,
        accent = Color(0xFF14B8A6),
        onClick = { onOpenApp(MiniPhoneApp.TODOS) },
        modifier = Modifier
          .weight(1f)
          .testTag("mini_app_todos"),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      PhoneAppTile(
        title = "ব্রাউজার",
        subtitle = "ওয়েব সার্চ",
        icon = Icons.Rounded.Public,
        accent = Color(0xFF38BDF8),
        onClick = { onOpenApp(MiniPhoneApp.BROWSER) },
        modifier = Modifier
          .weight(1f)
          .testTag("mini_app_browser"),
      )
      PhoneAppTile(
        title = "গ্যালারি",
        subtitle = "$galleryCount টা ছবি",
        icon = Icons.Rounded.PhotoLibrary,
        accent = Color(0xFFFB7185),
        onClick = { onOpenApp(MiniPhoneApp.GALLERY) },
        modifier = Modifier
          .weight(1f)
          .testTag("mini_app_gallery"),
      )
    }

    Spacer(Modifier.height(4.dp))

    Surface(
      color = Color(0x26FFFFFF),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = "টিপস: চ্যাটে ছবি পাঠালে সেটা নিজে থেকেই এখানে গ্যালারিতে জমা হবে!",
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFFE0F2F1),
        modifier = Modifier.padding(12.dp),
      )
    }
  }
}

@Composable
private fun PhoneAppTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(22.dp),
    color = Color(0x22FFFFFF),
    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
    modifier = modifier.aspectRatio(1f),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(accent),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = Color.White,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFFCDE7E4),
      )
    }
  }
}

@Composable
private fun MiniAppHeader(
  title: String,
  onBack: () -> Unit,
  trailing: @Composable (() -> Unit)? = null,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("mini_app_back_button")) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে")
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.weight(1f),
      )
      trailing?.invoke()
    }
  }
}

@Composable
private fun MiniNotesApp(
  notes: List<VirtualNote>,
  onBack: () -> Unit,
  onAddNote: (String, String) -> Unit,
  onDeleteNote: (String) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }

  Column(modifier = Modifier.fillMaxSize()) {
    MiniAppHeader(title = "নোটস", onBack = onBack)
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OutlinedTextField(
              value = title,
              onValueChange = { title = it },
              placeholder = { Text("শিরোনাম") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_note_title_input"),
            )
            OutlinedTextField(
              value = body,
              onValueChange = { body = it },
              placeholder = { Text("মনের কথা লিখে রাখো…") },
              minLines = 2,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_note_body_input"),
            )
            Button(
              onClick = {
                if (title.isNotBlank() || body.isNotBlank()) {
                  onAddNote(title.trim().ifBlank { "নতুন নোট" }, body.trim())
                  title = ""
                  body = ""
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("mini_note_add_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(Modifier.width(4.dp))
              Text("নোট যোগ করো")
            }
          }
        }
      }
      items(notes, key = { it.id }) { note ->
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(note.title, style = MaterialTheme.typography.titleMedium)
              if (note.body.isNotBlank()) {
                Text(note.body, style = MaterialTheme.typography.bodyMedium)
              }
            }
            IconButton(
              onClick = { onDeleteNote(note.id) },
              modifier = Modifier.testTag("mini_note_delete_${note.id}"),
            ) {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = "মুছুন",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MiniTodoApp(
  todos: List<VirtualTodo>,
  onBack: () -> Unit,
  onAddTodo: (String) -> Unit,
  onToggleTodo: (String) -> Unit,
  onDeleteTodo: (String) -> Unit,
) {
  var newTodo by remember { mutableStateOf("") }

  Column(modifier = Modifier.fillMaxSize()) {
    MiniAppHeader(title = "টু-ডু লিস্ট", onBack = onBack)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = newTodo,
        onValueChange = { newTodo = it },
        placeholder = { Text("নতুন কাজ লেখো…") },
        singleLine = true,
        modifier = Modifier
          .weight(1f)
          .testTag("mini_todo_input"),
      )
      Button(
        onClick = {
          if (newTodo.isNotBlank()) {
            onAddTodo(newTodo.trim())
            newTodo = ""
          }
        },
        modifier = Modifier
          .height(50.dp)
          .testTag("mini_todo_add_button"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "যোগ করো")
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(todos, key = { it.id }) { item ->
        Surface(
          onClick = { onToggleTodo(item.id) },
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("mini_todo_item_${item.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (item.isDone) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
              contentDescription = null,
              tint = if (item.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(8.dp),
            )
            Text(
              text = item.text,
              style = MaterialTheme.typography.bodyMedium,
              textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
              color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { onDeleteTodo(item.id) },
              modifier = Modifier.testTag("mini_todo_delete_${item.id}"),
            ) {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = "মুছুন",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MiniBrowserApp(onBack: () -> Unit) {
  var queryInput by remember { mutableStateOf("") }
  var currentUrl by remember { mutableStateOf("https://duckduckgo.com/") }
  var loadProgress by remember { mutableIntStateOf(100) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  fun navigateQuery(raw: String) {
    val clean = raw.trim()
    if (clean.isEmpty()) return
    val target = when {
      clean.startsWith("https://", ignoreCase = true) -> clean
      clean.startsWith("http://", ignoreCase = true) -> clean.replaceFirst("http://", "https://", ignoreCase = true)
      clean.contains('.') && !clean.contains(' ') -> "https://$clean"
      else -> "https://duckduckgo.com/?q=${URLEncoder.encode(clean, "UTF-8")}"
    }
    currentUrl = target
    webViewRef?.loadUrl(target)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    MiniAppHeader(
      title = "ওয়েব ব্রাউজার",
      onBack = onBack,
      trailing = {
        Row {
          IconButton(onClick = { webViewRef?.loadUrl("https://duckduckgo.com/") }) {
            Icon(Icons.Rounded.Home, contentDescription = "হোম")
          }
          IconButton(onClick = { webViewRef?.reload() }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "রিলোড")
          }
        }
      },
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      OutlinedTextField(
        value = queryInput,
        onValueChange = { queryInput = it },
        placeholder = { Text("খুঁজুন বা লিংক লিখুন…", style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
          .weight(1f)
          .testTag("mini_browser_input"),
      )
      IconButton(
        onClick = { navigateQuery(queryInput) },
        modifier = Modifier.testTag("mini_browser_search_button"),
      ) {
        Icon(Icons.Rounded.Search, contentDescription = "সার্চ")
      }
    }

    if (loadProgress in 1..99) {
      LinearProgressIndicator(
        progress = { loadProgress / 100f },
        modifier = Modifier.fillMaxWidth(),
      )
    }

    AndroidView(
      factory = { ctx ->
        WebView(ctx).apply {
          settings.javaScriptEnabled = true
          settings.domStorageEnabled = true
          settings.allowFileAccess = false
          settings.allowContentAccess = false
          webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
              val scheme = request?.url?.scheme?.lowercase().orEmpty()
              return scheme != "https" && scheme != "http"
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              if (url != null && url.startsWith("https://")) {
                currentUrl = url
              }
            }
          }
          webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
              loadProgress = newProgress
            }
          }
          loadUrl(currentUrl)
          webViewRef = this
        }
      },
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    )
  }
}

private sealed class GallerySelection {
  data class Drawing(val item: BuiltInDrawing) : GallerySelection()
  data class Photo(val path: String) : GallerySelection()
}

@Composable
private fun MiniGalleryApp(
  savedPhotoPaths: List<String>,
  onBack: () -> Unit,
) {
  var selected by remember { mutableStateOf<GallerySelection?>(null) }

  Column(modifier = Modifier.fillMaxSize()) {
    MiniAppHeader(
      title = "গ্যালারি",
      onBack = {
        if (selected != null) selected = null else onBack()
      },
    )

    val currentSelection = selected
    if (currentSelection != null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xFF0E161B))
          .padding(14.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          when (currentSelection) {
            is GallerySelection.Drawing -> {
              GalleryDrawingCanvas(
                drawing = currentSelection.item,
                modifier = Modifier
                  .fillMaxWidth()
                  .aspectRatio(1f)
                  .clip(RoundedCornerShape(18.dp)),
              )
              Text(
                text = currentSelection.item.titleBn,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
              Text(
                text = currentSelection.item.captionBn,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7E4DF),
              )
            }
            is GallerySelection.Photo -> {
              val bmp = remember(currentSelection.path) {
                if (File(currentSelection.path).exists()) {
                  runCatching { BitmapFactory.decodeFile(currentSelection.path)?.asImageBitmap() }.getOrNull()
                } else null
              }
              if (bmp != null) {
                Image(
                  bitmap = bmp,
                  contentDescription = "পাঠানো ছবি",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp)),
                )
              }
            }
          }
          IconButton(
            onClick = { selected = null },
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(Color(0x33FFFFFF)),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
          }
        }
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(BuiltInDrawing.entries) { drawing ->
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(14.dp))
              .clickable { selected = GallerySelection.Drawing(drawing) }
              .testTag("gallery_drawing_${drawing.name.lowercase()}"),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            GalleryDrawingCanvas(
              drawing = drawing,
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp)),
            )
            Text(
              text = drawing.titleBn,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 4.dp),
            )
          }
        }

        items(savedPhotoPaths) { path ->
          val bmp = remember(path) {
            if (File(path).exists()) {
              runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            } else null
          }
          if (bmp != null) {
            Column(
              modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable { selected = GallerySelection.Photo(path) },
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Image(
                bitmap = bmp,
                contentDescription = "তোমার পাঠানো ছবি",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .fillMaxWidth()
                  .aspectRatio(1f)
                  .clip(RoundedCornerShape(14.dp)),
              )
              Text(
                text = "তোমার ছবি",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}
