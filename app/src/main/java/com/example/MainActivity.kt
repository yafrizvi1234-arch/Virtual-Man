package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.LaunchedEffect
import com.example.agent.ProactiveCallScheduler
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReplayScreen
import com.example.ui.screens.SafetyScreen
import com.example.ui.screens.VirtualPhoneHubScreen
import com.example.ui.theme.VirtualManTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    enableEdgeToEdge()
    setContent {
      VirtualManTheme {
        VirtualManApp()
      }
    }
  }
}

@Composable
private fun VirtualManApp(vm: MainViewModel = viewModel()) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val currentTab by vm.currentTab.collectAsStateWithLifecycle()
  val agentState by vm.agentState.collectAsStateWithLifecycle()
  val sessions by vm.sessions.collectAsStateWithLifecycle()
  val apiKeyInput by vm.apiKeyInput.collectAsStateWithLifecycle()
  val hasSavedKey by vm.hasSavedKey.collectAsStateWithLifecycle()
  val taskInput by vm.taskInput.collectAsStateWithLifecycle()
  val feedbackBanner by vm.feedbackBanner.collectAsStateWithLifecycle()
  val memory by vm.memory.collectAsStateWithLifecycle()
  val isChatThinking by vm.isChatThinking.collectAsStateWithLifecycle()
  val isSpeaking by vm.isSpeaking.collectAsStateWithLifecycle()
  val callsEnabled by vm.callsEnabled.collectAsStateWithLifecycle()
  val virtualPhone by vm.virtualPhone.collectAsStateWithLifecycle()
  val virtualLife by vm.virtualLife.collectAsStateWithLifecycle()
  val lifeNotice by vm.lifeNotice.collectAsStateWithLifecycle()

  LaunchedEffect(Unit) {
    val activity = context as? ComponentActivity
    if (activity?.intent?.getBooleanExtra(ProactiveCallScheduler.EXTRA_OPEN_CHAT, false) == true) {
      vm.selectTab(AppTab.CHAT)
      activity.intent?.removeExtra(ProactiveCallScheduler.EXTRA_OPEN_CHAT)
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        vm.refreshStatuses(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler(enabled = currentTab != AppTab.HOME) {
    vm.selectTab(AppTab.HOME)
  }

  val navItems = listOf(
    Triple(AppTab.HOME, stringResource(R.string.nav_home), Icons.Rounded.Home to Icons.Outlined.Home),
    Triple(AppTab.CHAT, stringResource(R.string.nav_chat), Icons.Rounded.ChatBubble to Icons.Outlined.ChatBubbleOutline),
    Triple(AppTab.PHONE, stringResource(R.string.nav_phone), Icons.Rounded.Smartphone to Icons.Outlined.Smartphone),
    Triple(AppTab.REPLAY, stringResource(R.string.nav_replay), Icons.Rounded.PlayCircle to Icons.Outlined.PlayCircle),
    Triple(AppTab.SAFETY, stringResource(R.string.nav_safety), Icons.Rounded.Security to Icons.Outlined.Security),
  )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            navItems.forEach { (tab, label, icons) ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { vm.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) icons.first else icons.second,
                    contentDescription = label,
                  )
                },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            navItems.forEach { (tab, label, icons) ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { vm.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) icons.first else icons.second,
                    contentDescription = label,
                  )
                },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
              )
            }
          }
        }

        Crossfade(
          targetState = currentTab,
          label = "main_tab_crossfade",
          modifier = Modifier.weight(1f),
        ) { tab ->
          when (tab) {
            AppTab.HOME -> HomeScreen(
              agentState = agentState,
              apiKeyInput = apiKeyInput,
              hasSavedKey = hasSavedKey,
              taskInput = taskInput,
              feedbackBanner = feedbackBanner,
              onApiKeyChanged = vm::onApiKeyChanged,
              onSaveApiKey = vm::saveApiKey,
              onClearApiKey = vm::clearApiKey,
              onTaskChanged = vm::onTaskChanged,
              onQuickTaskSelected = vm::applyQuickTask,
              onStartClicked = { vm.startAgent(context) },
              onStopClicked = vm::stopAgent,
              onApprovePermission = vm::approvePermission,
              onDenyPermission = vm::denyPermission,
              onResumeFromPause = vm::resumeFromPause,
              onOpenAccessibilitySettings = { vm.openAccessibilitySettings(context) },
              onOpenOverlaySettings = { vm.openOverlaySettings(context) },
              onOpenAppInfoSettings = { vm.openAppInfoSettings(context) },
              onOpenGeminiApiKeyPage = { vm.openGeminiApiKeyPage(context) },
              onDismissFeedback = vm::dismissFeedback,
              onOpenReplayTab = { vm.selectTab(AppTab.REPLAY) },
            )
            AppTab.CHAT -> ChatScreen(
              memory = memory,
              virtualLife = virtualLife,
              isThinking = isChatThinking,
              isSpeaking = isSpeaking,
              callsEnabled = callsEnabled,
              onSendMessage = vm::sendChatMessage,
              onToggleTts = vm::toggleTts,
              onToggleCalls = { enable -> vm.setCallsEnabled(context, enable) },
              onTestCall = { vm.triggerTestCall(context) },
              onFacePoked = vm::onFacePoked,
              onOpenLifeTab = { vm.selectTab(AppTab.PHONE) },
              onClearMemoryConfirmed = vm::clearMemoryConfirmed,
            )
            AppTab.PHONE -> VirtualPhoneHubScreen(
              phoneData = virtualPhone,
              virtualLife = virtualLife,
              currentEmotion = memory.currentEmotion,
              energy = memory.innerLife.energy,
              lifeNotice = lifeNotice,
              onAskJob = vm::askVirtualJob,
              onScoldOrBonk = vm::scoldOrBonk,
              onApologize = vm::apologizeToCalm,
              onAddNote = vm::addVirtualNote,
              onDeleteNote = vm::deleteVirtualNote,
              onAddTodo = vm::addVirtualTodo,
              onToggleTodo = vm::toggleVirtualTodo,
              onDeleteTodo = vm::deleteVirtualTodo,
            )
            AppTab.REPLAY -> ReplayScreen(
              sessions = sessions,
              onDeleteSession = vm::deleteSession,
            )
            AppTab.SAFETY -> SafetyScreen()
          }
        }
      }
    }
  }
}
