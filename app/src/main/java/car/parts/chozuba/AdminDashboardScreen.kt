
package car.parts.chozuba

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AdminDashboardScreen(
    onLogout: () -> Unit,
    onProductsClick: () -> Unit,
    onInventoryClick: () -> Unit,
    onStockMovementHistoryClick: () -> Unit,
    onCategoriesClick: () -> Unit
) {
    val background = Color(0xFF121212)
    val cardDark = Color(0xFF202127)
    val orange = Color(0xFFFF8A00)
    val textPrimary = Color(0xFFF5F5F5)
    val textSecondary = Color(0xFFAAAAAA)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "CAR PARTS",
                    color = orange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )

                Text(
                    "Admin Dashboard",
                    color = textPrimary,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(onClick = onLogout) {
                Text("Logout", color = orange)
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            "Welcome",
            color = textPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Manage store items from here.",
            color = textSecondary,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            "MANAGEMENT",
            color = orange,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        AdminMenuCard(
            title = "Products",
            description = "Add, edit and remove car parts",
            icon = "📦",
            color = cardDark,
            onClick = onProductsClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        AdminMenuCard(
            title = "Inventory",
            description = "Manage stock and quantities",
            icon = "📊",
            color = cardDark,
            onClick = onInventoryClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        AdminMenuCard(
            title = "Stock Movement History",
            description = "View all stock additions and removals",
            icon = "📜",
            color = cardDark,
            onClick = onStockMovementHistoryClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        AdminMenuCard(
            title = "Categories",
            description = "Organize your product catalog",
            icon = "🗂️",
            color = cardDark,
            onClick = onCategoriesClick
        )
    }
}

@Composable
private fun AdminMenuCard(
    title: String,
    description: String,
    icon: String,
    color: Color,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth()
            .clickable{ onClick()},
        shape = RoundedCornerShape(16.dp),
        color = color
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                icon,
                fontSize = 30.sp
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    description,
                    color = Color(0xFFAAAAAA),
                    fontSize = 12.sp
                )
            }
        }
    }
}
