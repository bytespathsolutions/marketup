
package com.bytespath.marketplace.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val title: String = "",
    val icon: ImageVector = Icons.Default.Home
) {
    object Splash : Screen("splash")
    object Welcome : Screen("welcome")
    object BusinessType : Screen("business_type")
    object BusinessDetails : Screen("business_details")
    object ContactLocation : Screen("contact_location")
    object BrandVoice : Screen("brand_voice")
    object BusinessProfileSetup : Screen("business_profile_setup")
    object BusinessProfileEdit : Screen("business_profile_edit")
    object GenerateContent : Screen("generate_content")
    object PostDetail : Screen("post_detail/{postId}") {
        fun createRoute(postId: String) = "post_detail/$postId"
    }
    object Settings : Screen("settings")
    object DataSecurity : Screen("data_security")
    object PrivacyPolicy : Screen("privacy_policy")
    object TermsOfService : Screen("terms_of_service")
    object ConnectedAccounts : Screen("connected_accounts")
    object Notifications : Screen("notifications", "Notifications")
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Content : Screen("content", "Content", Icons.Default.AutoAwesome)
    object Marketplace : Screen("marketplace", "Market", Icons.Default.Groups)
    object Analytics : Screen("analytics", "Analytics", Icons.Default.BarChart)
    object Profile : Screen("profile", "Profile", Icons.Default.AccountCircle)
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Content,
    Screen.Marketplace,
    Screen.Analytics,
    Screen.Profile
)
