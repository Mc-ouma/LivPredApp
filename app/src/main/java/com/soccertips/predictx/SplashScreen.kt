package com.soccertips.predictx

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.soccertips.predictx.navigation.Routes
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    navController: NavController,
    initialFixtureId: String?,
    onSplashCompleted: () -> Unit
) {
    var animationState by remember { mutableStateOf(SplashAnimationState.Initial) }
    val progress by animateFloatAsState(
        targetValue = when (animationState) {
            SplashAnimationState.Initial -> 0.15f
            SplashAnimationState.ShowTagline -> 0.65f
            SplashAnimationState.ShowLoading -> 1f
        },
        animationSpec = tween(durationMillis = 380, easing = LinearEasing),
        label = "splashProgress"
    )

    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .semantics {
                contentDescription = context.getString(R.string.splash_screen)
            },
        contentAlignment = Alignment.Center
    ) {
        // Subtle flat Swiss architectural grid lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.dp.toPx()
            val gridColor = ObsidianHairline.copy(alpha = 0.45f)
            val thirdW = size.width / 3f
            val thirdH = size.height / 3f
            drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), stroke)
            drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), stroke)
            drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), stroke)
            drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), stroke)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianHairline),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.launcher),
                    contentDescription = context.getString(R.string.app_logo),
                    modifier = Modifier.size(88.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.app_name).uppercase(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    letterSpacing = 6.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = SwissWhite,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedVisibility(
                visible = animationState >= SplashAnimationState.ShowTagline,
                enter = fadeIn(tween(240))
            ) {
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = FultraMonoLabel.copy(letterSpacing = 2.sp),
                    color = SwissMuted,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Strictly flat 2dp linear telemetry bar
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .height(2.dp)
                    .background(ObsidianHairline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.dp)
                        .background(VoltLime)
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(280)
        animationState = SplashAnimationState.ShowTagline

        delay(220)
        animationState = SplashAnimationState.ShowLoading

        delay(450)
        onSplashCompleted()

        val destination =
            if (!initialFixtureId.isNullOrEmpty()) {
                Routes.FixtureDetails.createRoute(initialFixtureId)
            } else {
                Routes.Home.route
            }

        navController.navigate(destination) { popUpTo(Routes.Splash.route) { inclusive = true } }
    }
}

enum class SplashAnimationState {
    Initial,
    ShowTagline,
    ShowLoading
}
