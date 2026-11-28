package com.example.recipie

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
    busy: Boolean,
    error: String?,
    info: String?,
    onSubmit: (String, String, Boolean) -> Unit,
    onReset: (String) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    var mail by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var create by remember { mutableStateOf(false) }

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
            Text("Signed in as $email", color = RpMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Recipes you share are tied to this account, so you can unshare them from any device.",
                color = RpMuted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(RpInk)
                    .clickable { onSignOut() },
                contentAlignment = Alignment.Center
            ) {
                Text("Sign out", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        } else {
            Text(
                "You need an account to share recipes. Browsing and saving work without one.",
                color = RpMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CuisineChip("Sign in", !create, { create = false })
                CuisineChip("Create account", create, { create = true })
            }
            Spacer(Modifier.height(16.dp))
            AuthField(mail, { mail = it.trim() }, "Email")
            Spacer(Modifier.height(10.dp))
            AuthField(pass, { pass = it }, "Password (6+ characters)", password = true)
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (busy) RpMuted else RpInk)
                    .clickable(enabled = !busy) { onSubmit(mail, pass, create) },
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
        }
        error?.let {
            Spacer(Modifier.height(14.dp))
            Text(it, color = RpTomato, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        info?.let {
            Spacer(Modifier.height(14.dp))
            Text(it, color = RpInk, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
