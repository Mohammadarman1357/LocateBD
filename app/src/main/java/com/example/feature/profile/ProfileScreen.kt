package com.example.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.theme.LocalLocateBdColors
import com.example.domain.model.UserProfile
import com.example.ui.components.LocateBdCard
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    isAdmin: Boolean,
    unreadNotifications: Int,
    isBangla: Boolean,
    onUpdateProfile: (fullName: String, phone: String, photoUrl: String?) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelpAbout: () -> Unit,
    onOpenAdminWorkspace: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLocateBdColors.current
    var showEditDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && userProfile != null) {
            onUpdateProfile(
                userProfile.fullName,
                userProfile.phoneNumber,
                uri.toString()
            )
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                LocateBdCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Surface(
                                shape = CircleShape,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.size(68.dp)
                            ) {
                                if (!userProfile?.photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = userProfile.photoUrl,
                                        contentDescription = "Profile photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = (userProfile?.fullName?.firstOrNull() ?: 'U').uppercase(),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "Change avatar",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = userProfile?.fullName?.ifBlank { "LocateBD Member" } ?: "LocateBD Member",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = "Verified Google Account",
                                    tint = ext.safeGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = userProfile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val phoneText = userProfile?.phoneNumber?.takeIf { it.isNotBlank() }
                                ?: if (isBangla) "ফোন নম্বর যোগ করুন" else "Add Bangladesh phone"
                            Text(
                                text = phoneText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val memberSince = userProfile?.createdAt?.toDate()?.let {
                                SimpleDateFormat("MMM yyyy", Locale.US).format(it)
                            } ?: "2026"
                            Text(
                                text = "Member since $memberSince",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                        }
                    }
                }
            }

            item {
                ProfileMenuRow(
                    icon = Icons.Filled.Notifications,
                    title = stringResource(R.string.notifications_title),
                    subtitle = if (unreadNotifications > 0) "$unreadNotifications unread" else "Activity & session alerts",
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("menu_notifications")
                )
            }

            item {
                ProfileMenuRow(
                    icon = Icons.Filled.PrivacyTip,
                    title = stringResource(R.string.privacy_title),
                    subtitle = if (isBangla) "সক্রিয় সেশন বাতিল, ডেটা রপ্তানি ও বায়োমেট্রিক লক" else "Consent history, revoke sharing, export data & biometrics",
                    onClick = onOpenPrivacyCenter,
                    modifier = Modifier.testTag("menu_privacy")
                )
            }

            item {
                ProfileMenuRow(
                    icon = Icons.Filled.Settings,
                    title = stringResource(R.string.settings_title),
                    subtitle = if (isBangla) "ভাষা (বাংলা/English), থিম ও ডেমো মোড" else "Language (English/বাংলা), Theme & Demo Mode",
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("menu_settings")
                )
            }

            if (isAdmin) {
                item {
                    ProfileMenuRow(
                        icon = Icons.Filled.AdminPanelSettings,
                        title = stringResource(R.string.admin_title),
                        subtitle = "Moderate community reports, businesses & audit logs",
                        onClick = onOpenAdminWorkspace,
                        modifier = Modifier.testTag("menu_admin_workspace")
                    )
                }
            }

            item {
                ProfileMenuRow(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    title = stringResource(R.string.help_about_title),
                    subtitle = "How MNP & consent sharing work",
                    onClick = onOpenHelpAbout,
                    modifier = Modifier.testTag("menu_help_about")
                )
            }

            item {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.dangerRed),
                    border = BorderStroke(1.dp, ext.dangerRed.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.sign_out))
                }
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(userProfile?.fullName.orEmpty()) }
        var phoneInput by remember { mutableStateOf(userProfile?.phoneNumber.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(if (isBangla) "প্রোফাইল সম্পাদনা" else "Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Bangladesh Phone (+8801...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, phoneInput, null)
                        showEditDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLocateBdColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
