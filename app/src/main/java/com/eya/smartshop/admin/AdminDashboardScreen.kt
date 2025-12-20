package com.eya.smartshop.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eya.smartshop.product.Product
import com.eya.smartshop.viewmodel.OrderViewModel
import com.eya.smartshop.viewmodel.ProductViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    productViewModel: ProductViewModel,
    orderViewModel: OrderViewModel,
    onBack: () -> Unit
) {
    val products by productViewModel.allProducts.collectAsState(initial = emptyList())
    val orders by orderViewModel.orders.collectAsState(initial = emptyList())

    // Calculations
    val totalRevenue = orders.sumOf { it.totalPrice }
    val totalOrders = orders.size
    val totalProducts = products.sumOf { it.quantity }
    val lowStockCount = products.count { it.quantity < 10 }
    val lowStockTotalQuantity = products.filter { it.quantity < 10 }.sumOf { it.quantity }
    val averageRating = if (products.isNotEmpty()) {
        products.map { it.rating }.average()
    } else 0.0
    val totalReviews = products.sumOf { it.reviewCount }

    // Top Selling Products (Simple logic based on order frequency could be implemented here, 
    // but without granular order item tracking in ViewModel, we'll stick to revenue/inventory stats for now)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black
                )
            )
        },
        containerColor = Color(0xFFF5F5F5)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Overview Cards Grid
            item {
                Text(
                    "Overview",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        DashboardCard(
                            title = "Total Revenue",
                            value = NumberFormat.getCurrencyInstance(Locale.US).format(totalRevenue),
                            icon = Icons.Default.AttachMoney,
                            color = Color(0xFF4CAF50),
                            modifier = Modifier.weight(1f)
                        )
                        DashboardCard(
                            title = "Total Orders",
                            value = totalOrders.toString(),
                            icon = Icons.Default.ShoppingCart,
                            color = Color(0xFF2196F3),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        DashboardCard(
                            title = "Total Inventory",
                            value = "$totalProducts items",
                            icon = Icons.Default.Inventory2,
                            color = Color(0xFFFF9800),
                            modifier = Modifier.weight(1f)
                        )
                        DashboardCard(
                            title = "Avg Rating",
                            value = String.format("%.1f ★", averageRating),
                            subtext = "($totalReviews reviews)",
                            icon = Icons.Default.Star,
                            color = Color(0xFFFFC107),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Low Stock Alerts
            if (lowStockCount > 0) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "⚠️ Low Stock Alert",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFD32F2F),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "$lowStockCount products ($lowStockTotalQuantity units) are running low on stock (< 10).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFB71C1C)
                            )
                        }
                    }
                }
            }

            // 3. Recent Activity or Charts placeholder
            item {
                Text(
                    "Recent Orders",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            
            items(orders.take(5)) { order ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(order.userEmail, fontWeight = FontWeight.Bold)
                            Text("Order ID: ...${order.id.takeLast(6)}", color = Color.Gray, fontSize = 12.sp)
                        }
                        Text(
                            NumberFormat.getCurrencyInstance(Locale.US).format(order.totalPrice),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4CAF50)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    subtext: String? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color)
            }
            Spacer(Modifier.height(12.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            if (subtext != null) {
                Text(subtext, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
        }
    }
}
