package com.example.trailmind.ui.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trailmind.R
import com.example.trailmind.ui.theme.TrailBlue

enum class SplashStatus { Starting, Waking, Failed }

// AppNavigation decides when to leave (after the server check, the login check and a short minimum time).
@Composable
fun SplashScreen(
    status: SplashStatus = SplashStatus.Starting,
    onRetry: () -> Unit = {},
    onContinue: (() -> Unit)? = null
) {
    var showText by remember { mutableStateOf(false) }
    val textAlpha by animateFloatAsState(
        targetValue = if (showText) 1f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "splashText"
    )
    LaunchedEffect(Unit) { showText = true }

    Box(
        modifier = Modifier.fillMaxSize().background(TrailBlue),
        contentAlignment = Alignment.Center
    ) {
        // same picture, size and position as the system splash, so the hand-over looks like one screen
        Image(
            painter = painterResource(id = R.drawable.ic_splash_compass),
            contentDescription = "TrailMind logo",
            modifier = Modifier.size(288.dp)
        )
        Column(
            modifier = Modifier.offset(y = 140.dp).alpha(textAlpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("TrailMind", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.splash_tagline),
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (status) {
                SplashStatus.Starting -> Unit
                SplashStatus.Waking -> {
                    LinearProgressIndicator(
                        modifier = Modifier.width(160.dp),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Waking up the server", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "The first request after a quiet period can take up to a minute.",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                }
                SplashStatus.Failed -> {
                    Text("Can't reach the server", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Check your connection and try again.",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = TrailBlue)
                    ) { Text("Try again") }
                    if (onContinue != null) {
                        TextButton(onClick = onContinue) {
                            Text("Continue with saved data", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}