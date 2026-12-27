package com.soccertips.predictx.ui.subscription

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.android.billingclient.api.ProductDetails
import com.soccertips.predictx.R
import com.soccertips.predictx.manager.BillingErrorReason
import com.soccertips.predictx.manager.BillingPlansState
import com.soccertips.predictx.manager.SubscriptionManager
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.FultraMonoScore
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeBorder
import com.soccertips.predictx.ui.theme.VoltLimeSurface
import com.soccertips.predictx.viewmodel.SubscriptionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    navController: NavController,
    viewModel: SubscriptionViewModel = hiltViewModel()
) {
    val isSubscribed by viewModel.isSubscribed.collectAsStateWithLifecycle()
    val plansState by viewModel.plansState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    val goBack: () -> Unit = {
        if (!navController.popBackStack()) {
            navController.navigateUp()
        }
    }

    BackHandler { goBack() }

    Scaffold(
        containerColor = ObsidianVoid,
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "FULTRA PRO",
                            style = FultraMonoLabel,
                            fontWeight = FontWeight.Bold,
                            color = VoltLime
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = goBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = SwissWhite
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianVoid,
                        scrolledContainerColor = ObsidianVoid
                    )
                )
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            }
        }
    ) { paddingValues ->
        val layout = com.soccertips.predictx.ui.theme.LocalFultraLayout.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = layout.maxFocusedContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = layout.horizontalPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isSubscribed) {
                    ActiveSubscriptionContent()
                } else {
                    PaywallContent(
                        plansState = plansState,
                        onPurchase = { productDetails, offerToken ->
                            activity?.let { act ->
                                viewModel.purchaseSubscription(act, productDetails, offerToken)
                            }
                        },
                        onRetry = { viewModel.retryLoadPlans() },
                        onRestore = { viewModel.restorePurchases() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveSubscriptionContent() {
    Spacer(modifier = Modifier.height(48.dp))

    Box(
        modifier = Modifier
            .size(64.dp)
            .background(VoltLimeSurface)
            .border(1.dp, VoltLimeBorder),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Verified,
            contentDescription = null,
            modifier = Modifier.size(32.dp),
            tint = VoltLime
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Text(
        text = stringResource(R.string.subscription_active_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = VoltLime
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = stringResource(R.string.subscription_active_description),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = SwissWhite
    )

    Spacer(modifier = Modifier.height(24.dp))

    Text(
        text = stringResource(R.string.subscription_manage_hint),
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        color = SwissMuted
    )
}

@Composable
private fun PaywallContent(
    plansState: BillingPlansState,
    onPurchase: (ProductDetails, String) -> Unit,
    onRetry: () -> Unit,
    onRestore: () -> Unit
) {
    var selectedProductId by remember { mutableStateOf(SubscriptionManager.PRODUCT_ID_YEARLY) }

    Spacer(modifier = Modifier.height(24.dp))

    Box(
        modifier = Modifier
            .background(VoltLimeSurface)
            .border(1.dp, VoltLimeBorder)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = "AD-FREE TELEMETRY",
            style = FultraMonoLabel,
            color = VoltLime
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    Text(
        text = stringResource(R.string.subscription_header),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = SwissWhite
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = stringResource(R.string.subscription_subheader),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        color = SwissMuted
    )

    Spacer(modifier = Modifier.height(24.dp))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BenefitRow(Icons.Outlined.Block, stringResource(R.string.benefit_no_ads))
            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            BenefitRow(Icons.Outlined.Speed, stringResource(R.string.benefit_faster_experience))
            HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
            BenefitRow(Icons.Outlined.Star, stringResource(R.string.benefit_support_development))
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    when (plansState) {
        is BillingPlansState.Loading -> {
            CircularProgressIndicator(
                modifier = Modifier.padding(16.dp),
                color = VoltLime,
                strokeWidth = 2.dp
            )
            Text(
                text = stringResource(R.string.subscription_loading).uppercase(),
                style = FultraMonoLabel,
                color = SwissMuted
            )
        }

        is BillingPlansState.Error -> {
            val message = when (plansState.reason) {
                BillingErrorReason.BILLING_UNAVAILABLE ->
                    stringResource(R.string.subscription_error_billing_unavailable)
                BillingErrorReason.NETWORK_ERROR ->
                    stringResource(R.string.subscription_error_network)
                BillingErrorReason.NO_PLANS_AVAILABLE ->
                    stringResource(R.string.subscription_error_no_plans)
                BillingErrorReason.UNKNOWN ->
                    stringResource(R.string.subscription_error_unknown)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianSurface,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, ObsidianHairline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = VoltLime
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.subscription_error_title).uppercase(),
                        style = FultraMonoLabel,
                        fontWeight = FontWeight.Bold,
                        color = SwissWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = SwissMuted
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoltLime,
                            contentColor = OnVoltLime
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.subscription_retry).uppercase(),
                            style = FultraMonoLabel,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(onClick = onRestore) {
                Text(
                    text = stringResource(R.string.subscription_restore).uppercase(),
                    style = FultraMonoLabel,
                    color = SwissMuted
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        is BillingPlansState.Loaded -> {
            val products = plansState.products
            val monthlyProduct = products.find { it.productId == SubscriptionManager.PRODUCT_ID_MONTHLY }
            val yearlyProduct = products.find { it.productId == SubscriptionManager.PRODUCT_ID_YEARLY }
            val effectiveSelectedProduct =
                products.find { it.productId == selectedProductId } ?: products.firstOrNull()

            yearlyProduct?.let { product ->
                PlanCard(
                    product = product,
                    isSelected = effectiveSelectedProduct?.productId == SubscriptionManager.PRODUCT_ID_YEARLY,
                    isBestValue = true,
                    onClick = { selectedProductId = SubscriptionManager.PRODUCT_ID_YEARLY }
                )
            }

            if (yearlyProduct != null && monthlyProduct != null) {
                Spacer(modifier = Modifier.height(10.dp))
            }

            monthlyProduct?.let { product ->
                PlanCard(
                    product = product,
                    isSelected = effectiveSelectedProduct?.productId == SubscriptionManager.PRODUCT_ID_MONTHLY,
                    isBestValue = false,
                    onClick = { selectedProductId = SubscriptionManager.PRODUCT_ID_MONTHLY }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            effectiveSelectedProduct?.let { product ->
                val offerToken = product.subscriptionOfferDetails?.firstOrNull()?.offerToken
                if (offerToken != null) {
                    Button(
                        onClick = { onPurchase(product, offerToken) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoltLime,
                            contentColor = OnVoltLime
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.subscription_subscribe_button).uppercase(),
                            style = FultraMonoLabel,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(onClick = onRestore) {
                Text(
                    text = stringResource(R.string.subscription_restore).uppercase(),
                    style = FultraMonoLabel,
                    color = SwissMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.subscription_terms),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = SwissSubtle,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BenefitRow(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = VoltLime
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = SwissWhite
        )
    }
}

@Composable
private fun PlanCard(
    product: ProductDetails,
    isSelected: Boolean,
    isBestValue: Boolean,
    onClick: () -> Unit
) {
    val offerDetails = product.subscriptionOfferDetails?.firstOrNull()
    val pricingPhase = offerDetails?.pricingPhases?.pricingPhaseList?.firstOrNull()
    val price = pricingPhase?.formattedPrice ?: ""
    val billingPeriod = pricingPhase?.billingPeriod ?: ""

    val periodLabel = when {
        billingPeriod.contains("Y") -> stringResource(R.string.plan_yearly)
        billingPeriod.contains("M") -> stringResource(R.string.plan_monthly)
        else -> ""
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) VoltLime else ObsidianHairline
        ),
        color = if (isSelected) VoltLimeSurface else ObsidianSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = periodLabel.uppercase(),
                        style = FultraMonoLabel,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) VoltLime else SwissWhite
                    )
                    if (isBestValue) {
                        Box(
                            modifier = Modifier
                                .background(VoltLime)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.best_value),
                                style = FultraMonoLabel,
                                fontWeight = FontWeight.Bold,
                                color = OnVoltLime
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SwissMuted
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = price,
                    style = FultraMonoScore.copy(fontSize = 20.sp),
                    color = if (isSelected) VoltLime else SwissWhite
                )
                Text(
                    text = "/${periodLabel.uppercase()}",
                    style = FultraMonoLabel,
                    color = SwissMuted
                )
            }
        }
    }
}
