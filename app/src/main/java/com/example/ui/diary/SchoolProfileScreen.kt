package com.example.ui.diary

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DiaryValidationLimits
import com.example.data.StudentProfile
import com.example.data.UiState
import com.example.ui.theme.DiaryHandFont
import com.example.ui.theme.DiaryHeaderFont
import com.example.ui.theme.LocalDiaryPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun SchoolProfileScreen(
    profileState: UiState<StudentProfile?>,
    onSaveProfile: (
        fullName: String,
        schoolNumber: String,
        classroom: String,
        schoolPhone: String,
        schoolAddress: String,
        district: String,
        clinic: String,
        bloodType: String,
        homeAddress: String,
        homePhone: String,
        onDone: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiaryPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = (profileState as? UiState.Success)?.data
    val isLoading = profileState is UiState.Loading

    var isEditing by remember { mutableStateOf(false) }

    var fullName by remember(profile) { mutableStateOf(profile?.fullName.orEmpty()) }
    var schoolNumber by remember(profile) { mutableStateOf(profile?.schoolNumber.orEmpty()) }
    var classroom by remember(profile) { mutableStateOf(profile?.classroom.orEmpty()) }
    var schoolPhone by remember(profile) { mutableStateOf(profile?.schoolPhone.orEmpty()) }
    var schoolAddress by remember(profile) { mutableStateOf(profile?.schoolAddress.orEmpty()) }
    var district by remember(profile) { mutableStateOf(profile?.district.orEmpty()) }
    var clinic by remember(profile) { mutableStateOf(profile?.clinic.orEmpty()) }
    var bloodType by remember(profile) { mutableStateOf(profile?.bloodType.orEmpty()) }
    var homeAddress by remember(profile) { mutableStateOf(profile?.homeAddress.orEmpty()) }
    var homePhone by remember(profile) { mutableStateOf(profile?.homePhone.orEmpty()) }

    // Zero-permission local student portrait photo stored inside app filesDir
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(Unit) {
        photoBitmap = withContext(Dispatchers.IO) {
            val file = studentPhotoFile(context)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    saveScaledPhoto(context, uri)
                }
                if (saved != null) {
                    photoBitmap = saved
                } else {
                    Toast.makeText(context, "Could not load selected photo.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.coverBackdrop)
    ) {
        // Matching slate-periwinkle school-doodle background from the diary photos
        Image(
            painter = painterResource(id = R.drawable.img_diary_doodle_bg_1797704936262),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = if (palette.isDark) 0.20f else 0.94f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLoading && profile == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.paper,
                    border = BorderStroke(1.2.dp, palette.ink)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = palette.ink,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Loading school info...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = palette.ink)
                        )
                    }
                }
            }

            // 1. Pill Header: MY SCHOOL (from photo: ԻՄ ԴՊՐՈՑԸ)
            SectionPillHeader(
                title = stringResource(R.string.school_section_title),
                modifier = Modifier.fillMaxWidth()
            )

            // 2. Top Rounded Cream Card: [PHOTO box | Ruled school identity fields]
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.paper,
                border = BorderStroke(1.4.dp, palette.ink),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(306.dp)
                ) {
                    // Left PHOTO frame (from photo: ԼՈՒՍԱՆԿԱՐ)
                    Box(
                        modifier = Modifier
                            .width(106.dp)
                            .fillMaxHeight()
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(8.dp)
                            .testTag("student_photo_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = photoBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Student photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, palette.ruleLine, RoundedCornerShape(10.dp))
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.paperElevated)
                                    .border(1.dp, palette.ruleLight, RoundedCornerShape(10.dp))
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddAPhoto,
                                    contentDescription = "Add student photo",
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.school_photo),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = DiaryHeaderFont,
                                        fontSize = 13.sp,
                                        letterSpacing = 0.8.sp,
                                        color = palette.ink
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Tap to add",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = palette.inkMuted,
                                        fontSize = 9.sp
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    VerticalDivider(color = palette.ink, thickness = 1.1.dp)

                    // Right ruled identity fields matching the photo 1:1
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        RuledProfileRow(
                            label = stringResource(R.string.school_full_name),
                            value = fullName,
                            placeholder = "Enter full name",
                            isEditing = isEditing,
                            maxLen = DiaryValidationLimits.MAX_FULL_NAME_LEN,
                            capitalization = KeyboardCapitalization.Words,
                            onValueChange = { fullName = it },
                            onTapToEdit = { isEditing = true },
                            testTag = "profile_full_name_field"
                        )
                        RuledProfileRow(
                            label = stringResource(R.string.school_number),
                            value = schoolNumber,
                            placeholder = "e.g. 42",
                            isEditing = isEditing,
                            maxLen = DiaryValidationLimits.MAX_SCHOOL_NUMBER_LEN,
                            onValueChange = { schoolNumber = it },
                            onTapToEdit = { isEditing = true },
                            testTag = "profile_school_number_field"
                        )
                        RuledProfileRow(
                            label = stringResource(R.string.school_classroom),
                            value = classroom,
                            placeholder = "e.g. 5A",
                            isEditing = isEditing,
                            maxLen = DiaryValidationLimits.MAX_CLASSROOM_LEN,
                            onValueChange = { classroom = it },
                            onTapToEdit = { isEditing = true },
                            testTag = "profile_classroom_field"
                        )
                        RuledProfileRow(
                            label = stringResource(R.string.school_phone),
                            value = schoolPhone,
                            placeholder = "Phone number",
                            isEditing = isEditing,
                            maxLen = DiaryValidationLimits.MAX_PHONE_LEN,
                            keyboardType = KeyboardType.Phone,
                            onValueChange = { schoolPhone = it },
                            onTapToEdit = { isEditing = true },
                            testTag = "profile_school_phone_field"
                        )
                        RuledProfileRow(
                            label = stringResource(R.string.school_address),
                            value = schoolAddress,
                            placeholder = "Street & city",
                            isEditing = isEditing,
                            maxLen = DiaryValidationLimits.MAX_ADDRESS_LEN,
                            capitalization = KeyboardCapitalization.Words,
                            onValueChange = { schoolAddress = it },
                            onTapToEdit = { isEditing = true },
                            showMapsButton = true,
                            onOpenMaps = { openInGoogleMaps(context, schoolAddress) },
                            testTag = "profile_school_address_field"
                        )
                        RuledProfileRow(
                            label = stringResource(R.string.school_district),
                            value = district,
                            placeholder = "District / region",
                            isEditing = isEditing,
                            maxLen = DiaryValidationLimits.MAX_DISTRICT_LEN,
                            capitalization = KeyboardCapitalization.Words,
                            showDivider = false,
                            onValueChange = { district = it },
                            onTapToEdit = { isEditing = true },
                            testTag = "profile_district_field"
                        )
                    }
                }
            }

            // Google Maps quick card when School Address or Home Address is filled
            if (!isEditing && (schoolAddress.isNotBlank() || homeAddress.isNotBlank())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (schoolAddress.isNotBlank()) {
                        MapsShortcutChip(
                            label = "School on Maps",
                            onClick = { openInGoogleMaps(context, schoolAddress) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_school_maps_button")
                        )
                    }
                    if (homeAddress.isNotBlank()) {
                        MapsShortcutChip(
                            label = "Home on Maps",
                            onClick = { openInGoogleMaps(context, homeAddress) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_home_maps_button")
                        )
                    }
                }
            }

            // 3. Second Pill Header: ESSENTIAL INFORMATION (from photo: ԱՆՀՐԱԺԵՇՏ ՏԵՂԵԿՈՒԹՅՈՒՆՆԵՐ)
            SectionPillHeader(
                title = stringResource(R.string.school_essential_title),
                modifier = Modifier.fillMaxWidth()
            )

            // 4. Second Rounded Cream Card: Clinic, Blood Type, Home Address, Home Phone + Emergency strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.paper,
                border = BorderStroke(1.4.dp, palette.ink),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    RuledProfileRow(
                        label = stringResource(R.string.school_clinic),
                        value = clinic,
                        placeholder = "Clinic or medical center",
                        isEditing = isEditing,
                        maxLen = DiaryValidationLimits.MAX_CLINIC_LEN,
                        capitalization = KeyboardCapitalization.Words,
                        onValueChange = { clinic = it },
                        onTapToEdit = { isEditing = true },
                        testTag = "profile_clinic_field"
                    )
                    RuledProfileRow(
                        label = stringResource(R.string.school_blood_type),
                        value = bloodType,
                        placeholder = "e.g. O+",
                        isEditing = isEditing,
                        maxLen = DiaryValidationLimits.MAX_BLOOD_TYPE_LEN,
                        onValueChange = { bloodType = it },
                        onTapToEdit = { isEditing = true },
                        testTag = "profile_blood_type_field"
                    )
                    RuledProfileRow(
                        label = stringResource(R.string.school_home_address),
                        value = homeAddress,
                        placeholder = "Street & city",
                        isEditing = isEditing,
                        maxLen = DiaryValidationLimits.MAX_ADDRESS_LEN,
                        capitalization = KeyboardCapitalization.Words,
                        onValueChange = { homeAddress = it },
                        onTapToEdit = { isEditing = true },
                        showMapsButton = true,
                        onOpenMaps = { openInGoogleMaps(context, homeAddress) },
                        testTag = "profile_home_address_field"
                    )
                    RuledProfileRow(
                        label = stringResource(R.string.school_home_phone),
                        value = homePhone,
                        placeholder = "Home phone number",
                        isEditing = isEditing,
                        maxLen = DiaryValidationLimits.MAX_PHONE_LEN,
                        keyboardType = KeyboardType.Phone,
                        showDivider = true,
                        onValueChange = { homePhone = it },
                        onTapToEdit = { isEditing = true },
                        testTag = "profile_home_phone_field"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Emergency strip translated verbatim from the bottom line of the photo
                    Text(
                        text = stringResource(R.string.school_emergency_numbers),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DiaryHeaderFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.7.sp,
                            color = palette.ink
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
            }

            // 5. Action Buttons: Edit Info / Save + Cancel
            if (isEditing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            fullName = profile?.fullName.orEmpty()
                            schoolNumber = profile?.schoolNumber.orEmpty()
                            classroom = profile?.classroom.orEmpty()
                            schoolPhone = profile?.schoolPhone.orEmpty()
                            schoolAddress = profile?.schoolAddress.orEmpty()
                            district = profile?.district.orEmpty()
                            clinic = profile?.clinic.orEmpty()
                            bloodType = profile?.bloodType.orEmpty()
                            homeAddress = profile?.homeAddress.orEmpty()
                            homePhone = profile?.homePhone.orEmpty()
                            isEditing = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, palette.ink),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.paper,
                            contentColor = palette.ink
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            onSaveProfile(
                                fullName,
                                schoolNumber,
                                classroom,
                                schoolPhone,
                                schoolAddress,
                                district,
                                clinic,
                                bloodType,
                                homeAddress,
                                homePhone
                            ) {
                                isEditing = false
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ink,
                            contentColor = palette.paperElevated
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("save_school_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_save))
                    }
                }
            } else {
                Button(
                    onClick = { isEditing = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.paperElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("edit_school_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.school_edit_profile))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SectionPillHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiaryPalette.current
    Surface(
        shape = RoundedCornerShape(50),
        color = palette.paper,
        border = BorderStroke(1.3.dp, palette.ink),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = DiaryHeaderFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = 1.2.sp,
                color = palette.ink
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun RuledProfileRow(
    label: String,
    value: String,
    placeholder: String,
    isEditing: Boolean,
    maxLen: Int,
    onValueChange: (String) -> Unit,
    onTapToEdit: () -> Unit,
    testTag: String,
    showDivider: Boolean = true,
    showMapsButton: Boolean = false,
    onOpenMaps: () -> Unit = {},
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val palette = LocalDiaryPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isEditing, onClick = onTapToEdit)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = DiaryHeaderFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.5.sp,
                    color = palette.ink
                ),
                maxLines = 1
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isEditing) {
                    BasicTextField(
                        value = value,
                        onValueChange = { if (it.length <= maxLen) onValueChange(it) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = DiaryHandFont,
                            fontSize = 17.sp,
                            color = palette.penBlue
                        ),
                        cursorBrush = SolidColor(palette.penBlue),
                        keyboardOptions = KeyboardOptions(
                            capitalization = capitalization,
                            keyboardType = keyboardType
                        ),
                        decorationBox = { inner ->
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = DiaryHandFont,
                                        fontSize = 15.sp,
                                        color = palette.ruleLine
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            inner()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(testTag)
                    )
                } else {
                    Text(
                        text = value.ifBlank { "" },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = DiaryHandFont,
                            fontSize = 17.sp,
                            color = palette.penBlue
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag(testTag)
                    )
                }
            }

            if (showMapsButton && value.isNotBlank()) {
                IconButton(
                    onClick = onOpenMaps,
                    modifier = Modifier.testTag("${testTag}_maps_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = stringResource(R.string.school_open_in_maps),
                        tint = palette.bookmark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(color = palette.ruleLine, thickness = 0.85.dp)
        }
    }
}

@Composable
private fun MapsShortcutChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiaryPalette.current
    Surface(
        shape = RoundedCornerShape(50),
        color = palette.paper,
        border = BorderStroke(1.2.dp, palette.ink),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Map,
                contentDescription = null,
                tint = palette.bookmark,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = DiaryHeaderFont,
                    fontSize = 13.sp,
                    letterSpacing = 0.5.sp,
                    color = palette.ink
                ),
                maxLines = 1
            )
        }
    }
}

private fun openInGoogleMaps(context: Context, address: String) {
    val trimmed = address.trim()
    if (trimmed.isEmpty()) return
    val encoded = Uri.encode(trimmed)
    val mapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(mapsIntent)
    } catch (_: ActivityNotFoundException) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
        )
        try {
            context.startActivity(webIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No maps app or browser available.", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun studentPhotoFile(context: Context): File {
    return File(context.filesDir, "student_photo.jpg")
}

private fun saveScaledPhoto(context: Context, uri: Uri): Bitmap? {
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return null
        val maxSide = 480
        val ratio = minOf(maxSide.toFloat() / decoded.width, maxSide.toFloat() / decoded.height, 1f)
        val scaled = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * ratio).toInt().coerceAtLeast(1),
            (decoded.height * ratio).toInt().coerceAtLeast(1),
            true
        )
        val outFile = studentPhotoFile(context)
        FileOutputStream(outFile).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        scaled
    } catch (_: Exception) {
        null
    }
}
