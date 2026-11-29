package com.example.recipie

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountScreen(
    email: String?,
    username: String?,
    busy: Boolean,
    error: String?,
    info: String?,
    onSubmit: (String, String, Boolean, String) -> Unit,
    onGoogle: () -> Unit,
    onSaveUsername: (String) -> Unit,
    onReset: (String) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    var mail by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var create by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var editName by remember(username) { mutableStateOf(username.orEmpty()) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
    ) {
        ScreenHeader(onBack = onBack)
        Spacer(Modifier.height(22.dp))
        Text(
            "Account",
            color = RpInk,
            fontSize = 38.sp,
            lineHeight = 38.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(6.dp))
        if (email != null) {
            Text(email, color = RpMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(20.dp))
            SectionLabel("USERNAME")
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    SearchField(editName, { editName = it.take(30) }, "Choose a username")
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (editName.trim() == username) RpMuted else RpTomato)
                        .clickable { onSaveUsername(editName) }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Save", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(RpTomato)
                    .clickable { onSignOut() },
                contentAlignment = Alignment.Center
            ) {
                Text("Sign out", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CuisineChip("Sign in", !create, { create = false })
                CuisineChip("Create account", create, { create = true })
            }
            Spacer(Modifier.height(16.dp))
            if (create) {
                SearchField(newName, { newName = it.take(30) }, "Username")
                Spacer(Modifier.height(10.dp))
            }
            AuthField(mail, { mail = it.trim() }, "Email")
            Spacer(Modifier.height(10.dp))
            AuthField(pass, { pass = it }, "Password (6+ characters)", password = true)
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (busy) RpMuted else RpTomato)
                    .clickable(enabled = !busy) { onSubmit(mail, pass, create, newName) },
                contentAlignment = Alignment.Center
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Color.White)
                } else {
                    Text(
                        if (create) "Create account" else "Sign in",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (!create) {
                Text(
                    "Forgot password?",
                    color = RpInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .clickable { onReset(mail) }
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.5.dp).background(RpOffBorder))
                Text("  or  ", color = RpMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.weight(1f).height(1.5.dp).background(RpOffBorder))
            }
            Spacer(Modifier.height(16.dp))
            val gShape = RoundedCornerShape(26.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(gShape)
                    .background(Color.White)
                    .border(2.dp, RpInk, gShape)
                    .clickable(enabled = !busy) { onGoogle() },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("G", color = Color(0xFF4285F4), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(10.dp))
                Text("Continue with Google", color = RpInk, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        error?.let {
            Spacer(Modifier.height(14.dp))
            Text(it, color = RpTomato, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        info?.let {
            Spacer(Modifier.height(14.dp))
            val noticeShape = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(noticeShape)
                    .background(RpMint)
                    .border(1.5.dp, RpInk, noticeShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(it, color = RpInk, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
