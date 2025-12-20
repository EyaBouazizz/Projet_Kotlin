package com.eya.smartshop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.eya.smartshop.ui.theme.SmartShopTheme
import com.eya.smartshop.auth.LoginScreen

import androidx.compose.runtime.*
import com.eya.smartshop.product.ProductScreen
import com.google.firebase.auth.FirebaseAuth
import com.eya.smartshop.admin.AdminDashboardScreen
import com.eya.smartshop.viewmodel.OrderViewModel
import com.eya.smartshop.auth.ProfileScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartShopTheme {
                var isLoggedIn by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser != null) }
                var userRole by remember { mutableStateOf("user") }
                
                // Simple Navigation State
                var currentScreen by remember { mutableStateOf("products") } // "products", "cart", "orders"

                // Cart ViewModel (Shared)
                val cartViewModel: com.eya.smartshop.viewmodel.CartViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (isLoggedIn) {
                        val currentUser = FirebaseAuth.getInstance().currentUser
                        val userId = currentUser?.uid ?: ""
                        val userEmail = currentUser?.email ?: "User"
                        
                        /**
                         * Navigation Host
                         * Switches content based on 'currentScreen' state.
                         */
                        var selectedProductId by remember { mutableStateOf<String?>(null) }
                        val orderViewModel: OrderViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

                        when (currentScreen) {
                            "products" -> ProductScreen(
                                modifier = Modifier.padding(innerPadding),
                                userRole = userRole,
                                cartViewModel = cartViewModel,
                                onNavigateToCart = { currentScreen = "cart" },
                                onNavigateToOrders = { currentScreen = "orders" },
                                onNavigateToMyOrders = { currentScreen = "my_orders" },
                                onNavigateToDashboard = { currentScreen = "admin_dashboard" },
                                onNavigateToProfile = { currentScreen = "profile" },
                                onNavigateToFavorites = { currentScreen = "favorites" },
                                onProductClick = { productId -> 
                                    selectedProductId = productId
                                    currentScreen = "product_details"
                                },
                                onLogout = {
                                    FirebaseAuth.getInstance().signOut()
                                    isLoggedIn = false
                                    userRole = "user"
                                    currentScreen = "products"
                                    cartViewModel.clearCart()
                                }
                            )
                            "cart" -> com.eya.smartshop.cart.CartScreen(
                                viewModel = cartViewModel,
                                onBack = { currentScreen = "products" },
                                onCheckout = { currentScreen = "checkout" },
                                modifier = Modifier.padding(innerPadding)
                            )
                            "checkout" -> com.eya.smartshop.cart.CheckoutScreen(
                                viewModel = cartViewModel,
                                onBack = { currentScreen = "cart" },
                                onSuccess = { currentScreen = "products" }
                            )
                            "orders" -> com.eya.smartshop.cart.OrdersScreen(
                                viewModel = orderViewModel,
                                onBack = { currentScreen = "products" }
                            )
                            "my_orders" -> com.eya.smartshop.cart.UserOrdersScreen(
                                userId = userId,
                                onBack = { currentScreen = "products" }
                            )
                            "admin_dashboard" -> {
                                val productViewModel: com.eya.smartshop.viewmodel.ProductViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                                AdminDashboardScreen(
                                    productViewModel = productViewModel,
                                    orderViewModel = orderViewModel,
                                    onBack = { currentScreen = "products" }
                                )
                            }
                            "product_details" -> {
                                if (selectedProductId != null) {
                                    com.eya.smartshop.product.ProductDetailsScreen(
                                        productId = selectedProductId!!,
                                        onBack = { currentScreen = "products" },
                                        cartViewModel = cartViewModel,
                                        userId = userId,
                                        userName = userEmail,
                                        userRole = userRole
                                    )
                                } else {
                                    currentScreen = "products" // Fallback
                                }
                            }
                            "profile" -> {
                                ProfileScreen(
                                    onBack = { currentScreen = "products" }
                                )
                            }
                            "favorites" -> {
                                com.eya.smartshop.product.FavoritesScreen(
                                    onBack = { currentScreen = "products" },
                                    onProductClick = { productId ->
                                        selectedProductId = productId
                                        currentScreen = "product_details"
                                    }
                                )
                            }
                        }
                    } else {
                        LoginScreen(
                            modifier = Modifier.padding(innerPadding),
                            onLoginSuccess = { role -> 
                                userRole = role
                                isLoggedIn = true 
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SmartShopTheme {
        Greeting("Android")
    }
}