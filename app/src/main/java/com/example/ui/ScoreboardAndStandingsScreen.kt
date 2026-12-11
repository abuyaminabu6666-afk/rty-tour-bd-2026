package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.MatchRegistration
import com.example.data.TournamentMatch
import com.example.data.TournamentStanding
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.VictoryGreen

@Composable
fun ScoreboardAndStandingsHubScreen(
  viewModel: TournamentViewModel,
  focusedMatchId: String?,
  initialSubTab: String = "SCOREBOARD",
) {
  var subTab by remember { mutableStateOf(initialSubTab) }

  LaunchedEffect(focusedMatchId) {
    if (!focusedMatchId.isNullOrBlank()) {
      subTab = "SCOREBOARD"
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      FilterChip(
        selected = subTab == "SCOREBOARD",
        onClick = { subTab = "SCOREBOARD" },
        label = { Text("লাইভ স্কোরবোর্ড") },
        leadingIcon = { Icon(Icons.Filled.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = BlazeAmber,
          selectedLabelColor = Color(0xFF1A0A00),
        ),
        modifier = Modifier.weight(1f).testTag("subtab_scoreboard"),
      )
      FilterChip(
        selected = subTab == "STANDINGS",
        onClick = { subTab = "STANDINGS" },
        label = { Text("পয়েন্ট টেবিল") },
        leadingIcon = { Icon(Icons.Filled.Leaderboard, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = BlazeAmber,
          selectedLabelColor = Color(0xFF1A0A00),
        ),
        modifier = Modifier.weight(1f).testTag("subtab_standings"),
      )
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      if (subTab == "SCOREBOARD") {
        LiveScoreboardScreen(viewModel = viewModel, focusedMatchId = focusedMatchId)
      } else {
        StandingsScreen(viewModel = viewModel)
      }
    }
  }
}

@Composable
fun LiveScoreboardScreen(
  viewModel: TournamentViewModel,
  focusedMatchId: String?,
) {
  val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
  val selectedMatchId by viewModel.selectedMatchId.collectAsStateWithLifecycle()
  val registrationsState by viewModel.selectedMatchRegistrationsState.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val matches = (matchesState as? UiState.Success)?.data ?: emptyList()
  var reportTarget by remember { mutableStateOf<MatchRegistration?>(null) }
  var banTarget by remember { mutableStateOf<MatchRegistration?>(null) }

  LaunchedEffect(focusedMatchId, matches) {
    if (!focusedMatchId.isNullOrBlank()) {
      viewModel.selectMatch(focusedMatchId)
    } else if (selectedMatchId == null && matches.isNotEmpty()) {
      val preferred = matches.firstOrNull { it.status == "LIVE" } ?: matches.first()
      viewModel.selectMatch(preferred.id)
    }
  }

  val activeMatch = matches.firstOrNull { it.id == selectedMatchId }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      GamingHudSectionHeader(
        title = "লাইভ স্কোরবোর্ড",
        subtitle = "প্রতিটি ম্যাচের রিয়েল-টাইম কিল ও পয়েন্ট হিসাব",
        accentColor = BlazeAmber,
      )
    }

    if (matches.isNotEmpty()) {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(matches, key = { it.id }) { m ->
            val selected = m.id == activeMatch?.id
            FilterChip(
              selected = selected,
              onClick = { viewModel.selectMatch(m.id) },
              label = {
                Text(
                  text = if (m.status == "LIVE") "🔴 ${m.title}" else m.title,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = if (m.status == "LIVE") LiveCrimson else BlazeAmber,
                selectedLabelColor = if (m.status == "LIVE") Color.White else Color(0xFF1A0A00),
              ),
            )
          }
        }
      }
    }

    if (activeMatch == null) {
      item {
        Card(
          colors = gamingGlassCardColors(),
          border = gamingAccentBorder(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(44.dp))
            Text("কোনো সক্রিয় ম্যাচ পাওয়া যায়নি", style = MaterialTheme.typography.titleMedium, color = Color.White)
          }
        }
      }
    } else {
      item {
        LiveMatchHeaderCard(match = activeMatch, teamCount = (registrationsState as? UiState.Success)?.data?.size ?: 0)
      }

      if (isAdmin && activeMatch.status !in listOf("COMPLETED", "CANCELLED")) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCardElevated),
            border = BorderStroke(1.dp, BlazeAmber.copy(alpha = 0.5f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "অ্যাডমিন লাইভ কন্ট্রোল: নিচে প্রতিটি দলের কিল ও পজিশন আপডেট করুন, তারপর ম্যাচ সমাপ্ত করলে পয়েন্ট টেবিল অটোমেটিক আপডেট হবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(
                onClick = { viewModel.endMatchAndUpdateStandings(activeMatch) },
                enabled = !isBusy,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("end_match_update_standings_button"),
                colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen, contentColor = Color(0xFF002110)),
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ম্যাচ সমাপ্ত ও পয়েন্ট টেবিল অটো-আপডেট", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      when (val regState = registrationsState) {
        is UiState.Loading -> {
          item {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
              CircularProgressIndicator(color = BlazeAmber)
            }
          }
        }
        is UiState.Error -> {
          item { ErrorStateCard(regState.message) }
        }
        is UiState.Success -> {
          if (regState.data.isEmpty()) {
            item {
              Text(
                text = "এই ম্যাচে এখনো কোনো দল নিবন্ধন করেনি।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            itemsIndexed(regState.data, key = { _, item -> item.id }) { index, reg ->
              LiveScoreboardRow(
                rank = index + 1,
                match = activeMatch,
                reg = reg,
                isAdmin = isAdmin && activeMatch.status !in listOf("COMPLETED", "CANCELLED"),
                isSelf = reg.userId == viewModel.currentUserId,
                onUpdateScore = { newKills, newPlacement ->
                  viewModel.updateTeamScore(activeMatch, reg, newKills, newPlacement)
                },
                onReportCheater = { reportTarget = reg },
                onAdminBanPlayer = { banTarget = reg },
              )
            }
          }
        }
      }
    }
  }

  val suspect = reportTarget
  if (suspect != null && activeMatch != null) {
    CheatReportDialog(
      initialSuspectName = "${suspect.teamName} (${suspect.playerNames.firstOrNull() ?: ""})",
      isBusy = isBusy,
      onDismiss = { reportTarget = null },
      onSubmit = { suspectName, suspectUid, cheatType, desc ->
        viewModel.submitCheatReport(
          matchId = activeMatch.id,
          matchTitle = activeMatch.title,
          suspectUserId = suspect.userId,
          suspectName = suspectName,
          suspectUid = suspectUid,
          cheatType = cheatType,
          description = desc,
        ) {
          reportTarget = null
        }
      },
    )
  }

  val targetBan = banTarget
  if (targetBan != null && activeMatch != null) {
    AdminBanPlayerDialog(
      playerName = "${targetBan.teamName} (${targetBan.playerNames.firstOrNull() ?: ""})",
      initialReason = "${activeMatch.title} ম্যাচে প্যানেল / হ্যাক / এমুলেটর ব্যবহার",
      isBusy = isBusy,
      onDismiss = { banTarget = null },
      onConfirmBan = { reason ->
        viewModel.toggleUserBan(
          targetUserId = targetBan.userId,
          ban = true,
          reason = reason,
        )
        banTarget = null
      },
    )
  }
}

@Composable
private fun LiveMatchHeaderCard(match: TournamentMatch, teamCount: Int) {
  Card(
    colors = gamingGlassCardColors(),
    border = if (match.status == "LIVE") BorderStroke(1.4.dp, LiveCrimson) else gamingAccentBorder(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(match.title, style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
        BadgeChip(
          text = when (match.status) {
            "LIVE" -> "LIVE 🔴"
            "COMPLETED" -> "সমাপ্ত"
            "CANCELLED" -> "বাতিল"
            else -> "আসন্ন"
          },
          containerColor = if (match.status == "LIVE" || match.status == "CANCELLED") LiveCrimson.copy(alpha = 0.2f) else BlazeAmber.copy(alpha = 0.2f),
          contentColor = if (match.status == "LIVE" || match.status == "CANCELLED") LiveCrimson else BlazeGold,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatBox("দল", "$teamCount", ElectricCyan, Modifier.weight(1f))
        StatBox("Booyah পয়েন্ট", "${match.winPoints}", BlazeGold, Modifier.weight(1f))
        StatBox("কিল পয়েন্ট", "${match.killPoints}", VictoryGreen, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun LiveScoreboardRow(
  rank: Int,
  match: TournamentMatch,
  reg: MatchRegistration,
  isAdmin: Boolean,
  isSelf: Boolean,
  onUpdateScore: (Int, Int) -> Unit,
  onReportCheater: () -> Unit,
  onAdminBanPlayer: () -> Unit,
) {
  val isBooyah = reg.placement == 1L
  val rankColor =
    when (rank) {
      1 -> BlazeGold
      2 -> Color(0xFFD6E0EE)
      3 -> Color(0xFFCD7F32)
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(if (isBooyah) 1.5.dp else 1.dp, if (isBooyah) BlazeGold.copy(alpha = 0.85f) else ObsidianOutline),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(rankColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Text("#$rank", style = MaterialTheme.typography.labelLarge, color = rankColor, fontWeight = FontWeight.Bold)
          }
          Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(reg.teamName, style = MaterialTheme.typography.titleMedium, color = Color.White)
              if (isBooyah) {
                BadgeChip("BOOYAH 👑", BlazeAmber.copy(alpha = 0.22f), BlazeGold)
              }
            }
            Text(
              text = reg.playerNames.joinToString(", "),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("কিল", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${reg.kills}", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("পয়েন্ট", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${reg.matchPoints}", style = MaterialTheme.typography.titleMedium, color = BlazeGold, fontWeight = FontWeight.Bold)
          }
          if (!isSelf) {
            IconButton(
              onClick = if (isAdmin) onAdminBanPlayer else onReportCheater,
              modifier = Modifier.size(36.dp),
            ) {
              Icon(
                imageVector = if (isAdmin) Icons.Filled.Block else Icons.Filled.Flag,
                contentDescription = if (isAdmin) "চিট/প্যানেল ব্যান করুন" else "হ্যাকার বা এমুলেটর রিপোর্ট",
                tint = LiveCrimson.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      if (isAdmin) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianSurfaceVariant)
            .padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("কিল:", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            IconButton(
              onClick = { onUpdateScore((reg.kills.toInt() - 1).coerceAtLeast(0), reg.placement.toInt()) },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(Icons.Filled.Remove, contentDescription = "কিল কমান", tint = Color.White)
            }
            Text("${reg.kills}", style = MaterialTheme.typography.titleSmall, color = Color.White)
            IconButton(
              onClick = { onUpdateScore(reg.kills.toInt() + 1, reg.placement.toInt()) },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(Icons.Filled.Add, contentDescription = "কিল বাড়ান", tint = ElectricCyan)
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("র‍্যাঙ্ক:", style = MaterialTheme.typography.labelMedium, color = BlazeGold)
            IconButton(
              onClick = { onUpdateScore(reg.kills.toInt(), (reg.placement.toInt() - 1).coerceAtLeast(0)) },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(Icons.Filled.Remove, contentDescription = "র‍্যাঙ্ক কমান", tint = Color.White)
            }
            Text(
              text = if (reg.placement == 0L) "-" else "#${reg.placement}",
              style = MaterialTheme.typography.titleSmall,
              color = BlazeGold,
            )
            IconButton(
              onClick = { onUpdateScore(reg.kills.toInt(), (reg.placement.toInt() + 1).coerceAtMost(match.maxSlots.toInt())) },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(Icons.Filled.Add, contentDescription = "র‍্যাঙ্ক বাড়ান", tint = BlazeGold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun StandingsScreen(viewModel: TournamentViewModel) {
  val standingsState by viewModel.standingsState.collectAsStateWithLifecycle()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      GamingHeroBanner(
        drawableResId = R.drawable.img_victory_trophy,
        badgeText = "BOOYAH STANDINGS • RANKING",
        title = "টুর্নামেন্ট পয়েন্ট টেবিল",
        subtitle = "প্রতিটি ম্যাচ সমাপ্তির সাথে সাথে অটোমেটিক র‍্যাঙ্কিং আপডেট হয়",
        accentColor = BlazeGold,
        secondaryColor = BlazeAmber,
      )
    }

    when (val state = standingsState) {
      is UiState.Loading -> {
        item {
          Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BlazeAmber)
          }
        }
      }
      is UiState.Error -> {
        item { ErrorStateCard(state.message) }
      }
      is UiState.Success -> {
        if (state.data.isEmpty()) {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
              border = BorderStroke(1.dp, ObsidianOutline),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(44.dp))
                Text("এখনো কোনো পয়েন্ট টেবিল তৈরি হয়নি", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                  text = "প্রথম ম্যাচ সমাপ্ত হওয়ার সাথে সাথে দলের র‍্যাঙ্কিং এখানে যুক্ত হবে।",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          // Table Header
          item {
            Surface(
              color = ObsidianCardElevated,
              shape = RoundedCornerShape(12.dp),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("#", style = MaterialTheme.typography.labelMedium, color = BlazeGold, modifier = Modifier.width(30.dp))
                Text("দল", style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.weight(1f))
                Text("ম্যাচ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(42.dp))
                Text("জয়", style = MaterialTheme.typography.labelMedium, color = VictoryGreen, modifier = Modifier.width(38.dp))
                Text("কিল", style = MaterialTheme.typography.labelMedium, color = ElectricCyan, modifier = Modifier.width(42.dp))
                Text("PTS", style = MaterialTheme.typography.labelMedium, color = BlazeGold, modifier = Modifier.width(48.dp))
              }
            }
          }

          itemsIndexed(state.data, key = { _, item -> item.id }) { index, standing ->
            StandingRow(rank = index + 1, standing = standing)
          }
        }
      }
    }
  }
}

@Composable
private fun StandingRow(rank: Int, standing: TournamentStanding) {
  val rankColor =
    when (rank) {
      1 -> BlazeGold
      2 -> Color(0xFFE2E8F0)
      3 -> Color(0xFFCD7F32)
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(
      width = if (rank <= 3) 1.3.dp else 1.dp,
      color = if (rank <= 3) rankColor.copy(alpha = 0.75f) else ObsidianOutline,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.width(30.dp), contentAlignment = Alignment.CenterStart) {
        if (rank <= 3) {
          Icon(
            imageVector = if (rank == 1) Icons.Filled.EmojiEvents else Icons.Filled.MilitaryTech,
            contentDescription = "র‍্যাঙ্ক $rank",
            tint = rankColor,
            modifier = Modifier.size(20.dp),
          )
        } else {
          Text("$rank", style = MaterialTheme.typography.titleSmall, color = rankColor)
        }
      }

      Text(
        text = standing.teamName,
        style = MaterialTheme.typography.titleSmall,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      Text("${standing.matchesPlayed}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(42.dp))
      Text("${standing.booyahWins}", style = MaterialTheme.typography.bodyMedium, color = VictoryGreen, fontWeight = FontWeight.Bold, modifier = Modifier.width(38.dp))
      Text("${standing.totalKills}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
      Text("${standing.totalPoints}", style = MaterialTheme.typography.titleMedium, color = BlazeGold, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
    }
  }
}
