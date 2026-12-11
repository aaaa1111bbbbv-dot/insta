package uz.yagonaxabar.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import uz.yagonaxabar.app.model.AccountProfile
import uz.yagonaxabar.app.ui.AccountBrowserActivity
import uz.yagonaxabar.app.ui.UnifiedInboxScreen
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                YagonaXabarApp()
            }
        }
    }
}

@Composable
fun YagonaXabarApp() {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var profiles by remember { mutableStateOf(loadProfiles(context)) }
    var editingProfile by remember { mutableStateOf<AccountProfile?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Yangi akkaunt")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.GridView, contentDescription = null) },
                    label = { Text("Akkauntlar (${profiles.size})") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Inbox, contentDescription = null) },
                    label = { Text("Xabarlar") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> AccountsGridScreen(
                    profiles = profiles,
                    onOpenProfile = { profile -> launchProfile(context, profile) },
                    onEditProfile = { profile -> editingProfile = profile },
                    onDeleteProfile = { id ->
                        profiles = profiles.filterNot { it.id == id }
                        saveProfiles(context, profiles)
                    }
                )
                1 -> UnifiedInboxScreen()
            }
        }
    }

    if (showAddDialog) {
        ProfileEditorDialog(
            initial = AccountProfile(
                id = UUID.randomUUID().toString().replace("-", "").take(12),
                title = "Akkaunt #${profiles.size + 1}",
                platform = "Instagram",
                url = "https://www.instagram.com/",
                desktopMode = false
            ),
            isNew = true,
            onDismiss = { showAddDialog = false },
            onSave = { newProfile ->
                profiles = profiles + newProfile
                saveProfiles(context, profiles)
                showAddDialog = false
            }
        )
    }

    editingProfile?.let { profile ->
        ProfileEditorDialog(
            initial = profile,
            isNew = false,
            onDismiss = { editingProfile = null },
            onSave = { updated ->
                profiles = profiles.map { if (it.id == updated.id) updated else it }
                saveProfiles(context, profiles)
                editingProfile = null
            }
        )
    }
}

@Composable
private fun AccountsGridScreen(
    profiles: List<AccountProfile>,
    onOpenProfile: (AccountProfile) -> Unit,
    onEditProfile: (AccountProfile) -> Unit,
    onDeleteProfile: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1115))
            .padding(12.dp)
    ) {
        Text(
            text = "Cheksiz Akkauntlar (${profiles.size} ta)",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Barcha akkauntlar, parollar va xabarlar doimiy xotirada saqlanadi.",
            color = Color.Gray,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 72.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(profiles, key = { it.id }) { profile ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1D24)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = profile.platform,
                                color = Color(0xFF60A5FA),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row {
                                IconButton(
                                    onClick = { onEditProfile(profile) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Tahrirlash",
                                        tint = Color.LightGray,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteProfile(profile.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "O'chirish",
                                        tint = Color(0xFFF87171),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = profile.title,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Button(
                            onClick = { onOpenProfile(profile) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ochish", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileEditorDialog(
    initial: AccountProfile,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (AccountProfile) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var platform by remember { mutableStateOf(initial.platform) }
    var url by remember { mutableStateOf(initial.url) }
    var desktopMode by remember { mutableStateOf(initial.desktopMode) }

    val presets = listOf(
        Triple("Instagram", "https://www.instagram.com/", false),
        Triple("Telegram", "https://web.telegram.org/k/", false),
        Triple("WhatsApp", "https://web.whatsapp.com/", true),
        Triple("TikTok", "https://www.tiktok.com/", false)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Yangi akkaunt qo'shish" else "Akkauntni tahrirlash") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.take(2).forEach { (pName, pUrl, pDesk) ->
                        FilterChip(
                            selected = platform == pName,
                            onClick = {
                                platform = pName
                                url = pUrl
                                desktopMode = pDesk
                            },
                            label = { Text(pName, fontSize = 12.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.drop(2).forEach { (pName, pUrl, pDesk) ->
                        FilterChip(
                            selected = platform == pName,
                            onClick = {
                                platform = pName
                                url = pUrl
                                desktopMode = pDesk
                            },
                            label = { Text(pName, fontSize = 12.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Akkaunt nomi") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Sayt manzili (URL)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank() && url.startsWith("http")) {
                    onSave(initial.copy(title = title.trim(), platform = platform, url = url.trim(), desktopMode = desktopMode))
                }
            }) {
                Text("Saqlash")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Bekor qilish")
            }
        }
    )
}

private fun launchProfile(context: Context, profile: AccountProfile) {
    val intent = Intent(context, AccountBrowserActivity::class.java).apply {
        putExtra("profileId", profile.id)
        putExtra("title", profile.title)
        putExtra("platform", profile.platform)
        putExtra("url", profile.url)
        putExtra("desktopMode", profile.desktopMode)
    }
    context.startActivity(intent)
}

private fun loadProfiles(context: Context): List<AccountProfile> {
    val prefs = context.getSharedPreferences("yagona_profiles", Context.MODE_PRIVATE)
    val raw = prefs.getString("profiles_json", null)
    if (raw.isNullOrBlank()) {
        val defaults = (1..4).map { i ->
            val p = if (i <= 2) "Instagram" else "Telegram"
            val u = if (i <= 2) "https://www.instagram.com/" else "https://web.telegram.org/k/"
            AccountProfile("acc_$i", "$p #$i", p, u, false)
        }
        saveProfiles(context, defaults)
        return defaults
    }
    val arr = JSONArray(raw)
    return (0 until arr.length()).map { idx ->
        val obj = arr.getJSONObject(idx)
        AccountProfile(
            id = obj.getString("id"),
            title = obj.getString("title"),
            platform = obj.getString("platform"),
            url = obj.getString("url"),
            desktopMode = obj.optBoolean("desktopMode", false)
        )
    }
}

private fun saveProfiles(context: Context, profiles: List<AccountProfile>) {
    val arr = JSONArray()
    profiles.forEach { p ->
        arr.put(JSONObject().apply {
            put("id", p.id)
            put("title", p.title)
            put("platform", p.platform)
            put("url", p.url)
            put("desktopMode", p.desktopMode)
        })
    }
    context.getSharedPreferences("yagona_profiles", Context.MODE_PRIVATE).edit()
        .putString("profiles_json", arr.toString())
        .apply()
}
